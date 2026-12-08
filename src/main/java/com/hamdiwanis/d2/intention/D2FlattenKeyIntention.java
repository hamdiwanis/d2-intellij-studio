package com.hamdiwanis.d2.intention;

import com.hamdiwanis.d2.editing.D2Statements;
import com.hamdiwanis.d2.psi.D2Block;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** {@code a: { b: x }} becomes {@code a.b: x}, when the map holds nothing else. */
public final class D2FlattenKeyIntention extends D2Intention {

    public D2FlattenKeyIntention() {
        super("Convert to dotted key");
    }

    /** The single statement of the declaration's map, when it is a plain key that can follow a dot. */
    private static @Nullable D2Declaration onlyChild(@Nullable D2Declaration declaration) {
        if (declaration == null || isFilter(declaration) || declaration.getValue() != null || declaration.getBlock() == null) {
            return null;
        }
        D2Block block = declaration.getBlock();
        PsiElement only = null;
        for (PsiElement child = block.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (D2Statements.isStatement(child)) {
                if (only != null) {
                    return null;
                }
                only = child;
            }
        }
        if (!(only instanceof D2Declaration child) || isFilter(child) || segments(child).isEmpty() || isUnderscore(segments(child).get(0))) {
            return null;
        }
        return child;
    }

    @Override
    @Nullable String name(@NotNull PsiElement element, @NotNull Editor editor) {
        return onlyChild(declarationByKey(element)) != null ? getFamilyName() : null;
    }

    @Override
    void run(@NotNull Project project, @NotNull Editor editor, @NotNull PsiElement element) {
        D2Declaration declaration = declarationByKey(element);
        D2Declaration child = onlyChild(declaration);
        if (declaration == null || child == null || declaration.getKeyPath() == null) {
            return;
        }
        Document document = editor.getDocument();
        TextRange range = declaration.getTextRange();
        // The child's later lines move out by as much as the child was indented below its parent.
        int shift = Math.max(0, D2Statements.lineIndent(document, child.getTextRange().getStartOffset()).length()
                - D2Statements.lineIndent(document, range.getStartOffset()).length());
        StringBuilder text = new StringBuilder(declaration.getKeyPath().getText()).append('.');
        String[] lines = child.getText().split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (i > 0) {
                text.append('\n');
                int blank = line.length() - line.stripLeading().length();
                line = line.substring(Math.min(shift, blank));
            }
            text.append(line);
        }
        D2Edit.apply(project, document, List.of(new D2Edit.Change(range.getStartOffset(), range.getEndOffset(), text.toString())));
    }
}
