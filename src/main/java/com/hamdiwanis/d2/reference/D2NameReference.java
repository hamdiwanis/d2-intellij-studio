package com.hamdiwanis.d2.reference;

import com.hamdiwanis.d2.psi.D2ElementFactory;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2Resolve;
import com.hamdiwanis.d2.psi.D2Types;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiReferenceBase;
import com.intellij.psi.impl.source.tree.LeafPsiElement;
import com.intellij.util.IncorrectOperationException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/** A name written inside a value ({@code class: x}, {@code ${x.y}}, {@code link: layers.x}, {@code near: a.b}). */
public final class D2NameReference extends PsiReferenceBase<PsiElement> {

    private final Function<D2Resolve.Index, D2KeySegment> resolver;

    public D2NameReference(@NotNull PsiElement host, @NotNull TextRange rangeInHost,
                           @NotNull Function<D2Resolve.Index, D2KeySegment> resolver) {
        super(host, rangeInHost, true);
        this.resolver = resolver;
    }

    @Override
    public @Nullable PsiElement resolve() {
        return resolver.apply(D2Resolve.index(getElement().getContainingFile()));
    }

    @Override
    public PsiElement handleElementRename(@NotNull String newElementName) throws IncorrectOperationException {
        PsiElement host = getElement();
        TextRange range = getRangeInElement();
        if (!(host.findElementAt(range.getStartOffset()) instanceof LeafPsiElement token)) {
            return host;
        }
        int offset = token.getTextRange().getStartOffset() - host.getTextRange().getStartOffset();
        String text = token.getText();
        int start = range.getStartOffset() - offset;
        int end = Math.min(text.length(), range.getEndOffset() - offset);
        boolean whole = start == 0 && end == text.length();
        String quoted = D2ElementFactory.quoteKeyIfNeeded(newElementName);
        if (whole && token.getElementType() == D2Types.UNQUOTED_VALUE && !quoted.equals(newElementName)) {
            // A name that cannot be written bare, e.g. one with a ';' in it.
            token.replace(D2ElementFactory.createValueToken(host.getProject(), quoted));
        } else {
            token.replaceWithText(text.substring(0, start) + newElementName + text.substring(end));
        }
        return host;
    }
}
