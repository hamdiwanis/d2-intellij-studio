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
import com.hamdiwanis.d2.reference.D2ValueReferences;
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

/** Writes the value of a variable in place of every {@code ${name}} in the file and removes the variable. */
public final class D2InlineVariableIntention extends D2Intention {

    public D2InlineVariableIntention() {
        super("Inline variable");
    }

    /** The variable at the caret: on its name in {@code vars}, or on a {@code ${name}}. */
    private static @Nullable D2Resolve.Target variable(PsiElement element, Editor editor) {
        PsiFile file = element.getContainingFile();
        D2Resolve.Index index = D2Resolve.index(file);
        D2KeySegment key = PsiTreeUtil.getParentOfType(element, D2KeySegment.class, false);
        if (key != null) {
            D2Resolve.Target target = index.target(key);
            return target != null && target.kind() == D2Resolve.Kind.VAR ? target : null;
        }
        D2Value value = PsiTreeUtil.getParentOfType(element, D2Value.class, false);
        if (value == null) {
            return null;
        }
        int caret = editor.getCaretModel().getOffset() - value.getTextRange().getStartOffset();
        for (D2ValueReferences.Substitution substitution : D2ValueReferences.substitutions(value)) {
            if (substitution.startOffset() <= caret && caret <= substitution.endOffset()) {
                D2KeySegment declared = index.findVar(value, substitution.path());
                return declared == null ? null : index.target(declared);
            }
        }
        return null;
    }

    /** The one place in this file that gives the variable a one-line value; null when there is no such single place. */
    private static @Nullable D2Declaration definition(PsiFile file, D2Resolve.Target target) {
        List<D2KeySegment> mentions = D2Resolve.index(file).mentions().get(target);
        D2Declaration found = null;
        for (D2KeySegment mention : mentions == null ? List.<D2KeySegment>of() : mentions) {
            if (!(mention.getParent() instanceof D2KeyPath path) || !(path.getParent() instanceof D2Declaration declaration)) {
                return null;
            }
            List<D2KeySegment> segments = path.getKeySegmentList();
            if (segments.get(segments.size() - 1) != mention) {
                return null; // it has keys below it: a map, not a value
            }
            D2Value value = declaration.getValue();
            if (found != null || mention.getContainingFile() != file || declaration.getBlock() != null || value == null
                    || value.getArray() != null || value.getImportExpr() != null || value.getBlockString() != null) {
                return null;
            }
            found = declaration;
        }
        return found;
    }

    @Override
    @Nullable String name(@NotNull PsiElement element, @NotNull Editor editor) {
        D2Resolve.Target target = variable(element, editor);
        PsiFile file = element.getContainingFile();
        if (target == null || definition(file, target) == null || !D2Imports.importers(file.getOriginalFile()).isEmpty()) {
            return null;
        }
        return "Inline variable '" + String.join(".", target.path()) + "'";
    }

    /** The text to write for a use: the value as written when it stands alone, otherwise fitted into the text around it. */
    private static String replacement(D2Value definition, D2Value use, D2ValueReferences.Substitution substitution) {
        String text = definition.getText();
        if (substitution.startOffset() == 0 && substitution.endOffset() == use.getTextLength()) {
            return text;
        }
        if (use.getString() == null) {
            return D2PsiUtil.unquote(text);
        }
        if (definition.getString() != null) {
            return text.substring(1, text.length() - 1); // already escaped for double quotes
        }
        return D2PsiUtil.unquote(text).replace("\\", "\\\\").replace("\"", "\\\"");
    }

    @Override
    void run(@NotNull Project project, @NotNull Editor editor, @NotNull PsiElement element) {
        PsiFile file = element.getContainingFile();
        D2Resolve.Target target = variable(element, editor);
        D2Declaration definition = target == null ? null : definition(file, target);
        if (definition == null || definition.getValue() == null) {
            return;
        }
        Document document = editor.getDocument();
        D2Resolve.Index index = D2Resolve.index(file);
        List<D2Edit.Change> changes = new ArrayList<>();
        for (D2Value use : PsiTreeUtil.findChildrenOfType(file, D2Value.class)) {
            int start = use.getTextRange().getStartOffset();
            for (D2ValueReferences.Substitution substitution : D2ValueReferences.substitutions(use)) {
                D2KeySegment declared = index.findVar(use, substitution.path());
                if (declared != null && target.equals(index.target(declared))) {
                    changes.add(new D2Edit.Change(start + substitution.startOffset(), start + substitution.endOffset(),
                            replacement(definition.getValue(), use, substitution)));
                }
            }
        }
        TextRange removal = D2Edit.removal(document, emptied(definition));
        changes.add(new D2Edit.Change(removal.getStartOffset(), removal.getEndOffset(), ""));
        D2Edit.apply(project, document, changes);
    }

    /** {@code definition}, or the whole {@code vars: { }} around it when nothing else is in it. */
    static PsiElement emptied(D2Declaration definition) {
        if (definition.getParent() instanceof D2Block block && block.getParent() instanceof D2Declaration owner
                && owner.getValue() == null && segments(owner).size() == 1 && !D2PsiUtil.isInside(owner, "vars")
                && !D2PsiUtil.isInside(owner, "classes")) {
            String name = D2PsiUtil.name(segments(owner).get(0));
            if (name.equals("vars") || name.equals("classes")) {
                for (PsiElement child = block.getFirstChild(); child != null; child = child.getNextSibling()) {
                    if (D2Statements.isStatement(child) && child != definition) {
                        return definition;
                    }
                }
                return owner;
            }
        }
        return definition;
    }
}
