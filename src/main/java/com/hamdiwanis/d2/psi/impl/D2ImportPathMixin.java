package com.hamdiwanis.d2.psi.impl;

import com.hamdiwanis.d2.psi.D2ImportPath;
import com.hamdiwanis.d2.reference.D2ImportReference;
import com.intellij.extapi.psi.ASTWrapperPsiElement;
import com.intellij.lang.ASTNode;
import com.intellij.psi.PsiReference;
import org.jetbrains.annotations.NotNull;

public abstract class D2ImportPathMixin extends ASTWrapperPsiElement {

    protected D2ImportPathMixin(@NotNull ASTNode node) {
        super(node);
    }

    @Override
    public PsiReference getReference() {
        return new D2ImportReference((D2ImportPath) this);
    }
}
