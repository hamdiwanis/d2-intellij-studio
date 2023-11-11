package com.hamdiwanis.d2;

import com.intellij.lexer.FlexAdapter;

public class D2LexerAdapter extends FlexAdapter {

    public D2LexerAdapter() {
        super(new _D2Lexer(null));
    }

}