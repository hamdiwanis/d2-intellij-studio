package com.hamdiwanis.d2.intention;

import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2File;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2Types;
import com.intellij.codeInsight.intention.PsiElementBaseIntentionAction;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiElement;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.util.IncorrectOperationException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Base of the D2 intentions: one method says whether it applies (and under what name), one does it. */
abstract class D2Intention extends PsiElementBaseIntentionAction {

    private final String family;

    D2Intention(String family) {
        this.family = family;
        setText(family);
    }

    @Override
    public @NotNull String getFamilyName() {
        return family;
    }

    /** The text to show in the Alt-Enter menu, or null when the intention does not apply here. */
    abstract @Nullable String name(@NotNull PsiElement element, @NotNull Editor editor);

    abstract void run(@NotNull Project project, @NotNull Editor editor, @NotNull PsiElement element);

    /**
     * The element the intention works on. With the caret just after a word the platform hands over what follows it
     * (a colon, a blank), so the element that ends at the caret is tried as well.
     */
    private @Nullable PsiElement target(PsiElement element, Editor editor) {
        if (name(element, editor) != null) {
            return element;
        }
        int start = element.getTextRange().getStartOffset();
        if (start > 0 && editor.getCaretModel().getOffset() == start) {
            PsiElement before = element.getContainingFile().findElementAt(start - 1);
            if (before != null && name(before, editor) != null) {
                return before;
            }
        }
        return null;
    }

    @Override
    public boolean isAvailable(@NotNull Project project, Editor editor, @NotNull PsiElement element) {
        if (editor == null || !(element.getContainingFile() instanceof D2File)) {
            return false;
        }
        PsiElement target = target(element, editor);
        if (target == null) {
            return false;
        }
        setText(name(target, editor));
        return true;
    }

    @Override
    public void invoke(@NotNull Project project, Editor editor, @NotNull PsiElement element) throws IncorrectOperationException {
        PsiElement target = target(element, editor);
        if (target != null) {
            run(project, editor, target);
        }
    }

    // ---- helpers ----

    /** The innermost declaration whose key (not its value or map) contains {@code element}. */
    static @Nullable D2Declaration declarationByKey(PsiElement element) {
        D2Declaration declaration = PsiTreeUtil.getParentOfType(element, D2Declaration.class, false);
        if (declaration == null || declaration.getKeyPath() == null || !PsiTreeUtil.isAncestor(declaration.getKeyPath(), element, false)) {
            return null;
        }
        return declaration;
    }

    /** {@code &key: value} and {@code !&key: value} select shapes instead of setting something. */
    static boolean isFilter(D2Declaration declaration) {
        PsiElement first = declaration.getFirstChild();
        IElementType type = first == null ? null : first.getNode().getElementType();
        return type == D2Types.AMP || type == D2Types.NOT_AMP;
    }

    static List<D2KeySegment> segments(D2Declaration declaration) {
        return declaration.getKeyPath() == null ? List.of() : declaration.getKeyPath().getKeySegmentList();
    }

    static boolean isUnderscore(D2KeySegment segment) {
        return segment.getText().equals("_");
    }
}
