package com.hamdiwanis.d2.reference;

import com.hamdiwanis.d2.lexer.D2LexerAdapter;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2Resolve;
import com.hamdiwanis.d2.psi.D2TokenSets;
import com.hamdiwanis.d2.psi.D2Types;
import com.intellij.lang.cacheBuilder.DefaultWordsScanner;
import com.intellij.lang.cacheBuilder.WordsScanner;
import com.intellij.lang.findUsages.FindUsagesProvider;
import com.intellij.psi.PsiElement;
import com.intellij.psi.tree.TokenSet;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class D2FindUsagesProvider implements FindUsagesProvider {

    @Override
    public @Nullable WordsScanner getWordsScanner() {
        return new DefaultWordsScanner(new D2LexerAdapter(),
                TokenSet.create(D2Types.KEY),
                D2TokenSets.COMMENTS,
                TokenSet.create(D2Types.STRING, D2Types.SINGLE_STRING, D2Types.BLOCK_STRING, D2Types.UNQUOTED_VALUE));
    }

    @Override
    public boolean canFindUsagesFor(@NotNull PsiElement element) {
        return element instanceof D2KeySegment;
    }

    @Override
    public @Nullable String getHelpId(@NotNull PsiElement element) {
        return null;
    }

    @Override
    public @NotNull String getType(@NotNull PsiElement element) {
        if (!(element instanceof D2KeySegment segment)) {
            return "";
        }
        D2Resolve.Target target = D2Resolve.target(segment);
        return target == null ? "key" : target.kind().label();
    }

    @Override
    public @NotNull String getDescriptiveName(@NotNull PsiElement element) {
        return element instanceof D2KeySegment segment ? String.valueOf(segment.getName()) : "";
    }

    @Override
    public @NotNull String getNodeText(@NotNull PsiElement element, boolean useFullName) {
        return getDescriptiveName(element);
    }
}
