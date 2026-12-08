package com.hamdiwanis.d2.psi.impl;

import com.hamdiwanis.d2.psi.D2EdgeRef;
import com.hamdiwanis.d2.psi.D2Resolve;
import com.intellij.extapi.psi.ASTWrapperPsiElement;
import com.intellij.lang.ASTNode;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiReference;
import com.intellij.psi.PsiReferenceBase;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** The {@code [0]} of {@code (a -> b)[0]}: points at the connection it selects. */
public abstract class D2EdgeIndexMixin extends ASTWrapperPsiElement {

    protected D2EdgeIndexMixin(@NotNull ASTNode node) {
        super(node);
    }

    @Override
    public PsiReference getReference() {
        if (!(getParent() instanceof D2EdgeRef edgeRef)) {
            return null;
        }
        return new PsiReferenceBase<PsiElement>(this, new TextRange(0, getTextLength()), true) {
            @Override
            public @Nullable PsiElement resolve() {
                return D2Resolve.findConnection(edgeRef);
            }

            @Override
            public PsiElement handleElementRename(@NotNull String newElementName) {
                return getElement();
            }
        };
    }
}
