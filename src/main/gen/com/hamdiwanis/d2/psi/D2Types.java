// This is a generated file. Not intended for manual editing.
package com.hamdiwanis.d2.psi;

import com.intellij.psi.tree.IElementType;
import com.intellij.psi.PsiElement;
import com.intellij.lang.ASTNode;
import com.hamdiwanis.d2.psi.impl.*;

public interface D2Types {

  IElementType PROPERTY = new D2ElementType("PROPERTY");

  IElementType COMMENT = new D2TokenType("COMMENT");
  IElementType CRLF = new D2TokenType("CRLF");
  IElementType KEY = new D2TokenType("KEY");
  IElementType SEPARATOR = new D2TokenType("SEPARATOR");
  IElementType VALUE = new D2TokenType("VALUE");

  class Factory {
    public static PsiElement createElement(ASTNode node) {
      IElementType type = node.getElementType();
      if (type == PROPERTY) {
        return new D2PropertyImpl(node);
      }
      throw new AssertionError("Unknown element type: " + type);
    }
  }
}
