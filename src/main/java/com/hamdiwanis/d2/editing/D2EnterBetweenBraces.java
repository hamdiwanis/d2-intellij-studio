package com.hamdiwanis.d2.editing;

import com.intellij.codeInsight.editorActions.enter.EnterBetweenBracesDelegate;

/** Enter between {@code [} and {@code ]} opens the list the same way it opens a {@code { }} map. */
public final class D2EnterBetweenBraces extends EnterBetweenBracesDelegate {

    @Override
    protected boolean isBracePair(char lBrace, char rBrace) {
        return super.isBracePair(lBrace, rBrace) || (lBrace == '[' && rBrace == ']');
    }
}
