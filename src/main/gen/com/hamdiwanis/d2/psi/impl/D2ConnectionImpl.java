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

public class D2ConnectionImpl extends ASTWrapperPsiElement implements D2Connection {

  public D2ConnectionImpl(@NotNull ASTNode node) {
    super(node);
  }

  public void accept(@NotNull D2Visitor visitor) {
    visitor.visitConnection(this);
  }

  @Override
  public void accept(@NotNull PsiElementVisitor visitor) {
    if (visitor instanceof D2Visitor) accept((D2Visitor)visitor);
    else super.accept(visitor);
  }

  @Override
  @NotNull
  public List<D2EntityNestedId> getEntityNestedIdList() {
    return PsiTreeUtil.getChildrenOfTypeAsList(this, D2EntityNestedId.class);
  }

  @Override
  @Nullable
  public D2StatementGroup getStatementGroup() {
    return findChildByClass(D2StatementGroup.class);
  }

  @Override
  @Nullable
  public D2Value getValue() {
    return findChildByClass(D2Value.class);
  }

}
