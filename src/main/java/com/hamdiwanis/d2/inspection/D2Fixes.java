package com.hamdiwanis.d2.inspection;

import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2ElementFactory;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.intellij.codeInspection.LocalQuickFix;
import com.intellij.codeInspection.ProblemDescriptor;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.util.text.EditDistance;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/** Quick fixes shared by the D2 inspections. */
final class D2Fixes {

    private D2Fixes() {
    }

    /** The allowed values closest to what was typed, best first; at most {@code limit}. */
    static List<String> closest(String typed, Collection<String> allowed, int limit) {
        String lower = typed.toLowerCase();
        int tolerance = Math.max(2, lower.length() / 2);
        record Scored(String value, int distance) {
        }
        List<Scored> scored = new ArrayList<>();
        for (String candidate : allowed) {
            int distance = candidate.startsWith(lower) && !lower.isEmpty() ? 0
                    : EditDistance.optimalAlignment(lower, candidate, false);
            if (distance <= tolerance) {
                scored.add(new Scored(candidate, distance));
            }
        }
        scored.sort(Comparator.comparingInt(Scored::distance));
        return scored.stream().map(Scored::value).distinct().limit(limit).toList();
    }

    /** Replaces the value token the problem is reported on with {@code text} (written exactly as given). */
    static final class ReplaceValue implements LocalQuickFix {
        private final String text;
        private final String name;

        ReplaceValue(String text, String name) {
            this.text = text;
            this.name = name;
        }

        @Override
        public @NotNull String getName() {
            return name;
        }

        @Override
        public @NotNull String getFamilyName() {
            return "Change value";
        }

        @Override
        public void applyFix(@NotNull Project project, @NotNull ProblemDescriptor descriptor) {
            PsiElement token = descriptor.getPsiElement();
            if (token != null && token.isValid()) {
                token.replace(D2ElementFactory.createValueToken(project, text));
            }
        }
    }

    /** Renames the key the problem is reported on. */
    static final class RenameKey implements LocalQuickFix {
        private final String newName;

        RenameKey(String newName) {
            this.newName = newName;
        }

        @Override
        public @NotNull String getName() {
            return "Replace with '" + newName + "'";
        }

        @Override
        public @NotNull String getFamilyName() {
            return "Replace deprecated name";
        }

        @Override
        public void applyFix(@NotNull Project project, @NotNull ProblemDescriptor descriptor) {
            if (descriptor.getPsiElement() instanceof D2KeySegment segment && segment.isValid()) {
                segment.setName(newName);
            }
        }
    }

    /** Deletes the declaration that contains the reported element. */
    static final class RemoveDeclaration implements LocalQuickFix {
        private final String name;

        RemoveDeclaration(String name) {
            this.name = name;
        }

        @Override
        public @NotNull String getName() {
            return name;
        }

        @Override
        public @NotNull String getFamilyName() {
            return "Remove declaration";
        }

        @Override
        public void applyFix(@NotNull Project project, @NotNull ProblemDescriptor descriptor) {
            D2Declaration declaration = PsiTreeUtil.getParentOfType(descriptor.getPsiElement(), D2Declaration.class, false);
            if (declaration == null || !declaration.isValid()) {
                return;
            }
            // When the declaration has its lines to itself, take the whole lines so no blank line is left behind.
            Document document = declaration.getContainingFile().getViewProvider().getDocument();
            TextRange range = declaration.getTextRange();
            if (document != null) {
                int lineStart = document.getLineStartOffset(document.getLineNumber(range.getStartOffset()));
                int lineEnd = document.getLineEndOffset(document.getLineNumber(range.getEndOffset()));
                CharSequence text = document.getCharsSequence();
                if (text.subSequence(lineStart, range.getStartOffset()).toString().isBlank()
                        && text.subSequence(range.getEndOffset(), lineEnd).toString().isBlank()) {
                    document.deleteString(lineStart, Math.min(lineEnd + 1, document.getTextLength()));
                    return;
                }
            }
            declaration.delete();
        }
    }
}
