package com.hamdiwanis.d2.editing;

import com.intellij.lang.surroundWith.SurroundDescriptor;
import com.intellij.lang.surroundWith.Surrounder;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Surround With: puts the selected statements into a new container, {@code container: { ... }}. */
public final class D2SurroundDescriptor implements SurroundDescriptor {

    private static final Surrounder[] SURROUNDERS = {new ContainerSurrounder()};

    @Override
    public PsiElement @NotNull [] getElementsToSurround(PsiFile file, int startOffset, int endOffset) {
        List<PsiElement> statements = D2Statements.between(file, startOffset, endOffset);
        return statements.toArray(PsiElement.EMPTY_ARRAY);
    }

    @Override
    public Surrounder @NotNull [] getSurrounders() {
        return SURROUNDERS;
    }

    @Override
    public boolean isExclusive() {
        return false;
    }

    private static final class ContainerSurrounder implements Surrounder {
        private static final String NAME = "container";

        @Override
        public String getTemplateDescription() {
            return "container: { }";
        }

        @Override
        public boolean isApplicable(PsiElement @NotNull [] elements) {
            return elements.length > 0;
        }

        @Override
        public @Nullable TextRange surroundElements(@NotNull Project project, @NotNull Editor editor, PsiElement @NotNull [] elements) {
            PsiFile file = elements[0].getContainingFile();
            Document document = editor.getDocument();
            int start = elements[0].getTextRange().getStartOffset();
            int end = elements[elements.length - 1].getTextRange().getEndOffset();
            String indent = D2Statements.lineIndent(document, start);
            String unit = D2Statements.indentUnit(file);
            // Every line moves one level in; the first one starts after the indent that is already there.
            String body = document.getText(new TextRange(start, end)).replace("\n", "\n" + unit);
            document.replaceString(start, end, NAME + ": {\n" + indent + unit + body + "\n" + indent + "}");
            PsiDocumentManager.getInstance(project).commitDocument(document);
            // Select the placeholder name so that typing replaces it.
            return TextRange.from(start, NAME.length());
        }
    }
}
