package com.hamdiwanis.d2.intention;

import com.hamdiwanis.d2.editing.D2Statements;
import com.hamdiwanis.d2.psi.D2Connection;
import com.hamdiwanis.d2.psi.D2Connector;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2KeyPath;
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
 * {@code a -> b -> c: label} becomes {@code a -> b: label} and {@code b -> c: label}, so that each connection
 * can get a label and style of its own. D2 gives the label of a chain to every link, so each copy keeps it.
 */
public final class D2SplitChainIntention extends D2Intention {

    public D2SplitChainIntention() {
        super("Split into separate connections");
    }

    private static @Nullable D2Connection chain(PsiElement element) {
        D2Connection connection = PsiTreeUtil.getParentOfType(element, D2Connection.class, false);
        if (connection == null || connection.getConnectorList().size() < 2
                || !(connection.getParent() instanceof D2Declaration declaration) || isFilter(declaration)
                || connection.getKeyPathList().size() != connection.getConnectorList().size() + 1) {
            return null;
        }
        return connection;
    }

    @Override
    @Nullable String name(@NotNull PsiElement element, @NotNull Editor editor) {
        return chain(element) != null ? getFamilyName() : null;
    }

    @Override
    void run(@NotNull Project project, @NotNull Editor editor, @NotNull PsiElement element) {
        D2Connection connection = chain(element);
        if (connection == null) {
            return;
        }
        Document document = editor.getDocument();
        TextRange range = connection.getParent().getTextRange();
        String suffix = document.getText(new TextRange(connection.getTextRange().getEndOffset(), range.getEndOffset()));
        String indent = D2Statements.lineIndent(document, range.getStartOffset());
        List<D2KeyPath> ends = connection.getKeyPathList();
        List<D2Connector> arrows = connection.getConnectorList();
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < arrows.size(); i++) {
            lines.add(ends.get(i).getText() + " " + arrows.get(i).getText() + " " + ends.get(i + 1).getText() + suffix);
        }
        D2Edit.apply(project, document, List.of(new D2Edit.Change(range.getStartOffset(), range.getEndOffset(),
                String.join("\n" + indent, lines))));
    }
}
