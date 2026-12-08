package com.hamdiwanis.d2.inspection;

import com.hamdiwanis.d2.D2Keywords;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2Imports;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.hamdiwanis.d2.psi.D2Resolve;
import com.hamdiwanis.d2.psi.D2Types;
import com.hamdiwanis.d2.psi.D2Value;
import com.intellij.codeInspection.LocalInspectionTool;
import com.intellij.codeInspection.LocalQuickFix;
import com.intellij.codeInspection.ProblemsHolder;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementVisitor;
import com.intellij.psi.PsiFile;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * A value that is not one of the fixed set its key accepts: shape names, directions, fill patterns,
 * text transforms, true/false flags, and classes that are not defined.
 */
public final class D2UnknownValueInspection extends LocalInspectionTool {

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
        if (value == null || D2PsiUtil.keywordSegment(declaration) == null || isFilter(declaration)) {
            return;
        }
        String key = D2PsiUtil.lastKey(declaration);
        if (key == null) {
            return;
        }
        if (key.equals("class")) {
            checkClasses(declaration, value, holder);
            return;
        }
        boolean flag = D2Keywords.isBooleanKey(key);
        if (!flag && !D2Keywords.STRICT_KEYS.contains(key)) {
            return;
        }
        PsiElement token = plainToken(value);
        if (token == null) {
            return;
        }
        List<String> allowed = D2Keywords.valuesFor(key, D2PsiUtil.parentKey(declaration));
        String text = D2PsiUtil.unquote(token.getText()).trim();
        if (text.isEmpty() || allowed.contains(text.toLowerCase())) {
            return;
        }
        String message = flag
                ? "'" + key + "' takes true or false"
                : "Unknown " + label(key, allowed) + " '" + text + "'";
        holder.registerProblem(token, message, changeTo(D2Fixes.closest(text, allowed, 3)));
    }

    private static void checkClasses(D2Declaration declaration, D2Value value, ProblemsHolder holder) {
        // Imported classes are known. A file that is itself imported may use its importer's classes,
        // and a missing import hides whatever it would have defined.
        PsiFile file = declaration.getContainingFile();
        if (!D2Imports.importers(file).isEmpty() || D2Imports.hasUnresolvedImports(file)) {
            return;
        }
        Set<String> defined = D2Resolve.index(declaration.getContainingFile()).classNames();
        List<D2Value> items = value.getArray() == null ? List.of(value)
                : PsiTreeUtil.getChildrenOfTypeAsList(value.getArray(), D2Value.class);
        for (D2Value item : items) {
            PsiElement token = plainToken(item);
            if (token == null) {
                continue;
            }
            String name = D2PsiUtil.unquote(token.getText()).trim();
            if (!name.isEmpty() && !defined.contains(name)) {
                holder.registerProblem(token, "Class '" + name + "' is not defined in 'classes'",
                        changeTo(D2Fixes.closest(name, defined, 3)));
            }
        }
    }

    /** {@code &shape: person} is a filter that matches shapes, not an assignment. */
    static boolean isFilter(D2Declaration declaration) {
        PsiElement first = declaration.getFirstChild();
        IElementType type = first == null ? null : first.getNode().getElementType();
        return type == D2Types.AMP || type == D2Types.NOT_AMP;
    }

    /** The single token of a simple value; null for arrays, imports, block strings, substitutions and null. */
    static PsiElement plainToken(D2Value value) {
        PsiElement token = value.getFirstChild();
        if (token == null || token != value.getLastChild()) {
            return null;
        }
        IElementType type = token.getNode().getElementType();
        boolean simple = type == D2Types.UNQUOTED_VALUE || type == D2Types.STRING || type == D2Types.SINGLE_STRING
                || type == D2Types.NUMBER || type == D2Types.TRUE || type == D2Types.FALSE;
        return simple && !token.getText().contains("${") ? token : null;
    }

    private static String label(String key, List<String> allowed) {
        if (key.equals("shape")) {
            return allowed == D2Keywords.ARROWHEADS ? "arrowhead shape" : "shape";
        }
        return key.replace('-', ' ');
    }

    private static LocalQuickFix[] changeTo(List<String> suggestions) {
        List<LocalQuickFix> fixes = new ArrayList<>();
        for (String suggestion : suggestions) {
            fixes.add(new D2Fixes.ReplaceValue(suggestion, "Change to '" + suggestion + "'"));
        }
        return fixes.toArray(LocalQuickFix.EMPTY_ARRAY);
    }
}
