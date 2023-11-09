package com.hamdiwanis.d2;

import com.intellij.lang.refactoring.RefactoringSupportProvider;
import com.intellij.psi.PsiElement;
import com.hamdiwanis.d2.psi.D2Property;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

final class D2RefactoringSupportProvider extends RefactoringSupportProvider {

    @Override
    public boolean isMemberInplaceRenameAvailable(@NotNull PsiElement elementToRename, @Nullable PsiElement context) {
        return (elementToRename instanceof D2Property);
    }

}