package com.hamdiwanis.d2.intention;

import com.hamdiwanis.d2.editing.D2Statements;
import com.hamdiwanis.d2.psi.D2Block;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2Imports;
import com.hamdiwanis.d2.psi.D2KeyPath;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.hamdiwanis.d2.psi.D2Resolve;
import com.hamdiwanis.d2.psi.D2Value;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiReference;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code class: x} becomes what the class {@code x} sets, written out. The class itself is removed when this
 * was its last use.
 */
public final class D2InlineClassIntention extends D2Intention {

    public D2InlineClassIntention() {
        super("Inline class");
    }

    /** The {@code class: x} (or {@code a.class: x}) the caret is in, with one class and not a list of them. */
    private static @Nullable D2Declaration use(PsiElement element) {
        D2Declaration declaration = PsiTreeUtil.getParentOfType(element, D2Declaration.class, false);
        D2Value value = declaration == null ? null : declaration.getValue();
        if (value == null || isFilter(declaration) || declaration.getBlock() != null || !"class".equals(D2PsiUtil.lastKey(declaration))
                || value.getArray() != null || value.getImportExpr() != null || value.getBlockString() != null
                || value.getText().contains("${")) {
            return null;
        }
        List<D2KeySegment> segments = segments(declaration);
        return segments.isEmpty() || D2PsiUtil.isQuoted(segments.get(segments.size() - 1)) ? null : declaration;
    }

    /** The one {@code name: { }} in this file's {@code classes} that defines the class; null when there is no single one. */
    private static @Nullable D2Declaration definition(PsiFile file, String name) {
        D2Resolve.Index index = D2Resolve.index(file);
        D2KeySegment declared = index.findClass(name);
        D2Resolve.Target target = declared == null ? null : index.target(declared);
        List<D2KeySegment> mentions = target == null ? null : index.mentions().get(target);
        if (mentions == null || mentions.size() != 1 || declared.getContainingFile() != file
                || !(declared.getParent() instanceof D2KeyPath path) || path.getKeySegmentList().size() != 1
                || !(path.getParent() instanceof D2Declaration declaration) || declaration.getBlock() == null
                || declaration.getValue() != null) {
            return null;
        }
        return declaration;
    }

    private static String className(D2Declaration use) {
        return D2PsiUtil.unquote(use.getValue().getText()).trim();
    }

    /** The statements of the class, each without indentation; null when one of them cannot follow {@code a.}. */
    private static @Nullable List<String> statements(D2Block block, boolean dotted) {
        List<String> result = new ArrayList<>();
        for (PsiElement child = block.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (!D2Statements.isStatement(child)) {
                continue;
            }
            if (dotted && (!(child instanceof D2Declaration declaration) || declaration.getKeyPath() == null || isFilter(declaration)
                    || declaration.getConnection() != null || declaration.getEdgeRef() != null)) {
                return null;
            }
            result.add(D2Edit.dedent(child.getText()));
        }
        return result;
    }

    @Override
    @Nullable String name(@NotNull PsiElement element, @NotNull Editor editor) {
        D2Declaration use = use(element);
        PsiFile file = element.getContainingFile();
        D2Declaration definition = use == null ? null : definition(file, className(use));
        if (definition == null || PsiTreeUtil.isAncestor(definition, use, false)
                || statements(definition.getBlock(), segments(use).size() > 1) == null) {
            return null;
        }
        return "Inline class '" + className(use) + "'";
    }

    /** True when some other value in the file (or a file that imports it) still names the class. */
    private static boolean usedElsewhere(PsiFile file, D2Declaration definition, D2Declaration use) {
        if (!D2Imports.importers(file.getOriginalFile()).isEmpty()) {
            return true;
        }
        PsiElement key = segments(definition).get(0);
        for (D2Value value : PsiTreeUtil.findChildrenOfType(file, D2Value.class)) {
            if (PsiTreeUtil.isAncestor(use, value, false)) {
                continue;
            }
            for (PsiReference reference : value.getReferences()) {
                if (reference.resolve() == key) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    void run(@NotNull Project project, @NotNull Editor editor, @NotNull PsiElement element) {
        D2Declaration use = use(element);
        PsiFile file = element.getContainingFile();
        D2Declaration definition = use == null ? null : definition(file, className(use));
        if (definition == null) {
            return;
        }
        List<D2KeySegment> segments = segments(use);
        List<String> statements = statements(definition.getBlock(), segments.size() > 1);
        if (statements == null) {
            return;
        }
        Document document = editor.getDocument();
        TextRange range = use.getTextRange();
        String indent = D2Statements.lineIndent(document, range.getStartOffset());
        // a.b.class: x  ->  every line of the class under a.b.
        String prefix = segments.size() > 1
                ? document.getText(new TextRange(range.getStartOffset(), segments.get(segments.size() - 1).getTextRange().getStartOffset()))
                : "";
        StringBuilder text = new StringBuilder();
        for (String statement : statements) {
            if (!text.isEmpty()) {
                text.append('\n').append(indent);
            }
            text.append(prefix).append(statement.replace("\n", "\n" + indent));
        }
        List<D2Edit.Change> changes = new ArrayList<>();
        if (text.isEmpty()) {
            TextRange removal = D2Edit.removal(document, use);
            changes.add(new D2Edit.Change(removal.getStartOffset(), removal.getEndOffset(), ""));
        } else {
            changes.add(new D2Edit.Change(range.getStartOffset(), range.getEndOffset(), text.toString()));
        }
        if (!usedElsewhere(file, definition, use)) {
            TextRange removal = D2Edit.removal(document, D2InlineVariableIntention.emptied(definition));
            changes.add(new D2Edit.Change(removal.getStartOffset(), removal.getEndOffset(), ""));
        }
        D2Edit.apply(project, document, changes);
    }
}
