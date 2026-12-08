package com.hamdiwanis.d2.reference;

import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiReferenceBase;
import com.intellij.util.IncorrectOperationException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Points a key at the first key in the file that names the same shape. */
public final class D2KeyReference extends PsiReferenceBase<D2KeySegment> {

    public D2KeyReference(@NotNull D2KeySegment element) {
        super(element, rangeOf(element));
    }

    private static TextRange rangeOf(D2KeySegment element) {
        int length = element.getTextLength();
        String text = element.getText();
        if (D2PsiUtil.isQuoted(element) && length >= 2 && text.charAt(length - 1) == text.charAt(0)) {
            return new TextRange(1, length - 1);
        }
        return new TextRange(0, length);
    }

    @Override
    public @Nullable PsiElement resolve() {
        D2KeySegment declaration = D2PsiUtil.findDeclaration(getElement());
        return declaration == getElement() ? null : declaration;
    }

    @Override
    public PsiElement handleElementRename(@NotNull String newElementName) throws IncorrectOperationException {
        return getElement().setName(newElementName);
    }
}
