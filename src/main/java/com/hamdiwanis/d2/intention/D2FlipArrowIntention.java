package com.hamdiwanis.d2.intention;

import com.hamdiwanis.d2.psi.D2Connection;
import com.hamdiwanis.d2.psi.D2Connector;
import com.hamdiwanis.d2.psi.D2EdgeRef;
import com.hamdiwanis.d2.psi.D2Types;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** {@code a -> b} becomes {@code a <- b}: the arrow turns round, the shapes stay where they are. */
public final class D2FlipArrowIntention extends D2Intention {

    public D2FlipArrowIntention() {
        super("Flip arrow direction");
    }

    /** The arrow at the caret, or in a chain the last one before the caret. */
    private static @Nullable D2Connector arrow(PsiElement element, Editor editor) {
        D2Connection connection = PsiTreeUtil.getParentOfType(element, D2Connection.class, false);
        if (connection == null || connection.getParent() instanceof D2EdgeRef) {
            return null; // (a -> b)[0] names an existing connection; flipping it would name another
        }
        D2Connector connector = PsiTreeUtil.getParentOfType(element, D2Connector.class, false);
        if (connector == null) {
            List<D2Connector> all = connection.getConnectorList();
            if (all.isEmpty()) {
                return null;
            }
            connector = all.get(0);
            int caret = editor.getCaretModel().getOffset();
            for (D2Connector each : all) {
                if (each.getTextRange().getStartOffset() <= caret) {
                    connector = each;
                }
            }
        }
        IElementType type = connector.getFirstChild() == null ? null : connector.getFirstChild().getNode().getElementType();
        return type == D2Types.ARROW || type == D2Types.BACK_ARROW ? connector : null;
    }

    @Override
    @Nullable String name(@NotNull PsiElement element, @NotNull Editor editor) {
        return arrow(element, editor) != null ? getFamilyName() : null;
    }

    @Override
    void run(@NotNull Project project, @NotNull Editor editor, @NotNull PsiElement element) {
        D2Connector connector = arrow(element, editor);
        if (connector == null) {
            return;
        }
        String text = connector.getText();
        // Keeps the length of the arrow: --> becomes <--.
        String flipped = text.startsWith("<") ? text.substring(1) + ">" : "<" + text.substring(0, text.length() - 1);
        TextRange range = connector.getTextRange();
        D2Edit.apply(project, editor.getDocument(), List.of(new D2Edit.Change(range.getStartOffset(), range.getEndOffset(), flipped)));
    }
}
