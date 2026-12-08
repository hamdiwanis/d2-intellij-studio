package com.hamdiwanis.d2.intention;

import com.hamdiwanis.d2.editing.D2Statements;
import com.hamdiwanis.d2.psi.D2Block;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.hamdiwanis.d2.psi.D2Resolve;
import com.hamdiwanis.d2.psi.D2Types;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A shape that is written in two places, {@code a: { x }} and later {@code a.shape: circle} or {@code a: { y }},
 * becomes one declaration: the later one moves into the map of the first.
 */
public final class D2MergeDeclarationsIntention extends D2Intention {

    public D2MergeDeclarationsIntention() {
        super("Merge into the first declaration");
    }

    /** The declaration at the caret, when what it says can be moved into another one. */
    private static @Nullable D2Declaration movable(PsiElement element) {
        D2Declaration declaration = declarationByKey(element);
        if (declaration == null || isFilter(declaration)) {
            return null;
        }
        List<D2KeySegment> segments = segments(declaration);
        if (segments.isEmpty() || D2Resolve.rawTarget(segments.get(0)) == null) {
            return null; // a keyword such as style: nothing to merge by name
        }
        if (segments.size() == 1 && (declaration.getValue() != null || declaration.getBlock() == null)) {
            return null; // "a" or "a: Label" has nothing to move
        }
        return declaration;
    }

    /** The first statement before {@code declaration}, in the same map, that is just that shape's name. */
    private static @Nullable D2Declaration first(D2Declaration declaration) {
        String name = D2PsiUtil.name(segments(declaration).get(0));
        for (D2Declaration other : PsiTreeUtil.getChildrenOfTypeAsList(declaration.getParent(), D2Declaration.class)) {
            if (other == declaration) {
                return null;
            }
            List<D2KeySegment> segments = segments(other);
            if (segments.size() == 1 && !isFilter(other) && D2PsiUtil.name(segments.get(0)).equals(name)
                    && D2Resolve.rawTarget(segments.get(0)) != null) {
                return other;
            }
        }
        return null;
    }

    @Override
    @Nullable String name(@NotNull PsiElement element, @NotNull Editor editor) {
        D2Declaration declaration = movable(element);
        if (declaration == null || first(declaration) == null) {
            return null;
        }
        return "Merge into the first '" + D2PsiUtil.name(segments(declaration).get(0)) + "'";
    }

    @Override
    void run(@NotNull Project project, @NotNull Editor editor, @NotNull PsiElement element) {
        D2Declaration declaration = movable(element);
        D2Declaration target = declaration == null ? null : first(declaration);
        if (target == null) {
            return;
        }
        Document document = editor.getDocument();
        List<D2KeySegment> segments = segments(declaration);
        String body = segments.size() == 1
                ? D2Edit.inner(declaration.getBlock())
                : D2Edit.dedent(document.getText(new TextRange(segments.get(1).getTextRange().getStartOffset(),
                        declaration.getTextRange().getEndOffset())));

        List<D2Edit.Change> changes = new ArrayList<>();
        TextRange removal = D2Edit.removal(document, declaration);
        changes.add(new D2Edit.Change(removal.getStartOffset(), removal.getEndOffset(), ""));
        if (!body.isBlank()) {
            String indent = D2Statements.lineIndent(document, target.getTextRange().getStartOffset());
            String inside = indent + D2Statements.indentUnit(declaration.getContainingFile());
            D2Block block = target.getBlock();
            if (block == null) {
                int end = target.getTextRange().getEndOffset();
                changes.add(new D2Edit.Change(end, end, " {\n" + D2Edit.indent(body, inside) + "\n" + indent + "}"));
            } else {
                PsiElement brace = block.getLastChild();
                if (brace == null || brace.getNode().getElementType() != D2Types.RBRACE) {
                    return;
                }
                int braceOffset = brace.getTextRange().getStartOffset();
                int lineStart = document.getLineStartOffset(document.getLineNumber(braceOffset));
                if (block.getText().contains("\n") && document.getCharsSequence().subSequence(lineStart, braceOffset).toString().isBlank()) {
                    changes.add(new D2Edit.Change(lineStart, lineStart, D2Edit.indent(body, inside) + "\n"));
                } else {
                    String existing = D2Edit.inner(block);
                    String all = existing.isEmpty() ? body : existing + "\n" + body;
                    changes.add(new D2Edit.Change(block.getTextRange().getStartOffset(), block.getTextRange().getEndOffset(),
                            "{\n" + D2Edit.indent(all, inside) + "\n" + indent + "}"));
                }
            }
        }
        D2Edit.apply(project, document, changes);
    }
}
