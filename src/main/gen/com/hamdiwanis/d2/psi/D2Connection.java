// This is a generated file. Not intended for manual editing.
package com.hamdiwanis.d2.psi;

import java.util.List;
import org.jetbrains.annotations.*;
import com.intellij.psi.PsiElement;

public interface D2Connection extends PsiElement {

  @NotNull
  List<D2EntityNestedId> getEntityNestedIdList();

  @Nullable
  D2StatementGroup getStatementGroup();

  @Nullable
  D2Value getValue();

}
