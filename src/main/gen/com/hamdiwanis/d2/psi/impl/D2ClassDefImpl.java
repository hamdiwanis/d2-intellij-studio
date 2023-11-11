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

public class D2ClassDefImpl extends ASTWrapperPsiElement implements D2ClassDef {

  public D2ClassDefImpl(@NotNull ASTNode node) {
    super(node);
  }

  public void accept(@NotNull D2Visitor visitor) {
    visitor.visitClassDef(this);
  }

  @Override
  public void accept(@NotNull PsiElementVisitor visitor) {
    if (visitor instanceof D2Visitor) accept((D2Visitor)visitor);
    else super.accept(visitor);
  }

  @Override
  @Nullable
  public D2ClassStatement getClassStatement() {
    return findChildByClass(D2ClassStatement.class);
  }

  @Override
  @Nullable
  public D2NestedObject getNestedObject() {
    return findChildByClass(D2NestedObject.class);
  }

}
