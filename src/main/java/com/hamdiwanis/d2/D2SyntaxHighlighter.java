package com.hamdiwanis.d2;

import com.intellij.lexer.Lexer;
import com.intellij.openapi.editor.DefaultLanguageHighlighterColors;
import com.intellij.openapi.editor.HighlighterColors;
import com.intellij.openapi.editor.colors.TextAttributesKey;
import com.intellij.openapi.fileTypes.SyntaxHighlighterBase;
import com.intellij.psi.TokenType;
import com.intellij.psi.tree.IElementType;
import com.hamdiwanis.d2.psi.D2Types;
import org.jetbrains.annotations.NotNull;


public class D2SyntaxHighlighter extends SyntaxHighlighterBase {
    private static final TextAttributesKey[] EMPTY = new TextAttributesKey[0];

    private static final TextAttributesKey[] BAD_CHARACTER = new TextAttributesKey[]{HighlighterColors.BAD_CHARACTER};

    private static final TextAttributesKey[] CONSTANT = new TextAttributesKey[]{DefaultLanguageHighlighterColors.CONSTANT};

    private static final TextAttributesKey[] NUMBER = new TextAttributesKey[]{DefaultLanguageHighlighterColors.NUMBER};

    private static final TextAttributesKey[] STRING = new TextAttributesKey[]{DefaultLanguageHighlighterColors.STRING};

    private static final TextAttributesKey[] LINE_COMMENT = new TextAttributesKey[]{DefaultLanguageHighlighterColors.LINE_COMMENT};

    @NotNull
    @Override
    public Lexer getHighlightingLexer() {
        return new D2LexerAdapter();
    }

    @Override
    public TextAttributesKey @NotNull [] getTokenHighlights(IElementType tokenType) {
        if (
                tokenType.equals(D2Types.AT) ||
                        tokenType.equals(D2Types.ARROW) ||
                        tokenType.equals(D2Types.COLON) ||
                        tokenType.equals(D2Types.DOT) ||
                        tokenType.equals(D2Types.RIGHT_CURLY_BRACKET) ||
                        tokenType.equals(D2Types.LEFT_CURLY_BRACKET) ||
                        tokenType.equals(D2Types.DOLLAR)
        ) {
            return NUMBER;
        }
        if (
                tokenType.equals(D2Types.STYLE) ||
                        tokenType.equals(D2Types.VARS) ||
                        tokenType.equals(D2Types.CLASS) ||
                        tokenType.equals(D2Types.ICON) ||
                        tokenType.equals(D2Types.SHAPE) ||
                        tokenType.equals(D2Types.DIRECTION)
        ) {
            return CONSTANT;
        }
        if (tokenType.equals(D2Types.STRING)) {
            return STRING;
        }
        if (tokenType.equals(D2Types.COMMENT) || tokenType.equals(D2Types.SEMICOLON)) {
            return LINE_COMMENT;
        }
        if (tokenType.equals(TokenType.BAD_CHARACTER)) {
            return BAD_CHARACTER;
        }
        return EMPTY;
    }

}