package com.hamdiwanis.d2.intention;

import com.hamdiwanis.d2.editing.D2Statements;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2Resolve;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Removes a shape from the file: every statement that declares it, sets something on it or on a shape inside it,
 * and every connection it takes part in.
 */
public final class D2DeleteShapeIntention extends D2Intention {

    public D2DeleteShapeIntention() {
        super("Delete shape and its connections");
    }

    private static @Nullable D2Resolve.Target shape(PsiElement element) {
        D2KeySegment key = PsiTreeUtil.getParentOfType(element, D2KeySegment.class, false);
        D2Resolve.Target target = key == null ? null : D2Resolve.index(key.getContainingFile()).target(key);
        return target != null && target.kind() == D2Resolve.Kind.SHAPE && !target.path().isEmpty() ? target : null;
    }

    @Override
    @Nullable String name(@NotNull PsiElement element, @NotNull Editor editor) {
        D2Resolve.Target target = shape(element);
        return target == null ? null : "Delete '" + String.join(".", target.path()) + "' and its connections";
    }

    private static boolean within(D2Resolve.Target shape, D2Resolve.Target other) {
        List<String> path = shape.path();
        return other.kind() == D2Resolve.Kind.SHAPE && other.board().equals(shape.board())
                && other.path().size() >= path.size() && other.path().subList(0, path.size()).equals(path);
    }

    /** The statement a mention is part of: for a key inside a connection, the whole connection. */
    private static @Nullable PsiElement statement(PsiElement mention) {
        PsiElement element = mention;
        while (element != null && !(element instanceof PsiFile) && !D2Statements.isStatement(element)) {
            element = element.getParent();
        }
        return element instanceof PsiFile ? null : element;
    }

    @Override
    void run(@NotNull Project project, @NotNull Editor editor, @NotNull PsiElement element) {
        D2Resolve.Target target = shape(element);
        if (target == null) {
            return;
        }
        PsiFile file = element.getContainingFile();
        Document document = editor.getDocument();
        List<TextRange> ranges = new ArrayList<>();
        for (Map.Entry<D2Resolve.Target, List<D2KeySegment>> entry : D2Resolve.index(file).mentions().entrySet()) {
            if (!within(target, entry.getKey())) {
                continue;
            }
            for (D2KeySegment mention : entry.getValue()) {
                PsiElement statement = mention.getContainingFile() == file ? statement(mention) : null;
                if (statement != null) {
                    ranges.add(D2Edit.removal(document, statement));
                }
            }
        }
        // A statement inside one that goes anyway needs no change of its own.
        List<D2Edit.Change> changes = new ArrayList<>();
        for (TextRange range : ranges) {
            boolean covered = false;
            for (TextRange other : ranges) {
                covered |= !other.equals(range) && other.contains(range);
            }
            D2Edit.Change change = new D2Edit.Change(range.getStartOffset(), range.getEndOffset(), "");
            if (!covered && !changes.contains(change)) {
                changes.add(change);
            }
        }
        D2Edit.apply(project, document, changes);
    }
}
