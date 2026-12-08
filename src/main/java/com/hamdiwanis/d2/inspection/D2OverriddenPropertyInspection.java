package com.hamdiwanis.d2.inspection;

import com.hamdiwanis.d2.psi.D2Block;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2File;
import com.hamdiwanis.d2.psi.D2KeyPath;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.intellij.codeInspection.LocalInspectionTool;
import com.intellij.codeInspection.ProblemsHolder;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementVisitor;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

/**
 * A property set twice in the same map, e.g. two {@code shape:} lines. D2 keeps the last one,
 * so the earlier assignment does nothing.
 */
public final class D2OverriddenPropertyInspection extends LocalInspectionTool {

    @Override
    public @NotNull PsiElementVisitor buildVisitor(@NotNull ProblemsHolder holder, boolean isOnTheFly) {
        return new PsiElementVisitor() {
            @Override
            public void visitElement(@NotNull PsiElement element) {
                if (element instanceof D2Block || element instanceof D2File) {
                    check(element, holder);
                }
            }
        };
    }

    private static void check(PsiElement map, ProblemsHolder holder) {
        Map<String, D2Declaration> lastSeen = new HashMap<>();
        for (D2Declaration declaration : PsiTreeUtil.getChildrenOfTypeAsList(map, D2Declaration.class)) {
            D2KeyPath path = declaration.getKeyPath();
            // Only plain "key: value" assignments of properties; shapes are meant to be mentioned many times.
            if (path == null || declaration.getValue() == null || declaration.getBlock() != null
                    || D2PsiUtil.keywordSegment(declaration) == null || D2UnknownValueInspection.isFilter(declaration)) {
                continue;
            }
            String key = path.getText().replaceAll("\\s+", "").toLowerCase();
            D2Declaration earlier = lastSeen.put(key, declaration);
            if (earlier != null && earlier.getKeyPath() != null) {
                String name = earlier.getKeyPath().getText().replaceAll("\\s+", "");
                holder.registerProblem(earlier.getKeyPath(),
                        "'" + name + "' is set again below, so this value is ignored",
                        new D2Fixes.RemoveDeclaration("Remove this assignment"));
            }
        }
    }
}
