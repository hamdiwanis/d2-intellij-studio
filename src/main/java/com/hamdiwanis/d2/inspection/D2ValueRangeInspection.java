package com.hamdiwanis.d2.inspection;

import com.hamdiwanis.d2.D2Keywords;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.hamdiwanis.d2.psi.D2Value;
import com.intellij.codeInspection.LocalInspectionTool;
import com.intellij.codeInspection.ProblemsHolder;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementVisitor;
import org.jetbrains.annotations.NotNull;

/** Style numbers outside the range D2 accepts, e.g. {@code opacity: 40} (0 to 1). */
public final class D2ValueRangeInspection extends LocalInspectionTool {

    @Override
    public @NotNull PsiElementVisitor buildVisitor(@NotNull ProblemsHolder holder, boolean isOnTheFly) {
        return new PsiElementVisitor() {
            @Override
            public void visitElement(@NotNull PsiElement element) {
                if (element instanceof D2Declaration declaration) {
                    check(declaration, holder);
                }
            }
        };
    }

    private static void check(D2Declaration declaration, ProblemsHolder holder) {
        D2Value value = declaration.getValue();
        if (value == null || D2PsiUtil.keywordSegment(declaration) == null || D2UnknownValueInspection.isFilter(declaration)) {
            return;
        }
        String key = D2PsiUtil.lastKey(declaration);
        double[] range = key == null ? null : D2Keywords.RANGES.get(key);
        PsiElement token = range == null ? null : D2UnknownValueInspection.plainToken(value);
        if (token == null) {
            return;
        }
        String text = D2PsiUtil.unquote(token.getText()).trim();
        double number;
        try {
            number = Double.parseDouble(text);
        } catch (NumberFormatException e) {
            holder.registerProblem(token, "'" + key + "' takes a number from " + format(range[0]) + " to " + format(range[1]));
            return;
        }
        if (number < range[0] || number > range[1]) {
            String bound = format(number < range[0] ? range[0] : range[1]);
            holder.registerProblem(token,
                    "'" + key + "' must be between " + format(range[0]) + " and " + format(range[1]),
                    new D2Fixes.ReplaceValue(bound, "Set to " + bound));
        }
    }

    private static String format(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }
}
