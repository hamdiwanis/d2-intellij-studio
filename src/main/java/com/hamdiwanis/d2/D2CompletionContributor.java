package com.hamdiwanis.d2;

import com.intellij.codeInsight.completion.*;
import com.intellij.codeInsight.lookup.LookupElementBuilder;
import com.intellij.patterns.PlatformPatterns;
import com.intellij.util.ProcessingContext;
import com.hamdiwanis.d2.psi.D2Types;
import org.jetbrains.annotations.NotNull;

final class D2CompletionContributor extends CompletionContributor {

    D2CompletionContributor() {
        extend(CompletionType.BASIC, PlatformPatterns.psiElement(D2Types.VALUE),
                new CompletionProvider<>() {
                    public void addCompletions(@NotNull CompletionParameters parameters,
                                               @NotNull ProcessingContext context,
                                               @NotNull CompletionResultSet resultSet) {
                        resultSet.addElement(LookupElementBuilder.create("Hello"));
                    }
                }
        );
    }

}