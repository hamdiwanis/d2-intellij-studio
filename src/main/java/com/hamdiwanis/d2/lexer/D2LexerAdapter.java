package com.hamdiwanis.d2.lexer;

import com.hamdiwanis.d2.psi.D2Types;
import com.intellij.lexer.FlexAdapter;
import com.intellij.lexer.MergingLexerAdapter;
import com.intellij.psi.tree.TokenSet;

/**
 * Block strings and block comments are lexed in chunks (one state per delimiter, see D2.flex);
 * merging the chunks gives the parser and the highlighter a single token for each.
 */
public final class D2LexerAdapter extends MergingLexerAdapter {

    private static final TokenSet MERGED = TokenSet.create(D2Types.BLOCK_STRING, D2Types.BLOCK_COMMENT);

    public D2LexerAdapter() {
        super(new FlexAdapter(new _D2Lexer(null)), MERGED);
    }
}
