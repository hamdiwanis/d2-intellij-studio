package com.hamdiwanis.d2.inspection;

import com.hamdiwanis.d2.psi.D2Types;
import com.intellij.codeInspection.LocalInspectionTool;
import com.intellij.codeInspection.LocalQuickFix;
import com.intellij.codeInspection.ProblemDescriptor;
import com.intellij.codeInspection.ProblemsHolder;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiComment;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementVisitor;
import com.intellij.psi.PsiWhiteSpace;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * {@code fill: #ff0000} looks like a colour but D2 reads everything from the {@code #} as a comment,
 * so the key ends up with no value. The colour has to be quoted.
 */
public final class D2UnquotedColorInspection extends LocalInspectionTool {

    private static final Pattern HEX = Pattern.compile("^#(?:[0-9a-fA-F]{8}|[0-9a-fA-F]{6}|[0-9a-fA-F]{3})(?![0-9a-zA-Z])");

    @Override
    public @NotNull PsiElementVisitor buildVisitor(@NotNull ProblemsHolder holder, boolean isOnTheFly) {
        return new PsiElementVisitor() {
            @Override
            public void visitComment(@NotNull PsiComment comment) {
                Matcher matcher = HEX.matcher(comment.getText());
                if (!matcher.find() || !followsColonOnSameLine(comment)) {
                    return;
                }
                String hex = matcher.group();
                holder.registerProblem(comment, new TextRange(0, hex.length()),
                        "'" + hex + "' is read as a comment, so the key has no value. Quote it to use it as a colour",
                        new QuoteColor(hex));
            }
        };
    }

    private static boolean followsColonOnSameLine(PsiComment comment) {
        PsiElement previous = PsiTreeUtil.prevLeaf(comment);
        while (previous instanceof PsiWhiteSpace) {
            if (previous.getText().contains("\n")) {
                return false;
            }
            previous = PsiTreeUtil.prevLeaf(previous);
        }
        return previous != null && previous.getNode().getElementType() == D2Types.COLON;
    }

    private static final class QuoteColor implements LocalQuickFix {
        private final String hex;

        QuoteColor(String hex) {
            this.hex = hex;
        }

        @Override
        public @NotNull String getName() {
            return "Wrap in quotes: \"" + hex + "\"";
        }

        @Override
        public @NotNull String getFamilyName() {
            return "Quote colour";
        }

        @Override
        public void applyFix(@NotNull Project project, @NotNull ProblemDescriptor descriptor) {
            PsiElement comment = descriptor.getPsiElement();
            if (comment == null || !comment.isValid() || !comment.getText().startsWith(hex)) {
                return;
            }
            Document document = comment.getContainingFile().getViewProvider().getDocument();
            if (document == null) {
                return;
            }
            int start = comment.getTextRange().getStartOffset();
            document.replaceString(start, start + hex.length(), '"' + hex + '"');
        }
    }
}
