package com.hamdiwanis.d2.intention;

import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.hamdiwanis.d2.psi.D2Resolve;
import com.hamdiwanis.d2.psi.D2Value;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** {@code fill: "#f00"} becomes {@code fill: ${fill}}, with {@code fill: "#f00"} added to the file's {@code vars}. */
public final class D2ExtractVariableIntention extends D2Intention {

    public D2ExtractVariableIntention() {
        super("Extract value to a variable");
    }

    /** The one-line value at the caret, when it can be replaced with a substitution. */
    private static @Nullable D2Value value(PsiElement element) {
        D2Value value = PsiTreeUtil.getParentOfType(element, D2Value.class, false);
        if (value == null || !(value.getParent() instanceof D2Declaration declaration) || declaration.getKeyPath() == null
                || isFilter(declaration)) {
            return null;
        }
        if (value.getArray() != null || value.getImportExpr() != null || value.getBlockString() != null
                || value.getSubstitution() != null) {
            return null;
        }
        String text = value.getText();
        if (text.contains("${") || text.contains("\n") || D2PsiUtil.isInside(value, "vars")) {
            return null;
        }
        return value;
    }

    @Override
    @Nullable String name(@NotNull PsiElement element, @NotNull Editor editor) {
        return value(element) != null ? getFamilyName() : null;
    }

    @Override
    void run(@NotNull Project project, @NotNull Editor editor, @NotNull PsiElement element) {
        D2Value value = value(element);
        if (value == null) {
            return;
        }
        PsiFile file = value.getContainingFile();
        Document document = editor.getDocument();
        String key = D2PsiUtil.lastKey((D2Declaration) value.getParent());
        String name = D2Edit.uniqueName(key == null ? "value" : key, D2Resolve.index(file).varNames(value, List.of()));
        TextRange range = value.getTextRange();
        D2Edit.apply(project, document, List.of(
                D2Edit.addToSection(file, document, "vars", name + ": " + value.getText()),
                new D2Edit.Change(range.getStartOffset(), range.getEndOffset(), "${" + name + "}")));
    }
}
