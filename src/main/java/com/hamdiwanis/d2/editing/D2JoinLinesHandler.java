package com.hamdiwanis.d2.editing;

import com.hamdiwanis.d2.psi.D2File;
import com.hamdiwanis.d2.psi.D2TokenSets;
import com.hamdiwanis.d2.psi.D2Types;
import com.intellij.codeInsight.editorActions.JoinRawLinesHandlerDelegate;
import com.intellij.openapi.editor.Document;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;

/**
 * Join Lines: two statements become {@code a; b}, because a space alone would make them one key.
 * After {@code {} or before {@code }} nothing is put between.
 */
public final class D2JoinLinesHandler implements JoinRawLinesHandlerDelegate {

    @Override
    public int tryJoinLines(@NotNull Document document, @NotNull PsiFile file, int start, int end) {
        return CANNOT_JOIN;
    }

    @Override
    public int tryJoinRawLines(@NotNull Document document, @NotNull PsiFile file, int start, int end) {
        if (!(file instanceof D2File)) {
            return CANNOT_JOIN;
        }
        CharSequence text = document.getCharsSequence();
        // Widen to all the blank space between the last character of the first line and the first of the second.
        int from = Math.min(start, text.length());
        if (from < text.length() && !Character.isWhitespace(text.charAt(from))) {
            from++;
        }
        while (from > 0 && Character.isWhitespace(text.charAt(from - 1))) {
            from--;
        }
        int to = Math.max(from, Math.min(end, text.length()));
        while (to < text.length() && Character.isWhitespace(text.charAt(to))) {
            to++;
        }
        if (from == 0 || to >= text.length() || text.subSequence(from, to).toString().indexOf('\n') < 0) {
            return CANNOT_JOIN;
        }
        PsiElement before = file.findElementAt(from - 1);
        PsiElement after = file.findElementAt(to);
        if (before == null || after == null || isText(before, from) || D2TokenSets.COMMENTS.contains(type(after))) {
            return CANNOT_JOIN; // inside a text block or next to a comment: the default join is right
        }
        char left = text.charAt(from - 1);
        char right = text.charAt(to);
        String between;
        if (left == '{' || left == '[' || right == '}' || right == ']') {
            between = "";
        } else if (left == ';' || left == ':') {
            between = " ";
        } else {
            between = "; ";
        }
        document.replaceString(from, to, between);
        return from + between.length();
    }

    private static IElementType type(PsiElement element) {
        return element.getNode().getElementType();
    }

    /** True when the join point is inside a comment or a multi-line text token. */
    private static boolean isText(PsiElement before, int offset) {
        IElementType type = type(before);
        if (D2TokenSets.COMMENTS.contains(type)) {
            return true;
        }
        return type == D2Types.BLOCK_STRING && before.getTextRange().getEndOffset() > offset;
    }
}
