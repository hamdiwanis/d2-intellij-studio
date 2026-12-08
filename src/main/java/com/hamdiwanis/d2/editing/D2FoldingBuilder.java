package com.hamdiwanis.d2.editing;

import com.hamdiwanis.d2.psi.D2Types;
import com.intellij.lang.ASTNode;
import com.intellij.lang.folding.FoldingBuilderEx;
import com.intellij.lang.folding.FoldingDescriptor;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Folds multi-line maps, arrays, block strings and block comments. */
public final class D2FoldingBuilder extends FoldingBuilderEx implements DumbAware {

    @Override
    public FoldingDescriptor @NotNull [] buildFoldRegions(@NotNull PsiElement root, @NotNull Document document, boolean quick) {
        List<FoldingDescriptor> result = new ArrayList<>();
        collect(root.getNode(), document, result);
        return result.toArray(FoldingDescriptor.EMPTY_ARRAY);
    }

    private static void collect(ASTNode node, Document document, List<FoldingDescriptor> result) {
        IElementType type = node.getElementType();
        if (type == D2Types.BLOCK || type == D2Types.ARRAY || type == D2Types.BLOCK_STRING || type == D2Types.BLOCK_COMMENT) {
            TextRange range = node.getTextRange();
            if (range.getLength() > 2
                    && document.getLineNumber(range.getStartOffset()) < document.getLineNumber(range.getEndOffset())) {
                result.add(new FoldingDescriptor(node, range));
            }
        }
        for (ASTNode child = node.getFirstChildNode(); child != null; child = child.getTreeNext()) {
            collect(child, document, result);
        }
    }

    @Override
    public @Nullable String getPlaceholderText(@NotNull ASTNode node) {
        IElementType type = node.getElementType();
        if (type == D2Types.BLOCK) {
            return "{...}";
        }
        if (type == D2Types.ARRAY) {
            return "[...]";
        }
        if (type == D2Types.BLOCK_COMMENT) {
            return "\"\"\"...\"\"\"";
        }
        // Keep the opening of a block string, e.g. "|md", so the folded line still says what it is.
        String text = node.getText();
        int end = 0;
        while (end < text.length() && !Character.isWhitespace(text.charAt(end))) {
            end++;
        }
        return text.substring(0, Math.min(end, 12)) + " ... |";
    }

    @Override
    public boolean isCollapsedByDefault(@NotNull ASTNode node) {
        return false;
    }
}
