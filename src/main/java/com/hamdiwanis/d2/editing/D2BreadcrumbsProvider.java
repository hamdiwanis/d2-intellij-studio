package com.hamdiwanis.d2.editing;

import com.hamdiwanis.d2.D2Language;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.intellij.icons.AllIcons;
import com.intellij.lang.Language;
import com.intellij.psi.PsiElement;
import com.intellij.ui.breadcrumbs.BreadcrumbsProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.Icon;

/** Breadcrumbs: the containers around the caret, e.g. {@code cloud > vpc > api -> db}. */
public final class D2BreadcrumbsProvider implements BreadcrumbsProvider {

    private static final Language[] LANGUAGES = {D2Language.INSTANCE};
    private static final int MAX = 32;

    @Override
    public Language[] getLanguages() {
        return LANGUAGES;
    }

    private static @Nullable PsiElement subject(PsiElement element) {
        if (!(element instanceof D2Declaration declaration)) {
            return null;
        }
        if (declaration.getConnection() != null) {
            return declaration.getConnection();
        }
        return declaration.getEdgeRef() != null ? declaration.getEdgeRef() : declaration.getKeyPath();
    }

    @Override
    public boolean acceptElement(@NotNull PsiElement element) {
        return subject(element) != null;
    }

    @Override
    public @NotNull String getElementInfo(@NotNull PsiElement element) {
        PsiElement subject = subject(element);
        String text = subject == null ? "" : subject.getText().replaceAll("\\s+", " ");
        return text.length() > MAX ? text.substring(0, MAX - 1) + "…" : text;
    }

    @Override
    public @Nullable Icon getElementIcon(@NotNull PsiElement element) {
        if (!(element instanceof D2Declaration declaration)) {
            return null;
        }
        if (declaration.getConnection() != null || declaration.getEdgeRef() != null) {
            return AllIcons.General.ArrowRight;
        }
        return declaration.getBlock() != null ? AllIcons.Nodes.Package : null;
    }
}
