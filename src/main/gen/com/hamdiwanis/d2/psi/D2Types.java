// This is a generated file. Not intended for manual editing.
package com.hamdiwanis.d2.psi;

import com.intellij.psi.tree.IElementType;
import com.intellij.psi.PsiElement;
import com.intellij.lang.ASTNode;
import com.hamdiwanis.d2.psi.impl.*;

public interface D2Types {

  IElementType CLASS_DEF = new D2ElementType("CLASS_DEF");
  IElementType CLASS_STATEMENT = new D2ElementType("CLASS_STATEMENT");
  IElementType CONFIG = new D2ElementType("CONFIG");
  IElementType CONNECTION = new D2ElementType("CONNECTION");
  IElementType DIRECTION_STATEMENT = new D2ElementType("DIRECTION_STATEMENT");
  IElementType ENTITY = new D2ElementType("ENTITY");
  IElementType ENTITY_ID = new D2ElementType("ENTITY_ID");
  IElementType ENTITY_NAME = new D2ElementType("ENTITY_NAME");
  IElementType ENTITY_NESTED_ID = new D2ElementType("ENTITY_NESTED_ID");
  IElementType ICON_STATEMENT = new D2ElementType("ICON_STATEMENT");
  IElementType IMPORT = new D2ElementType("IMPORT");
  IElementType IMPORT_PATH_PART = new D2ElementType("IMPORT_PATH_PART");
  IElementType NESTED_OBJECT = new D2ElementType("NESTED_OBJECT");
  IElementType SHAPE_STATEMENT = new D2ElementType("SHAPE_STATEMENT");
  IElementType STATEMENT = new D2ElementType("STATEMENT");
  IElementType STATEMENT_GROUP = new D2ElementType("STATEMENT_GROUP");
  IElementType STYLE_DEF = new D2ElementType("STYLE_DEF");
  IElementType STYLE_STATEMENT = new D2ElementType("STYLE_STATEMENT");
  IElementType VALUE = new D2ElementType("VALUE");
  IElementType VARS_DEF = new D2ElementType("VARS_DEF");

  IElementType ARROW = new D2TokenType("->");
  IElementType AT = new D2TokenType("@");
  IElementType CLASS = new D2TokenType("class");
  IElementType COLON = new D2TokenType(":");
  IElementType COMMENT = new D2TokenType("comment");
  IElementType DIRECTION = new D2TokenType("direction");
  IElementType DOLLAR = new D2TokenType("$");
  IElementType DOT = new D2TokenType(".");
  IElementType ICON = new D2TokenType("icon");
  IElementType KEY = new D2TokenType("key");
  IElementType LEFT_CURLY_BRACKET = new D2TokenType("{");
  IElementType RIGHT_CURLY_BRACKET = new D2TokenType("}");
  IElementType SEMICOLON = new D2TokenType(";");
  IElementType SHAPE = new D2TokenType("shape");
  IElementType SLASH = new D2TokenType("/");
  IElementType SPREAD = new D2TokenType("...");
  IElementType STRING = new D2TokenType("string");
  IElementType STYLE = new D2TokenType("style");
  IElementType UPDIR = new D2TokenType("..");
  IElementType VARS = new D2TokenType("vars");

  class Factory {
    public static PsiElement createElement(ASTNode node) {
      IElementType type = node.getElementType();
      if (type == CLASS_DEF) {
        return new D2ClassDefImpl(node);
      }
      else if (type == CLASS_STATEMENT) {
        return new D2ClassStatementImpl(node);
      }
      else if (type == CONFIG) {
        return new D2ConfigImpl(node);
      }
      else if (type == CONNECTION) {
        return new D2ConnectionImpl(node);
      }
      else if (type == DIRECTION_STATEMENT) {
        return new D2DirectionStatementImpl(node);
      }
      else if (type == ENTITY) {
        return new D2EntityImpl(node);
      }
      else if (type == ENTITY_ID) {
        return new D2EntityIdImpl(node);
      }
      else if (type == ENTITY_NAME) {
        return new D2EntityNameImpl(node);
      }
      else if (type == ENTITY_NESTED_ID) {
        return new D2EntityNestedIdImpl(node);
      }
      else if (type == ICON_STATEMENT) {
        return new D2IconStatementImpl(node);
      }
      else if (type == IMPORT) {
        return new D2ImportImpl(node);
      }
      else if (type == IMPORT_PATH_PART) {
        return new D2ImportPathPartImpl(node);
      }
      else if (type == NESTED_OBJECT) {
        return new D2NestedObjectImpl(node);
      }
      else if (type == SHAPE_STATEMENT) {
        return new D2ShapeStatementImpl(node);
      }
      else if (type == STATEMENT) {
        return new D2StatementImpl(node);
      }
      else if (type == STATEMENT_GROUP) {
        return new D2StatementGroupImpl(node);
      }
      else if (type == STYLE_DEF) {
        return new D2StyleDefImpl(node);
      }
      else if (type == STYLE_STATEMENT) {
        return new D2StyleStatementImpl(node);
      }
      else if (type == VALUE) {
        return new D2ValueImpl(node);
      }
      else if (type == VARS_DEF) {
        return new D2VarsDefImpl(node);
      }
      throw new AssertionError("Unknown element type: " + type);
    }
  }
}
