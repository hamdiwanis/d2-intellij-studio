package com.hamdiwanis.d2;


import com.intellij.lang.Language;

public class D2Language extends Language {

    public static final D2Language INSTANCE = new D2Language();

    private D2Language() {
        super("D2");
    }
}
