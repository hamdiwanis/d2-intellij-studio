package com.hamdiwanis.d2;

import com.intellij.lexer.FlexLexer;
import com.intellij.psi.tree.IElementType;

import static com.intellij.psi.TokenType.BAD_CHARACTER;
import static com.intellij.psi.TokenType.WHITE_SPACE;
import static com.hamdiwanis.d2.psi.D2Types.*;

%%

%{
  public _D2Lexer() {
    this((java.io.Reader)null);
  }
%}

%public
%class _D2Lexer
%implements FlexLexer
%function advance
%type IElementType
%unicode

EOL=\R
WHITE_SPACE=\s+

SPACE=[ \t\n\x0B\f\r]+
COMMENT=#.*
KEY=[a-zA-Z0-9_-]*
STRING=\".*\"

%%
<YYINITIAL> {
  {WHITE_SPACE}       { return WHITE_SPACE; }

  "{"                 { return LEFT_CURLY_BRACKET; }
  "}"                 { return RIGHT_CURLY_BRACKET; }
  ":"                 { return COLON; }
  ";"                 { return SEMICOLON; }
  "."                 { return DOT; }
  "->"                { return ARROW; }
  ".."                { return UPDIR; }
  "/"                 { return SLASH; }
  "..."               { return SPREAD; }
  "@"                 { return AT; }
  "$"                 { return DOLLAR; }
  "style"             { return STYLE; }
  "class"             { return CLASS; }
  "vars"              { return VARS; }
  "direction"         { return DIRECTION; }
  "icon"              { return ICON; }
  "shape"             { return SHAPE; }

  {SPACE}             { return SPACE; }
  {COMMENT}           { return COMMENT; }
  {KEY}               { return KEY; }
  {STRING}            { return STRING; }

}

[^] { return BAD_CHARACTER; }
