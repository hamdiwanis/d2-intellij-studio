package com.hamdiwanis.d2.psi.impl;

import com.hamdiwanis.d2.D2Language;
import com.hamdiwanis.d2.injection.D2BlockText;
import com.hamdiwanis.d2.psi.D2Value;
import com.hamdiwanis.d2.reference.D2ValueReferences;
import com.intellij.extapi.psi.ASTWrapperPsiElement;
import com.intellij.lang.ASTNode;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.LiteralTextEscaper;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiFileFactory;
import com.intellij.psi.PsiLanguageInjectionHost;
import com.intellij.psi.PsiReference;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;

/**
 * A value or a {@code ...${spread}}: may name classes, variables, boards and shapes. A value that is a block
 * string ({@code |md ... |}) also hosts the language its tag names.
 */
public abstract class D2ReferenceHostMixin extends ASTWrapperPsiElement implements PsiLanguageInjectionHost {

    protected D2ReferenceHostMixin(@NotNull ASTNode node) {
        super(node);
    }

    @Override
    public PsiReference @NotNull [] getReferences() {
        return D2ValueReferences.of(this);
    }

    @Override
    public PsiReference getReference() {
        PsiReference[] references = getReferences();
        return references.length == 0 ? null : references[0];
    }

    @Override
    public boolean isValidHost() {
        return D2BlockText.parse(getText()) != null;
    }

    @Override
    public PsiLanguageInjectionHost updateText(@NotNull String text) {
        PsiFile file = PsiFileFactory.getInstance(getProject()).createFileFromText("block.d2", D2Language.INSTANCE, "x: " + text);
        D2Value value = PsiTreeUtil.findChildOfType(file, D2Value.class);
        return value == null ? this : (PsiLanguageInjectionHost) replace(value);
    }

    @Override
    public @NotNull LiteralTextEscaper<? extends PsiLanguageInjectionHost> createLiteralTextEscaper() {
        // Block strings have no escapes: what is written is what the other language gets.
        return new LiteralTextEscaper<>(this) {
            @Override
            public boolean decode(@NotNull TextRange rangeInsideHost, @NotNull StringBuilder outChars) {
                outChars.append(rangeInsideHost.substring(myHost.getText()));
                return true;
            }

            @Override
            public int getOffsetInHost(int offsetInDecoded, @NotNull TextRange rangeInsideHost) {
                int offset = rangeInsideHost.getStartOffset() + offsetInDecoded;
                return offset > rangeInsideHost.getEndOffset() ? -1 : offset;
            }

            @Override
            public boolean isOneLine() {
                return false;
            }
        };
    }
}
