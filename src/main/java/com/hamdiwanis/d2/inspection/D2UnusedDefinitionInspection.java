package com.hamdiwanis.d2.inspection;

import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2File;
import com.hamdiwanis.d2.psi.D2Imports;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.hamdiwanis.d2.psi.D2Value;
import com.intellij.codeInspection.LocalInspectionTool;
import com.intellij.codeInspection.ProblemHighlightType;
import com.intellij.codeInspection.ProblemsHolder;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementVisitor;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Entries of {@code classes} and {@code vars} that nothing in the file, or in the files it imports, uses. */
public final class D2UnusedDefinitionInspection extends LocalInspectionTool {

    private static final Pattern SUBSTITUTION = Pattern.compile("\\$\\{\\s*([^}.\\s]+)");

    @Override
    public @NotNull PsiElementVisitor buildVisitor(@NotNull ProblemsHolder holder, boolean isOnTheFly) {
        return new PsiElementVisitor() {
            @Override
            public void visitFile(@NotNull PsiFile file) {
                // A file that others import defines names for them.
                if (file instanceof D2File && !isLibrary(file) && D2Imports.importers(file).isEmpty()) {
                    check(file, holder);
                }
            }
        };
    }

    /**
     * A file with definitions only (no shapes or connections of its own) is meant to be imported,
     * so its classes and vars are used elsewhere.
     */
    private static boolean isLibrary(PsiFile file) {
        for (D2Declaration declaration : PsiTreeUtil.getChildrenOfTypeAsList(file, D2Declaration.class)) {
            if (declaration.getConnection() != null || declaration.getEdgeRef() != null) {
                return false;
            }
            if (declaration.getKeyPath() != null && !declaration.getKeyPath().getKeySegmentList().isEmpty()) {
                D2KeySegment first = declaration.getKeyPath().getKeySegmentList().get(0);
                if (!D2PsiUtil.isKeyword(first)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void check(PsiFile file, ProblemsHolder holder) {
        // Imported files are part of the diagram and can use what this file defines.
        List<PsiFile> files = new ArrayList<>();
        files.add(file);
        files.addAll(D2Imports.imported(file));
        List<D2Declaration> classes = D2PsiUtil.sectionEntries(file, "classes");
        if (!classes.isEmpty()) {
            Set<String> used = new HashSet<>();
            for (PsiFile each : files) {
                used.addAll(usedClasses(each));
            }
            for (D2Declaration entry : classes) {
                report(entry, used, "Class", holder);
            }
        }
        List<D2Declaration> vars = D2PsiUtil.sectionEntries(file, "vars");
        if (!vars.isEmpty()) {
            Set<String> used = new HashSet<>();
            for (PsiFile each : files) {
                Matcher matcher = SUBSTITUTION.matcher(each.getText());
                while (matcher.find()) {
                    used.add(matcher.group(1));
                }
            }
            used.add("d2-config");
            for (D2Declaration entry : vars) {
                report(entry, used, "Variable", holder);
            }
        }
    }

    private static void report(D2Declaration entry, Set<String> used, String kind, ProblemsHolder holder) {
        String name = D2PsiUtil.entryName(entry);
        if (name.isEmpty() || name.contains("*") || used.contains(name) || entry.getKeyPath() == null) {
            return;
        }
        holder.registerProblem(entry.getKeyPath().getKeySegmentList().get(0),
                kind + " '" + name + "' is never used in this file",
                ProblemHighlightType.LIKE_UNUSED_SYMBOL,
                new D2Fixes.RemoveDeclaration("Remove unused " + kind.toLowerCase() + " '" + name + "'"));
    }

    private static Set<String> usedClasses(PsiFile file) {
        Set<String> used = new HashSet<>();
        for (D2Declaration declaration : PsiTreeUtil.findChildrenOfType(file, D2Declaration.class)) {
            D2Value value = declaration.getValue();
            if (value == null || !"class".equals(D2PsiUtil.lastKey(declaration))) {
                continue;
            }
            List<D2Value> items = value.getArray() == null ? List.of(value)
                    : PsiTreeUtil.getChildrenOfTypeAsList(value.getArray(), D2Value.class);
            for (D2Value item : items) {
                PsiElement token = item.getFirstChild();
                if (token != null) {
                    used.add(D2PsiUtil.unquote(token.getText()).trim());
                }
            }
        }
        return used;
    }
}
