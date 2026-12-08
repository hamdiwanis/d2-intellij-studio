package com.hamdiwanis.d2.editing;

import com.hamdiwanis.d2.psi.D2Types;
import com.intellij.codeInsight.editorActions.SimpleTokenSetQuoteHandler;

public final class D2QuoteHandler extends SimpleTokenSetQuoteHandler {

    public D2QuoteHandler() {
        super(D2Types.STRING, D2Types.SINGLE_STRING);
    }
}
