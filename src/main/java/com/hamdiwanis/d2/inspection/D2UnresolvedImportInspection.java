package com.hamdiwanis.d2.inspection;

import com.hamdiwanis.d2.psi.D2ImportPath;
import com.hamdiwanis.d2.psi.D2Imports;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.intellij.codeInsight.intention.preview.IntentionPreviewInfo;
import com.intellij.codeInspection.LocalInspectionTool;
import com.intellij.codeInspection.LocalQuickFix;
import com.intellij.codeInspection.ProblemDescriptor;
import com.intellij.codeInspection.ProblemHighlightType;
import com.intellij.codeInspection.ProblemsHolder;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VfsUtil;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementVisitor;
import com.intellij.util.IncorrectOperationException;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;

/** An {@code @import} of a file that does not exist. */
public final class D2UnresolvedImportInspection extends LocalInspectionTool {

    @Override
    public @NotNull PsiElementVisitor buildVisitor(@NotNull ProblemsHolder holder, boolean isOnTheFly) {
        return new PsiElementVisitor() {
            @Override
            public void visitElement(@NotNull PsiElement element) {
                if (!(element instanceof D2ImportPath path) || D2Imports.resolve(path) != null) {
                    return;
                }
                String written = D2PsiUtil.unquote(path.getText());
                if (written.isBlank() || written.contains("${")) {
                    return;
                }
                String file = written.endsWith(".d2") ? written : written + ".d2";
                // An absolute path is outside the project; offering to create it would be a surprise.
                LocalQuickFix[] fixes = written.startsWith("/") ? LocalQuickFix.EMPTY_ARRAY : new LocalQuickFix[]{new CreateFile(file)};
                holder.registerProblem(path, "Cannot find '" + file + "'", ProblemHighlightType.LIKE_UNKNOWN_SYMBOL, fixes);
            }
        };
    }

    private static final class CreateFile implements LocalQuickFix {
        private final String path;

        CreateFile(String path) {
            this.path = path;
        }

        @Override
        public @NotNull String getName() {
            return "Create file '" + path + "'";
        }

        @Override
        public @NotNull String getFamilyName() {
            return "Create imported file";
        }

        @Override
        public @NotNull IntentionPreviewInfo generatePreview(@NotNull Project project, @NotNull ProblemDescriptor previewDescriptor) {
            return IntentionPreviewInfo.EMPTY;
        }

        @Override
        public void applyFix(@NotNull Project project, @NotNull ProblemDescriptor descriptor) {
            VirtualFile source = descriptor.getPsiElement().getContainingFile().getVirtualFile();
            VirtualFile dir = source == null ? null : source.getParent();
            if (dir == null) {
                return;
            }
            try {
                int slash = path.lastIndexOf('/');
                VirtualFile parent = slash < 0 ? dir : VfsUtil.createDirectoryIfMissing(dir, path.substring(0, slash));
                if (parent != null && parent.findChild(path.substring(slash + 1)) == null) {
                    parent.createChildData(this, path.substring(slash + 1));
                }
            } catch (IOException e) {
                throw new IncorrectOperationException(e);
            }
        }
    }
}
