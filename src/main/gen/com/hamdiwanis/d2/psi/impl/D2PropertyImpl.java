// This is a generated file. Not intended for manual editing.
package com.hamdiwanis.d2.psi.impl;

import java.util.List;
import org.jetbrains.annotations.*;
import com.intellij.lang.ASTNode;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementVisitor;
import com.intellij.psi.util.PsiTreeUtil;
import static com.hamdiwanis.d2.psi.D2Types.*;
import com.hamdiwanis.d2.psi.*;

public class D2PropertyImpl extends D2NamedElementImpl implements D2Property {

  public D2PropertyImpl(@NotNull ASTNode node) {
    super(node);
  }

  public void accept(@NotNull D2Visitor visitor) {
    visitor.visitProperty(this);
  }

  @Override
  public void accept(@NotNull PsiElementVisitor visitor) {
    if (visitor instanceof D2Visitor) accept((D2Visitor)visitor);
    else super.accept(visitor);
  }

  @Override
  public String getKey() {
    return D2PsiImplUtil.getKey(this);
  }

  @Override
  public String getValue() {
    return D2PsiImplUtil.getValue(this);
  }

  @Override
  public String getName() {
    return D2PsiImplUtil.getName(this);
  }

  @Override
  public PsiElement setName(String newName) {
    return D2PsiImplUtil.setName(this, newName);
  }

  @Override
  public PsiElement getNameIdentifier() {
    return D2PsiImplUtil.getNameIdentifier(this);
  }

}
