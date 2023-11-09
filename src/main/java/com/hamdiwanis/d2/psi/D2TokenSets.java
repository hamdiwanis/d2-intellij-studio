package com.hamdiwanis.d2.psi;


import com.intellij.psi.tree.TokenSet;

public interface D2TokenSets {

    TokenSet IDENTIFIERS = TokenSet.create(D2Types.KEY);

    TokenSet COMMENTS = TokenSet.create(D2Types.COMMENT);

}