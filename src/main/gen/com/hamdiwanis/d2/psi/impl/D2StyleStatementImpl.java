// This is a generated file. Not intended for manual editing.
package com.hamdiwanis.d2.psi.impl;

import java.util.List;
import org.jetbrains.annotations.*;
import com.intellij.lang.ASTNode;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementVisitor;
import com.intellij.psi.util.PsiTreeUtil;
import static com.hamdiwanis.d2.psi.D2Types.*;
import com.intellij.extapi.psi.ASTWrapperPsiElement;
import com.hamdiwanis.d2.psi.*;

public class D2StyleStatementImpl extends ASTWrapperPsiElement implements D2StyleStatement {

  public D2StyleStatementImpl(@NotNull ASTNode node) {
    super(node);
  }

  public void accept(@NotNull D2Visitor visitor) {
    visitor.visitStyleStatement(this);
  }

  @Override
  public void accept(@NotNull PsiElementVisitor visitor) {
    if (visitor instanceof D2Visitor) accept((D2Visitor)visitor);
    else super.accept(visitor);
  }

  @Override
  @NotNull
  public D2Value getValue() {
    return findNotNullChildByClass(D2Value.class);
  }

  @Override
  @NotNull
  public PsiElement getKey() {
    return findNotNullChildByType(KEY);
  }

}
