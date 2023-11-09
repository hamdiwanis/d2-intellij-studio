package com.hamdiwanis.d2.psi.impl;

import com.intellij.extapi.psi.ASTWrapperPsiElement;
import com.intellij.lang.ASTNode;
import com.hamdiwanis.d2.psi.D2NamedElement;
import org.jetbrains.annotations.NotNull;

public abstract class D2NamedElementImpl extends ASTWrapperPsiElement implements D2NamedElement {

    public D2NamedElementImpl(@NotNull ASTNode node) {
        super(node);
    }

}