package com.hamdiwanis.d2;

import com.intellij.openapi.util.TextRange;
import com.intellij.patterns.PlatformPatterns;
import com.intellij.psi.*;
import com.intellij.util.ProcessingContext;
import org.jetbrains.annotations.NotNull;

import static com.hamdiwanis.d2.D2Annotator.D2_PREFIX_STR;
import static com.hamdiwanis.d2.D2Annotator.D2_SEPARATOR_STR;

final class D2ReferenceContributor extends PsiReferenceContributor {

    @Override
    public void registerReferenceProviders(@NotNull PsiReferenceRegistrar registrar) {
        registrar.registerReferenceProvider(PlatformPatterns.psiElement(PsiLiteralExpression.class),
                new PsiReferenceProvider() {
                    @Override
                    public PsiReference @NotNull [] getReferencesByElement(@NotNull PsiElement element,
                                                                           @NotNull ProcessingContext context) {
                        PsiLiteralExpression literalExpression = (PsiLiteralExpression) element;
                        String value = literalExpression.getValue() instanceof String ?
                                (String) literalExpression.getValue() : null;
                        if ((value != null && value.startsWith(D2_PREFIX_STR + D2_SEPARATOR_STR))) {
                            TextRange property = new TextRange(D2_PREFIX_STR.length() + D2_SEPARATOR_STR.length() + 1,
                                    value.length() + 1);
                            return new PsiReference[]{new D2Reference(element, property)};
                        }
                        return PsiReference.EMPTY_ARRAY;
                    }
                });
    }

}