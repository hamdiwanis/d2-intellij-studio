package com.hamdiwanis.d2.format;

import com.hamdiwanis.d2.psi.D2Types;
import com.intellij.formatting.Block;
import com.intellij.formatting.ChildAttributes;
import com.intellij.formatting.FormattingContext;
import com.intellij.formatting.FormattingModel;
import com.intellij.formatting.FormattingModelBuilder;
import com.intellij.formatting.FormattingModelProvider;
import com.intellij.formatting.Indent;
import com.intellij.formatting.Spacing;
import com.intellij.lang.ASTNode;
import com.intellij.psi.TokenType;
import com.intellij.psi.formatter.common.AbstractBlock;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.TokenSet;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Indentation only: what is inside {@code { }} or {@code [ ]} is one level deeper. The IDE uses it while
 * typing (Enter, closing braces, paste, live templates, moving statements). Reformat Code is done by
 * {@code d2 fmt} ({@link D2FormattingService}), which knows the real rules; this model never changes spacing.
 */
public final class D2FormattingModelBuilder implements FormattingModelBuilder {

    private static final TokenSet CONTAINERS = TokenSet.create(D2Types.BLOCK, D2Types.ARRAY);
    private static final TokenSet BRACES = TokenSet.create(D2Types.LBRACE, D2Types.RBRACE, D2Types.LBRACKET, D2Types.RBRACKET);

    @Override
    public @NotNull FormattingModel createModel(@NotNull FormattingContext context) {
        return FormattingModelProvider.createFormattingModelForPsiFile(context.getContainingFile(),
                new D2Block(context.getContainingFile().getNode()), context.getCodeStyleSettings());
    }

    private static final class D2Block extends AbstractBlock {

        D2Block(@NotNull ASTNode node) {
            super(node, null, null);
        }

        @Override
        protected List<Block> buildChildren() {
            List<Block> blocks = new ArrayList<>();
            for (ASTNode child = myNode.getFirstChildNode(); child != null; child = child.getTreeNext()) {
                if (child.getElementType() != TokenType.WHITE_SPACE && child.getTextLength() > 0) {
                    blocks.add(new D2Block(child));
                }
            }
            return blocks;
        }

        @Override
        public Indent getIndent() {
            ASTNode parent = myNode.getTreeParent();
            IElementType type = myNode.getElementType();
            if (parent != null && CONTAINERS.contains(parent.getElementType()) && !BRACES.contains(type)) {
                return Indent.getNormalIndent();
            }
            return Indent.getNoneIndent();
        }

        @Override
        public @Nullable Spacing getSpacing(@Nullable Block child1, @NotNull Block child2) {
            return null;
        }

        @Override
        public @NotNull ChildAttributes getChildAttributes(int newChildIndex) {
            boolean container = CONTAINERS.contains(myNode.getElementType());
            return new ChildAttributes(container ? Indent.getNormalIndent() : Indent.getNoneIndent(), null);
        }

        @Override
        public boolean isIncomplete() {
            IElementType type = myNode.getElementType();
            ASTNode last = myNode.getLastChildNode();
            IElementType closing = type == D2Types.BLOCK ? D2Types.RBRACE : type == D2Types.ARRAY ? D2Types.RBRACKET : null;
            return closing != null && (last == null || last.getElementType() != closing);
        }

        @Override
        public boolean isLeaf() {
            return myNode.getFirstChildNode() == null;
        }
    }
}
