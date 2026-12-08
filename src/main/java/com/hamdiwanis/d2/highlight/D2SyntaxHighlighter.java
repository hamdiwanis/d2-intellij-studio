package com.hamdiwanis.d2.highlight;

import com.hamdiwanis.d2.lexer.D2LexerAdapter;
import com.hamdiwanis.d2.psi.D2Types;
import com.intellij.lexer.Lexer;
import com.intellij.openapi.editor.DefaultLanguageHighlighterColors;
import com.intellij.openapi.editor.HighlighterColors;
import com.intellij.openapi.editor.colors.TextAttributesKey;
import com.intellij.openapi.fileTypes.SyntaxHighlighterBase;
import com.intellij.psi.TokenType;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

import static com.intellij.openapi.editor.colors.TextAttributesKey.createTextAttributesKey;

public final class D2SyntaxHighlighter extends SyntaxHighlighterBase {

    public static final TextAttributesKey KEY = createTextAttributesKey("D2_KEY", DefaultLanguageHighlighterColors.IDENTIFIER);
    public static final TextAttributesKey SHAPE = createTextAttributesKey("D2_SHAPE", DefaultLanguageHighlighterColors.INSTANCE_FIELD);
    public static final TextAttributesKey CLASS = createTextAttributesKey("D2_CLASS", DefaultLanguageHighlighterColors.FUNCTION_DECLARATION);
    public static final TextAttributesKey VARIABLE = createTextAttributesKey("D2_VARIABLE", DefaultLanguageHighlighterColors.GLOBAL_VARIABLE);
    public static final TextAttributesKey BOARD = createTextAttributesKey("D2_BOARD", DefaultLanguageHighlighterColors.CONSTANT);
    public static final TextAttributesKey KEYWORD = createTextAttributesKey("D2_KEYWORD", DefaultLanguageHighlighterColors.KEYWORD);
    public static final TextAttributesKey STRING = createTextAttributesKey("D2_STRING", DefaultLanguageHighlighterColors.STRING);
    public static final TextAttributesKey BLOCK_STRING = createTextAttributesKey("D2_BLOCK_STRING", DefaultLanguageHighlighterColors.STRING);
    public static final TextAttributesKey VALUE = createTextAttributesKey("D2_VALUE", DefaultLanguageHighlighterColors.STRING);
    public static final TextAttributesKey NUMBER = createTextAttributesKey("D2_NUMBER", DefaultLanguageHighlighterColors.NUMBER);
    public static final TextAttributesKey CONSTANT = createTextAttributesKey("D2_CONSTANT", DefaultLanguageHighlighterColors.KEYWORD);
    public static final TextAttributesKey SUBSTITUTION = createTextAttributesKey("D2_SUBSTITUTION", DefaultLanguageHighlighterColors.GLOBAL_VARIABLE);
    public static final TextAttributesKey IMPORT = createTextAttributesKey("D2_IMPORT", DefaultLanguageHighlighterColors.METADATA);
    public static final TextAttributesKey COMMENT = createTextAttributesKey("D2_COMMENT", DefaultLanguageHighlighterColors.LINE_COMMENT);
    public static final TextAttributesKey BLOCK_COMMENT = createTextAttributesKey("D2_BLOCK_COMMENT", DefaultLanguageHighlighterColors.BLOCK_COMMENT);
    public static final TextAttributesKey ARROW = createTextAttributesKey("D2_ARROW", DefaultLanguageHighlighterColors.OPERATION_SIGN);
    public static final TextAttributesKey BRACES = createTextAttributesKey("D2_BRACES", DefaultLanguageHighlighterColors.BRACES);
    public static final TextAttributesKey BRACKETS = createTextAttributesKey("D2_BRACKETS", DefaultLanguageHighlighterColors.BRACKETS);
    public static final TextAttributesKey PARENTHESES = createTextAttributesKey("D2_PARENTHESES", DefaultLanguageHighlighterColors.PARENTHESES);
    public static final TextAttributesKey DOT = createTextAttributesKey("D2_DOT", DefaultLanguageHighlighterColors.DOT);
    public static final TextAttributesKey COLON = createTextAttributesKey("D2_COLON", DefaultLanguageHighlighterColors.OPERATION_SIGN);
    public static final TextAttributesKey SEMICOLON = createTextAttributesKey("D2_SEMICOLON", DefaultLanguageHighlighterColors.SEMICOLON);
    public static final TextAttributesKey BAD_CHARACTER = createTextAttributesKey("D2_BAD_CHARACTER", HighlighterColors.BAD_CHARACTER);

    private static final Map<IElementType, TextAttributesKey> KEYS = new HashMap<>();

    static {
        KEYS.put(D2Types.KEY, KEY);
        KEYS.put(D2Types.STRING, STRING);
        KEYS.put(D2Types.SINGLE_STRING, STRING);
        KEYS.put(D2Types.BLOCK_STRING, BLOCK_STRING);
        KEYS.put(D2Types.UNQUOTED_VALUE, VALUE);
        KEYS.put(D2Types.NUMBER, NUMBER);
        KEYS.put(D2Types.TRUE, CONSTANT);
        KEYS.put(D2Types.FALSE, CONSTANT);
        KEYS.put(D2Types.NULL, CONSTANT);
        KEYS.put(D2Types.SUBSTITUTION, SUBSTITUTION);
        KEYS.put(D2Types.AT, IMPORT);
        KEYS.put(D2Types.SPREAD, IMPORT);
        KEYS.put(D2Types.AMP, KEYWORD);
        KEYS.put(D2Types.NOT_AMP, KEYWORD);
        KEYS.put(D2Types.COMMENT, COMMENT);
        KEYS.put(D2Types.BLOCK_COMMENT, BLOCK_COMMENT);
        KEYS.put(D2Types.ARROW, ARROW);
        KEYS.put(D2Types.BACK_ARROW, ARROW);
        KEYS.put(D2Types.DOUBLE_ARROW, ARROW);
        KEYS.put(D2Types.LINE, ARROW);
        KEYS.put(D2Types.LBRACE, BRACES);
        KEYS.put(D2Types.RBRACE, BRACES);
        KEYS.put(D2Types.LBRACKET, BRACKETS);
        KEYS.put(D2Types.RBRACKET, BRACKETS);
        KEYS.put(D2Types.LPAREN, PARENTHESES);
        KEYS.put(D2Types.RPAREN, PARENTHESES);
        KEYS.put(D2Types.DOT, DOT);
        KEYS.put(D2Types.COLON, COLON);
        KEYS.put(D2Types.SEMICOLON, SEMICOLON);
        KEYS.put(TokenType.BAD_CHARACTER, BAD_CHARACTER);
    }

    @NotNull
    @Override
    public Lexer getHighlightingLexer() {
        return new D2LexerAdapter();
    }

    @Override
    public TextAttributesKey @NotNull [] getTokenHighlights(IElementType tokenType) {
        return pack(KEYS.get(tokenType));
    }
}
