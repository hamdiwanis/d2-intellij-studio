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

public class D2StatementImpl extends ASTWrapperPsiElement implements D2Statement {

  public D2StatementImpl(@NotNull ASTNode node) {
    super(node);
  }

  public void accept(@NotNull D2Visitor visitor) {
    visitor.visitStatement(this);
  }

  @Override
  public void accept(@NotNull PsiElementVisitor visitor) {
    if (visitor instanceof D2Visitor) accept((D2Visitor)visitor);
    else super.accept(visitor);
  }

  @Override
  @Nullable
  public D2ClassDef getClassDef() {
    return findChildByClass(D2ClassDef.class);
  }

  @Override
  @Nullable
  public D2Connection getConnection() {
    return findChildByClass(D2Connection.class);
  }

  @Override
  @Nullable
  public D2DirectionStatement getDirectionStatement() {
    return findChildByClass(D2DirectionStatement.class);
  }

  @Override
  @Nullable
  public D2Entity getEntity() {
    return findChildByClass(D2Entity.class);
  }

  @Override
  @Nullable
  public D2IconStatement getIconStatement() {
    return findChildByClass(D2IconStatement.class);
  }

  @Override
  @Nullable
  public D2Import getImport() {
    return findChildByClass(D2Import.class);
  }

  @Override
  @Nullable
  public D2ShapeStatement getShapeStatement() {
    return findChildByClass(D2ShapeStatement.class);
  }

  @Override
  @Nullable
  public D2StyleDef getStyleDef() {
    return findChildByClass(D2StyleDef.class);
  }

  @Override
  @Nullable
  public D2VarsDef getVarsDef() {
    return findChildByClass(D2VarsDef.class);
  }

}
