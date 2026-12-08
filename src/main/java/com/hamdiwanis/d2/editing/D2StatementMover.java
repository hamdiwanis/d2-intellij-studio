package com.hamdiwanis.d2.editing;

import com.hamdiwanis.d2.psi.D2File;
import com.intellij.codeInsight.editorActions.moveUpDown.LineRange;
import com.intellij.codeInsight.editorActions.moveUpDown.StatementUpDownMover;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Move Statement Up/Down: a shape with its whole {@code { }} map, or a connection, moves past the statement
 * next to it. It stays inside its container; at the first or last place nothing happens.
 */
public final class D2StatementMover extends StatementUpDownMover {

    @Override
    public boolean checkAvailable(@NotNull Editor editor, @NotNull PsiFile file, @NotNull MoveInfo info, boolean down) {
        if (!(file instanceof D2File)) {
            return false;
        }
        Document document = editor.getDocument();
        LineRange lines = getLineRangeFromSelection(editor);
        int start = document.getLineStartOffset(lines.startLine);
        int end = document.getLineEndOffset(Math.max(lines.startLine, lines.endLine - 1));
        List<PsiElement> statements = D2Statements.between(file, start, end);
        if (statements.isEmpty()) {
            // The caret is on one line of a longer statement: move that statement.
            CharSequence text = document.getCharsSequence();
            int probe = start;
            while (probe < end && Character.isWhitespace(text.charAt(probe))) {
                probe++;
            }
            PsiElement statement = probe < end ? D2Statements.at(file, probe) : null;
            if (statement == null) {
                return false; // a blank line: the plain line mover handles it
            }
            statements = List.of(statement);
        }
        PsiElement first = statements.get(0);
        PsiElement last = statements.get(statements.size() - 1);
        info.toMove = new LineRange(first, last, document);
        PsiElement neighbour = D2Statements.sibling(down ? last : first, down);
        if (neighbour == null || sharesLine(document, neighbour, down ? last : first)) {
            info.prohibitMove();
            return true;
        }
        info.toMove2 = new LineRange(neighbour, neighbour, document);
        return true;
    }

    /** Two statements on one line ({@code a; b}) cannot be swapped by moving lines. */
    private static boolean sharesLine(Document document, PsiElement a, PsiElement b) {
        int aStart = document.getLineNumber(a.getTextRange().getStartOffset());
        int aEnd = document.getLineNumber(a.getTextRange().getEndOffset());
        int bStart = document.getLineNumber(b.getTextRange().getStartOffset());
        int bEnd = document.getLineNumber(b.getTextRange().getEndOffset());
        return aStart <= bEnd && bStart <= aEnd;
    }
}
