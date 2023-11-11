// This is a generated file. Not intended for manual editing.
package com.hamdiwanis.d2.parser;

import com.intellij.lang.PsiBuilder;
import com.intellij.lang.PsiBuilder.Marker;
import static com.hamdiwanis.d2.psi.D2Types.*;
import static com.intellij.lang.parser.GeneratedParserUtilBase.*;
import com.intellij.psi.tree.IElementType;
import com.intellij.lang.ASTNode;
import com.intellij.psi.tree.TokenSet;
import com.intellij.lang.PsiParser;
import com.intellij.lang.LightPsiParser;

@SuppressWarnings({"SimplifiableIfStatement", "UnusedAssignment"})
public class D2Parser implements PsiParser, LightPsiParser {

  public ASTNode parse(IElementType t, PsiBuilder b) {
    parseLight(t, b);
    return b.getTreeBuilt();
  }

  public void parseLight(IElementType t, PsiBuilder b) {
    boolean r;
    b = adapt_builder_(t, b, this, null);
    Marker m = enter_section_(b, 0, _COLLAPSE_, null);
    r = parse_root_(t, b);
    exit_section_(b, 0, m, t, r, true, TRUE_CONDITION);
  }

  protected boolean parse_root_(IElementType t, PsiBuilder b) {
    return parse_root_(t, b, 0);
  }

  static boolean parse_root_(IElementType t, PsiBuilder b, int l) {
    return d2File(b, l + 1);
  }

