package com.hamdiwanis.d2.psi.impl;

import com.intellij.extapi.psi.ASTWrapperPsiElement;
import com.intellij.lang.ASTNode;
import org.jetbrains.annotations.NotNull;

public abstract class D2DeclarationMixin extends ASTWrapperPsiElement {

    protected D2DeclarationMixin(@NotNull ASTNode node) {
        super(node);
    }
}
