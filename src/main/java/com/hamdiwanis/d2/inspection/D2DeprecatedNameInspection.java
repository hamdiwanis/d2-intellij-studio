package com.hamdiwanis.d2.inspection;

import com.hamdiwanis.d2.D2Keywords;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2KeyPath;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.hamdiwanis.d2.psi.D2Value;
import com.intellij.codeInspection.LocalInspectionTool;
import com.intellij.codeInspection.ProblemHighlightType;
import com.intellij.codeInspection.ProblemsHolder;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementVisitor;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** Names D2 0.8 deprecates in favour of dashed ones: {@code sql_table}, {@code primary_key}, {@code theme-id}, ... */
public final class D2DeprecatedNameInspection extends LocalInspectionTool {

    @Override
    public @NotNull PsiElementVisitor buildVisitor(@NotNull ProblemsHolder holder, boolean isOnTheFly) {
        return new PsiElementVisitor() {
            @Override
            public void visitElement(@NotNull PsiElement element) {
                if (element instanceof D2Declaration declaration) {
                    checkKey(declaration, holder);
                    checkValue(declaration, holder);
                }
            }
        };
    }

    private static void checkKey(D2Declaration declaration, ProblemsHolder holder) {
        D2KeyPath path = declaration.getKeyPath();
        if (path == null || path.getKeySegmentList().isEmpty()) {
            return;
        }
        List<D2KeySegment> segments = path.getKeySegmentList();
        D2KeySegment last = segments.get(segments.size() - 1);
        String replacement = D2PsiUtil.isQuoted(last) ? null : D2Keywords.DEPRECATED_CONFIG_KEYS.get(D2PsiUtil.name(last));
        if (replacement != null && "d2-config".equals(D2PsiUtil.ownerKey(last))) {
            holder.registerProblem(last, "'" + D2PsiUtil.name(last) + "' is deprecated since D2 0.8, use '" + replacement + "'",
                    ProblemHighlightType.LIKE_DEPRECATED, new D2Fixes.RenameKey(replacement));
        }
    }

    private static void checkValue(D2Declaration declaration, ProblemsHolder holder) {
        D2Value value = declaration.getValue();
        String key = D2PsiUtil.lastKey(declaration);
        if (value == null || key == null || !(key.equals("shape") || key.equals("constraint"))) {
            return;
        }
        List<D2Value> items = value.getArray() == null ? List.of(value)
                : PsiTreeUtil.getChildrenOfTypeAsList(value.getArray(), D2Value.class);
        for (D2Value item : items) {
            PsiElement token = D2UnknownValueInspection.plainToken(item);
            String text = token == null ? "" : D2PsiUtil.unquote(token.getText()).trim();
            String replacement = D2Keywords.DEPRECATED_VALUES.get(text.toLowerCase());
            boolean applies = replacement != null && (key.equals("shape") == text.equalsIgnoreCase("sql_table"));
            if (applies) {
                holder.registerProblem(token, "'" + text + "' is deprecated since D2 0.8, use '" + replacement + "'",
                        ProblemHighlightType.LIKE_DEPRECATED,
                        new D2Fixes.ReplaceValue(replacement, "Replace with '" + replacement + "'"));
            }
        }
    }
}
