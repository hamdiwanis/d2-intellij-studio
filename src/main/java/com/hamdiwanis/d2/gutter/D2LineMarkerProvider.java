package com.hamdiwanis.d2.gutter;

import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.hamdiwanis.d2.psi.D2Value;
import com.intellij.codeInsight.daemon.LineMarkerInfo;
import com.intellij.codeInsight.daemon.LineMarkerProvider;
import com.intellij.openapi.editor.markup.GutterIconRenderer;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.Icon;

/**
 * Gutter icons: an outline of the shape type beside {@code shape: cylinder}, and the picture itself beside
 * {@code icon: https://...} once it has been fetched.
 */
public final class D2LineMarkerProvider implements LineMarkerProvider {

    @Override
    public @Nullable LineMarkerInfo<?> getLineMarkerInfo(@NotNull PsiElement element) {
        // Markers belong on leaves: the first token of the value.
        if (element.getFirstChild() != null || !(element.getParent() instanceof D2Value value) || value.getFirstChild() != element
                || !(value.getParent() instanceof D2Declaration declaration) || declaration.getValue() != value) {
            return null;
        }
        if (value.getArray() != null || value.getImportExpr() != null || value.getBlockString() != null
                || value.getSubstitution() != null) {
            return null;
        }
        String key = D2PsiUtil.lastKey(declaration);
        String text = D2PsiUtil.unquote(value.getText()).trim();
        if (key == null || text.isEmpty() || D2PsiUtil.isInside(declaration, "vars")) {
            return null;
        }
        Icon icon;
        String tooltip;
        if (key.equals("shape") && !text.contains("${")) {
            icon = D2ShapeIcon.of(text);
            tooltip = "Shape: " + text;
        } else if (key.equals("icon") && D2IconCache.isLoadable(text)) {
            PsiFile file = element.getContainingFile();
            icon = D2IconCache.get(text, element.getProject(), file == null ? null : file.getOriginalFile().getVirtualFile());
            tooltip = "Icon: " + text;
        } else {
            return null;
        }
        if (icon == null) {
            return null;
        }
        return new LineMarkerInfo<>(element, element.getTextRange(), icon, e -> tooltip, null,
                GutterIconRenderer.Alignment.LEFT, () -> tooltip);
    }
}