  /* ********************************************************** */
  // "class" ":" nested_object | Class_Statement
  public static boolean ClassDef(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "ClassDef")) return false;
    if (!nextTokenIs(b, CLASS)) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = ClassDef_0(b, l + 1);
    if (!r) r = Class_Statement(b, l + 1);
    exit_section_(b, m, CLASS_DEF, r);
    return r;
  }

  // "class" ":" nested_object
  private static boolean ClassDef_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "ClassDef_0")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeTokens(b, 0, CLASS, COLON);
    r = r && nested_object(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  /* ********************************************************** */
  // "class" ":" key ";"?
  public static boolean Class_Statement(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Class_Statement")) return false;
    if (!nextTokenIs(b, CLASS)) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeTokens(b, 0, CLASS, COLON, KEY);
    r = r && Class_Statement_3(b, l + 1);
    exit_section_(b, m, CLASS_STATEMENT, r);
    return r;
  }

  // ";"?
  private static boolean Class_Statement_3(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Class_Statement_3")) return false;
    consumeToken(b, SEMICOLON);
    return true;
  }

  /* ********************************************************** */
  // Entity_Nested_Id "->" Entity_Nested_Id (":" (value Statement_Group | value | Statement_Group))? ";"?
  public static boolean Connection(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Connection")) return false;
    boolean r;
    Marker m = enter_section_(b, l, _NONE_, CONNECTION, "<connection>");
    r = Entity_Nested_Id(b, l + 1);
    r = r && consumeToken(b, ARROW);
    r = r && Entity_Nested_Id(b, l + 1);
    r = r && Connection_3(b, l + 1);
    r = r && Connection_4(b, l + 1);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  // (":" (value Statement_Group | value | Statement_Group))?
  private static boolean Connection_3(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Connection_3")) return false;
    Connection_3_0(b, l + 1);
    return true;
  }

  // ":" (value Statement_Group | value | Statement_Group)
  private static boolean Connection_3_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Connection_3_0")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeToken(b, COLON);
    r = r && Connection_3_0_1(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  // value Statement_Group | value | Statement_Group
  private static boolean Connection_3_0_1(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Connection_3_0_1")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = Connection_3_0_1_0(b, l + 1);
    if (!r) r = value(b, l + 1);
    if (!r) r = Statement_Group(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  // value Statement_Group
  private static boolean Connection_3_0_1_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Connection_3_0_1_0")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = value(b, l + 1);
    r = r && Statement_Group(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  // ";"?
  private static boolean Connection_4(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Connection_4")) return false;
    consumeToken(b, SEMICOLON);
    return true;
  }

  /* ********************************************************** */
  // "direction" ":" ("right" | "down" | "up" | "left") ";"?
  public static boolean Direction_Statement(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Direction_Statement")) return false;
    if (!nextTokenIs(b, DIRECTION)) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeTokens(b, 0, DIRECTION, COLON);
    r = r && Direction_Statement_2(b, l + 1);
    r = r && Direction_Statement_3(b, l + 1);
    exit_section_(b, m, DIRECTION_STATEMENT, r);
    return r;
  }

  // "right" | "down" | "up" | "left"
  private static boolean Direction_Statement_2(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Direction_Statement_2")) return false;
    boolean r;
    r = consumeToken(b, "right");
    if (!r) r = consumeToken(b, "down");
    if (!r) r = consumeToken(b, "up");
    if (!r) r = consumeToken(b, "left");
    return r;
  }

  // ";"?
  private static boolean Direction_Statement_3(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Direction_Statement_3")) return false;
    consumeToken(b, SEMICOLON);
    return true;
  }

  /* ********************************************************** */
  // Entity_Id (":" (Entity_Name Statement_Group | Entity_Name | Statement_Group))?
  public static boolean Entity(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Entity")) return false;
    boolean r;
    Marker m = enter_section_(b, l, _NONE_, ENTITY, "<entity>");
    r = Entity_Id(b, l + 1);
    r = r && Entity_1(b, l + 1);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  // (":" (Entity_Name Statement_Group | Entity_Name | Statement_Group))?
  private static boolean Entity_1(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Entity_1")) return false;
    Entity_1_0(b, l + 1);
    return true;
  }

  // ":" (Entity_Name Statement_Group | Entity_Name | Statement_Group)
  private static boolean Entity_1_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Entity_1_0")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeToken(b, COLON);
    r = r && Entity_1_0_1(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  // Entity_Name Statement_Group | Entity_Name | Statement_Group
  private static boolean Entity_1_0_1(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Entity_1_0_1")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = Entity_1_0_1_0(b, l + 1);
    if (!r) r = Entity_Name(b, l + 1);
    if (!r) r = Statement_Group(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  // Entity_Name Statement_Group
  private static boolean Entity_1_0_1_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Entity_1_0_1_0")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = Entity_Name(b, l + 1);
    r = r && Statement_Group(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  /* ********************************************************** */
  // value
  public static boolean Entity_Id(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Entity_Id")) return false;
    boolean r;
    Marker m = enter_section_(b, l, _NONE_, ENTITY_ID, "<entity id>");
    r = value(b, l + 1);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  /* ********************************************************** */
  // value
  public static boolean Entity_Name(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Entity_Name")) return false;
    boolean r;
    Marker m = enter_section_(b, l, _NONE_, ENTITY_NAME, "<entity name>");
    r = value(b, l + 1);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  /* ********************************************************** */
  // Entity_Id("." Entity_Id)*
  public static boolean Entity_Nested_Id(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Entity_Nested_Id")) return false;
    boolean r;
    Marker m = enter_section_(b, l, _NONE_, ENTITY_NESTED_ID, "<entity nested id>");
    r = Entity_Id(b, l + 1);
    r = r && Entity_Nested_Id_1(b, l + 1);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  // ("." Entity_Id)*
  private static boolean Entity_Nested_Id_1(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Entity_Nested_Id_1")) return false;
    while (true) {
      int c = current_position_(b);
      if (!Entity_Nested_Id_1_0(b, l + 1)) break;
      if (!empty_element_parsed_guard_(b, "Entity_Nested_Id_1", c)) break;
    }
    return true;
  }

  // "." Entity_Id
  private static boolean Entity_Nested_Id_1_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Entity_Nested_Id_1_0")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeToken(b, DOT);
    r = r && Entity_Id(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  /* ********************************************************** */
  // "icon" ":" value ";"?
  public static boolean Icon_Statement(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Icon_Statement")) return false;
    if (!nextTokenIs(b, ICON)) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeTokens(b, 0, ICON, COLON);
    r = r && value(b, l + 1);
    r = r && Icon_Statement_3(b, l + 1);
    exit_section_(b, m, ICON_STATEMENT, r);
    return r;
  }

  // ";"?
  private static boolean Icon_Statement_3(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Icon_Statement_3")) return false;
    consumeToken(b, SEMICOLON);
    return true;
  }

  /* ********************************************************** */
  // "..."?"@"Import_Path_Part("/" Import_Path_Part)*  ";"?
  public static boolean Import(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Import")) return false;
    if (!nextTokenIs(b, "<import>", AT, SPREAD)) return false;
    boolean r;
    Marker m = enter_section_(b, l, _NONE_, IMPORT, "<import>");
    r = Import_0(b, l + 1);
    r = r && consumeToken(b, AT);
    r = r && Import_Path_Part(b, l + 1);
    r = r && Import_3(b, l + 1);
    r = r && Import_4(b, l + 1);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  // "..."?
  private static boolean Import_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Import_0")) return false;
    consumeToken(b, SPREAD);
    return true;
  }

  // ("/" Import_Path_Part)*
  private static boolean Import_3(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Import_3")) return false;
    while (true) {
      int c = current_position_(b);
      if (!Import_3_0(b, l + 1)) break;
      if (!empty_element_parsed_guard_(b, "Import_3", c)) break;
    }
    return true;
  }

  // "/" Import_Path_Part
  private static boolean Import_3_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Import_3_0")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeToken(b, SLASH);
    r = r && Import_Path_Part(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  // ";"?
  private static boolean Import_4(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Import_4")) return false;
    consumeToken(b, SEMICOLON);
    return true;
  }

  /* ********************************************************** */
  // ".."  | key
  public static boolean Import_Path_Part(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Import_Path_Part")) return false;
    if (!nextTokenIs(b, "<import path part>", KEY, UPDIR)) return false;
    boolean r;
    Marker m = enter_section_(b, l, _NONE_, IMPORT_PATH_PART, "<import path part>");
    r = consumeToken(b, UPDIR);
    if (!r) r = consumeToken(b, KEY);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  /* ********************************************************** */
  // "shape" ":" ("rectangle" | "square" | "page" | "parallelogram"| "document"| "cylinder"| "queue"| "package"| "step" | "callout"| "stored_data"| "person"| "diamond"| "oval"| "circle"| "hexagon"| "cloud"| "image" | "sequence_diagram") ";"?
  public static boolean Shape_Statement(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Shape_Statement")) return false;
    if (!nextTokenIs(b, SHAPE)) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeTokens(b, 0, SHAPE, COLON);
    r = r && Shape_Statement_2(b, l + 1);
    r = r && Shape_Statement_3(b, l + 1);
    exit_section_(b, m, SHAPE_STATEMENT, r);
    return r;
  }

  // "rectangle" | "square" | "page" | "parallelogram"| "document"| "cylinder"| "queue"| "package"| "step" | "callout"| "stored_data"| "person"| "diamond"| "oval"| "circle"| "hexagon"| "cloud"| "image" | "sequence_diagram"
  private static boolean Shape_Statement_2(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Shape_Statement_2")) return false;
    boolean r;
    r = consumeToken(b, "rectangle");
    if (!r) r = consumeToken(b, "square");
    if (!r) r = consumeToken(b, "page");
    if (!r) r = consumeToken(b, "parallelogram");
    if (!r) r = consumeToken(b, "document");
    if (!r) r = consumeToken(b, "cylinder");
    if (!r) r = consumeToken(b, "queue");
    if (!r) r = consumeToken(b, "package");
    if (!r) r = consumeToken(b, "step");
    if (!r) r = consumeToken(b, "callout");
    if (!r) r = consumeToken(b, "stored_data");
    if (!r) r = consumeToken(b, "person");
    if (!r) r = consumeToken(b, "diamond");
    if (!r) r = consumeToken(b, "oval");
    if (!r) r = consumeToken(b, "circle");
    if (!r) r = consumeToken(b, "hexagon");
    if (!r) r = consumeToken(b, "cloud");
    if (!r) r = consumeToken(b, "image");
    if (!r) r = consumeToken(b, "sequence_diagram");
    return r;
  }

  // ";"?
  private static boolean Shape_Statement_3(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Shape_Statement_3")) return false;
    consumeToken(b, SEMICOLON);
    return true;
  }

  /* ********************************************************** */
  // Import | Connection | Entity | Style_Def | ClassDef | Vars_Def | Direction_Statement | Icon_Statement | Shape_Statement
  public static boolean Statement(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Statement")) return false;
    boolean r;
    Marker m = enter_section_(b, l, _NONE_, STATEMENT, "<statement>");
    r = Import(b, l + 1);
    if (!r) r = Connection(b, l + 1);
    if (!r) r = Entity(b, l + 1);
    if (!r) r = Style_Def(b, l + 1);
    if (!r) r = ClassDef(b, l + 1);
    if (!r) r = Vars_Def(b, l + 1);
    if (!r) r = Direction_Statement(b, l + 1);
    if (!r) r = Icon_Statement(b, l + 1);
    if (!r) r = Shape_Statement(b, l + 1);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  /* ********************************************************** */
  // !<<eof>> Statement
  static boolean StatementItem(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "StatementItem")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = StatementItem_0(b, l + 1);
    r = r && Statement(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  // !<<eof>>
  private static boolean StatementItem_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "StatementItem_0")) return false;
    boolean r;
    Marker m = enter_section_(b, l, _NOT_);
    r = !eof(b, l + 1);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  /* ********************************************************** */
  // "{" Statement* "}"
  public static boolean Statement_Group(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Statement_Group")) return false;
    if (!nextTokenIs(b, LEFT_CURLY_BRACKET)) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeToken(b, LEFT_CURLY_BRACKET);
    r = r && Statement_Group_1(b, l + 1);
    r = r && consumeToken(b, RIGHT_CURLY_BRACKET);
    exit_section_(b, m, STATEMENT_GROUP, r);
    return r;
  }

  // Statement*
  private static boolean Statement_Group_1(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Statement_Group_1")) return false;
    while (true) {
      int c = current_position_(b);
      if (!Statement(b, l + 1)) break;
      if (!empty_element_parsed_guard_(b, "Statement_Group_1", c)) break;
    }
    return true;
  }

  /* ********************************************************** */
  // "style" ":" config | Style_Statement
  public static boolean Style_Def(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Style_Def")) return false;
    if (!nextTokenIs(b, STYLE)) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = Style_Def_0(b, l + 1);
    if (!r) r = Style_Statement(b, l + 1);
    exit_section_(b, m, STYLE_DEF, r);
    return r;
  }

  // "style" ":" config
  private static boolean Style_Def_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Style_Def_0")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeTokens(b, 0, STYLE, COLON);
    r = r && config(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  /* ********************************************************** */
  // "style" "." key ":" value ";"?
  public static boolean Style_Statement(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Style_Statement")) return false;
    if (!nextTokenIs(b, STYLE)) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeTokens(b, 0, STYLE, DOT, KEY, COLON);
    r = r && value(b, l + 1);
    r = r && Style_Statement_5(b, l + 1);
    exit_section_(b, m, STYLE_STATEMENT, r);
    return r;
  }

  // ";"?
  private static boolean Style_Statement_5(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Style_Statement_5")) return false;
    consumeToken(b, SEMICOLON);
    return true;
  }

  /* ********************************************************** */
  // "vars" ":" config
  public static boolean Vars_Def(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "Vars_Def")) return false;
    if (!nextTokenIs(b, VARS)) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeTokens(b, 0, VARS, COLON);
    r = r && config(b, l + 1);
    exit_section_(b, m, VARS_DEF, r);
    return r;
  }

  /* ********************************************************** */
  // "{" (((key)"."?)* ":" (value | config) ";"?)* "}"
  public static boolean config(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "config")) return false;
    if (!nextTokenIs(b, LEFT_CURLY_BRACKET)) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeToken(b, LEFT_CURLY_BRACKET);
    r = r && config_1(b, l + 1);
    r = r && consumeToken(b, RIGHT_CURLY_BRACKET);
    exit_section_(b, m, CONFIG, r);
    return r;
  }

  // (((key)"."?)* ":" (value | config) ";"?)*
  private static boolean config_1(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "config_1")) return false;
    while (true) {
      int c = current_position_(b);
      if (!config_1_0(b, l + 1)) break;
      if (!empty_element_parsed_guard_(b, "config_1", c)) break;
    }
    return true;
  }

  // ((key)"."?)* ":" (value | config) ";"?
  private static boolean config_1_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "config_1_0")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = config_1_0_0(b, l + 1);
    r = r && consumeToken(b, COLON);
    r = r && config_1_0_2(b, l + 1);
    r = r && config_1_0_3(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  // ((key)"."?)*
  private static boolean config_1_0_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "config_1_0_0")) return false;
    while (true) {
      int c = current_position_(b);
      if (!config_1_0_0_0(b, l + 1)) break;
      if (!empty_element_parsed_guard_(b, "config_1_0_0", c)) break;
    }
    return true;
  }

  // (key)"."?
  private static boolean config_1_0_0_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "config_1_0_0_0")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeToken(b, KEY);
    r = r && config_1_0_0_0_1(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  // "."?
  private static boolean config_1_0_0_0_1(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "config_1_0_0_0_1")) return false;
    consumeToken(b, DOT);
    return true;
  }

  // value | config
  private static boolean config_1_0_2(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "config_1_0_2")) return false;
    boolean r;
    r = value(b, l + 1);
    if (!r) r = config(b, l + 1);
    return r;
  }

  // ";"?
  private static boolean config_1_0_3(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "config_1_0_3")) return false;
    consumeToken(b, SEMICOLON);
    return true;
  }

  /* ********************************************************** */
  // StatementItem *
  static boolean d2File(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "d2File")) return false;
    while (true) {
      int c = current_position_(b);
      if (!StatementItem(b, l + 1)) break;
      if (!empty_element_parsed_guard_(b, "d2File", c)) break;
    }
    return true;
  }

  /* ********************************************************** */
  // "{" (key ":" config)* "}"
  public static boolean nested_object(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "nested_object")) return false;
    if (!nextTokenIs(b, LEFT_CURLY_BRACKET)) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeToken(b, LEFT_CURLY_BRACKET);
    r = r && nested_object_1(b, l + 1);
    r = r && consumeToken(b, RIGHT_CURLY_BRACKET);
    exit_section_(b, m, NESTED_OBJECT, r);
    return r;
  }

  // (key ":" config)*
  private static boolean nested_object_1(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "nested_object_1")) return false;
    while (true) {
      int c = current_position_(b);
      if (!nested_object_1_0(b, l + 1)) break;
      if (!empty_element_parsed_guard_(b, "nested_object_1", c)) break;
    }
    return true;
  }

  // key ":" config
  private static boolean nested_object_1_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "nested_object_1_0")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeTokens(b, 0, KEY, COLON);
    r = r && config(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  /* ********************************************************** */
  // key | string | "$" "{" key "}"
  public static boolean value(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "value")) return false;
    boolean r;
    Marker m = enter_section_(b, l, _NONE_, VALUE, "<value>");
    r = consumeToken(b, KEY);
    if (!r) r = consumeToken(b, STRING);
    if (!r) r = parseTokens(b, 0, DOLLAR, LEFT_CURLY_BRACKET, KEY, RIGHT_CURLY_BRACKET);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

}
