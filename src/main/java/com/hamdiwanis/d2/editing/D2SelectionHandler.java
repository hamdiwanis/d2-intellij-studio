package com.hamdiwanis.d2.editing;

import com.hamdiwanis.d2.psi.D2Array;
import com.hamdiwanis.d2.psi.D2Block;
import com.hamdiwanis.d2.psi.D2TokenSets;
import com.intellij.codeInsight.editorActions.ExtendWordSelectionHandlerBase;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Extend Selection: adds the steps the syntax tree does not have. Before a whole {@code { ... }} is selected,
 * its content is; before a quoted name or value with its quotes, the text between them.
 */
public final class D2SelectionHandler extends ExtendWordSelectionHandlerBase {

    @Override
    public boolean canSelect(@NotNull PsiElement element) {
        return element instanceof D2Block || element instanceof D2Array
                || D2TokenSets.QUOTED.contains(element.getNode().getElementType());
    }

    @Override
    public List<TextRange> select(@NotNull PsiElement element, @NotNull CharSequence editorText, int cursorOffset, @NotNull Editor editor) {
        List<TextRange> ranges = new ArrayList<>();
        TextRange range = element.getTextRange();
        if (range.getLength() < 2) {
            return ranges;
        }
        int start = range.getStartOffset() + 1;
        int end = range.getEndOffset() - 1;
        char first = editorText.charAt(range.getStartOffset());
        char last = editorText.charAt(end);
        boolean closed = (first == '{' && last == '}') || (first == '[' && last == ']') || ((first == '"' || first == '\'') && last == first);
        if (!closed) {
            end = range.getEndOffset();
        }
        if (element instanceof D2Block || element instanceof D2Array) {
            while (start < end && Character.isWhitespace(editorText.charAt(start))) {
                start++;
            }
            while (end > start && Character.isWhitespace(editorText.charAt(end - 1))) {
                end--;
            }
        }
        if (start < end) {
            TextRange inner = new TextRange(start, end);
            ranges.add(inner);
            if (element instanceof D2Block || element instanceof D2Array) {
                // Selection grows line by line before it reaches the braces, so offer the content as whole lines too.
                ranges.addAll(expandToWholeLine(editorText, inner));
            }
        }
        return ranges;
    }
}
