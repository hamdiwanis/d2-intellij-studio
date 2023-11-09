package com.hamdiwanis.d2.psi;

import com.hamdiwanis.d2.D2Language;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NonNls;
import org.jetbrains.annotations.NotNull;

public class D2TokenType extends IElementType {

    public D2TokenType(@NotNull @NonNls String debugName) {
        super(debugName, D2Language.INSTANCE);
    }

    @Override
    public String toString() {
        return "D2TokenType." + super.toString();
    }

}
