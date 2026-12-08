package com.hamdiwanis.d2.lexer;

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

// YYINITIAL  - key position: start of a statement, up to the ':'
// VALUE      - after ':' or '@', up to the end of the line (labels may contain '.', ':' and spaces)
// ARRAY      - inside [ ... ] in value position
// BLOCK*     - inside a |...| block string; one state per delimiter so no lexer fields are needed
// DOC        - inside a """ block comment
%state VALUE ARRAY BLOCK1 BLOCK2 BLOCK3 BLOCKTICK DOC

EOL=\R
WS=[ \t\f]+
ANY_WS=[ \t\f\r\n]+
COMMENT="#"[^\r\n]*
STRING=\"([^\"\\\r\n]|\\[^\r\n])*\"?
SINGLE_STRING='[^'\r\n]*'?
SUBST="${"[^}\r\n]*"}"
NUMBER=-?[0-9]+(\.[0-9]+)?

// Keys: words that may contain single dashes and spaces, e.g. "my-shape", "API Gateway",
// and class-shape members such as "+method(a int)".
KS=[^ \t\f\r\n.:;{}\[\]()#&@$\"'|<>\-]
KI=[^ \t\f\r\n.:;{}\[\]()#@$\"|<>\-]
KPAREN="("[^()\r\n:;{}]*")"
KWORD="-"?{KS}({KI}|{KPAREN}|"-"{KI})*
KEY={KWORD}([ \t]+{KWORD})*

// Unquoted values: everything up to the end of the line, ';', '{' or '}'.
// A '#' only starts a comment after whitespace, so URLs with fragments stay intact.
VS=[^ \t\f\r\n;{}\[\]#|\"'@]
VB=[^ \t\f\r\n;{}]
VBN=[^ \t\f\r\n;{}#]
UNQUOTED=({SUBST}|{VS})({SUBST}|{VB})*([ \t]+({SUBST}|{VBN})({SUBST}|{VB})*)*

AS=[^ \t\f\r\n;{}\[\]#\"'@.]
AB=[^ \t\f\r\n;{}\[\]]
ARRAY_ITEM={AS}{AB}*([ \t]+{AB}+)*

%%
<YYINITIAL> {
  {ANY_WS}            { return WHITE_SPACE; }
  {COMMENT}           { return COMMENT; }
  "\"\"\""            { yybegin(DOC); return BLOCK_COMMENT; }

  "{"                 { return LBRACE; }
  "}"                 { return RBRACE; }
  "["                 { return LBRACKET; }
  "]"                 { return RBRACKET; }
  "("                 { return LPAREN; }
  ")"                 { return RPAREN; }
  ":"                 { yybegin(VALUE); return COLON; }
  ";"                 { return SEMICOLON; }
  "."                 { return DOT; }
  "..."               { return SPREAD; }
  "@"                 { yybegin(VALUE); return AT; }
  "&"                 { return AMP; }
  "!&"                { return NOT_AMP; }

  "<" "-"+ ">"        { return DOUBLE_ARROW; }
  "-"+ ">"            { return ARROW; }
  "<" "-"+            { return BACK_ARROW; }
  "--" "-"*           { return LINE; }

  {SUBST}             { return SUBSTITUTION; }
  {STRING}            { return STRING; }
  {SINGLE_STRING}     { return SINGLE_STRING; }
  {KEY}               { return KEY; }
}

<VALUE> {
  {WS}                { return WHITE_SPACE; }
  {EOL}               { yybegin(YYINITIAL); return WHITE_SPACE; }
  {COMMENT}           { return COMMENT; }

  ";"                 { yybegin(YYINITIAL); return SEMICOLON; }
  "{"                 { yybegin(YYINITIAL); return LBRACE; }
  "}"                 { yybegin(YYINITIAL); return RBRACE; }
  "["                 { yybegin(ARRAY); return LBRACKET; }
  "]"                 { return RBRACKET; }
  "@"                 { return AT; }

  "|"                 { yybegin(BLOCK1); return BLOCK_STRING; }
  "||"                { yybegin(BLOCK2); return BLOCK_STRING; }
  "|||"               { yybegin(BLOCK3); return BLOCK_STRING; }
  "|`"                { yybegin(BLOCKTICK); return BLOCK_STRING; }

  {STRING}            { return STRING; }
  {SINGLE_STRING}     { return SINGLE_STRING; }
  {NUMBER}            { return NUMBER; }
  "true"              { return TRUE; }
  "false"             { return FALSE; }
  "null"              { return NULL; }
  {SUBST}             { return SUBSTITUTION; }
  {UNQUOTED}          { return UNQUOTED_VALUE; }
}

<ARRAY> {
  {ANY_WS}            { return WHITE_SPACE; }
  {COMMENT}           { return COMMENT; }
  ";"                 { return SEMICOLON; }
  "["                 { return LBRACKET; }
  "]"                 { yybegin(VALUE); return RBRACKET; }
  "{"                 { yybegin(YYINITIAL); return LBRACE; }
  "}"                 { yybegin(YYINITIAL); return RBRACE; }
  "..."               { return SPREAD; }
  "@"                 { return AT; }
  {STRING}            { return STRING; }
  {SINGLE_STRING}     { return SINGLE_STRING; }
  {NUMBER}            { return NUMBER; }
  {SUBST}             { return SUBSTITUTION; }
  {ARRAY_ITEM}        { return UNQUOTED_VALUE; }
}

<BLOCK1> {
  [^|]+               { return BLOCK_STRING; }
  "|"                 { yybegin(YYINITIAL); return BLOCK_STRING; }
}

<BLOCK2> {
  [^|]+               { return BLOCK_STRING; }
  "|"                 { return BLOCK_STRING; }
  "||"                { yybegin(YYINITIAL); return BLOCK_STRING; }
}

<BLOCK3> {
  [^|]+               { return BLOCK_STRING; }
  "|" | "||"          { return BLOCK_STRING; }
  "|||"               { yybegin(YYINITIAL); return BLOCK_STRING; }
}

<BLOCKTICK> {
  [^`]+               { return BLOCK_STRING; }
  "`"                 { return BLOCK_STRING; }
  "`|"                { yybegin(YYINITIAL); return BLOCK_STRING; }
}

<DOC> {
  [^\"]+              { return BLOCK_COMMENT; }
  "\""                { return BLOCK_COMMENT; }
  "\"\"\""            { yybegin(YYINITIAL); return BLOCK_COMMENT; }
}

[^]                   { return BAD_CHARACTER; }
