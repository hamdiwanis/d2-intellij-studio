package com.hamdiwanis.d2.intention;

import com.hamdiwanis.d2.editing.D2Statements;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** {@code a.b.c: x} becomes {@code a: { b.c: x }}: the first key gets a map of its own. */
public final class D2NestKeyIntention extends D2Intention {

    public D2NestKeyIntention() {
        super("Convert to nested map");
    }

    @Override
    @Nullable String name(@NotNull PsiElement element, @NotNull Editor editor) {
        D2Declaration declaration = declarationByKey(element);
        if (declaration == null || isFilter(declaration)) {
            return null;
        }
        List<D2KeySegment> segments = segments(declaration);
        return segments.size() >= 2 && !isUnderscore(segments.get(0)) && !isUnderscore(segments.get(1)) ? getFamilyName() : null;
    }

    @Override
    void run(@NotNull Project project, @NotNull Editor editor, @NotNull PsiElement element) {
        D2Declaration declaration = declarationByKey(element);
        if (declaration == null) {
            return;
        }
        Document document = editor.getDocument();
        List<D2KeySegment> segments = segments(declaration);
        TextRange range = declaration.getTextRange();
        String indent = D2Statements.lineIndent(document, range.getStartOffset());
        String unit = D2Statements.indentUnit(declaration.getContainingFile());
        String rest = document.getText(new TextRange(segments.get(1).getTextRange().getStartOffset(), range.getEndOffset()));
        String text = segments.get(0).getText() + ": {\n" + indent + unit + rest.replace("\n", "\n" + unit) + "\n" + indent + "}";
        D2Edit.apply(project, document, List.of(new D2Edit.Change(range.getStartOffset(), range.getEndOffset(), text)));
    }
}
