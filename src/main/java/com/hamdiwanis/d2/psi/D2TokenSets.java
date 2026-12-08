package com.hamdiwanis.d2.psi;

import com.intellij.psi.tree.TokenSet;

public interface D2TokenSets {

    TokenSet COMMENTS = TokenSet.create(D2Types.COMMENT, D2Types.BLOCK_COMMENT);

    TokenSet STRINGS = TokenSet.create(D2Types.STRING, D2Types.SINGLE_STRING, D2Types.BLOCK_STRING);

    TokenSet QUOTED = TokenSet.create(D2Types.STRING, D2Types.SINGLE_STRING);

    TokenSet CONNECTORS = TokenSet.create(D2Types.ARROW, D2Types.BACK_ARROW, D2Types.DOUBLE_ARROW, D2Types.LINE);
}
