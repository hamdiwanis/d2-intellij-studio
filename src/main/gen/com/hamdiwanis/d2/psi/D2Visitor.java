// This is a generated file. Not intended for manual editing.
package com.hamdiwanis.d2.psi;

import org.jetbrains.annotations.*;
import com.intellij.psi.PsiElementVisitor;
import com.intellij.psi.PsiElement;

public class D2Visitor extends PsiElementVisitor {

  public void visitProperty(@NotNull D2Property o) {
    visitNamedElement(o);
  }

  public void visitNamedElement(@NotNull D2NamedElement o) {
    visitPsiElement(o);
  }

  public void visitPsiElement(@NotNull PsiElement o) {
    visitElement(o);
  }

}
