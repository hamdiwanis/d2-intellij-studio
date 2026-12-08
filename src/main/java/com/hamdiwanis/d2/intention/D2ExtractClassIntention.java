package com.hamdiwanis.d2.intention;

import com.hamdiwanis.d2.editing.D2Statements;
import com.hamdiwanis.d2.psi.D2Block;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2PsiUtil;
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

/** Moves the {@code style} of a shape into a new entry of {@code classes} and gives the shape that class. */
public final class D2ExtractClassIntention extends D2Intention {

    public D2ExtractClassIntention() {
        super("Extract style to a class");
    }

    private static boolean startsWith(D2Declaration declaration, String key) {
        List<D2KeySegment> segments = segments(declaration);
        return !segments.isEmpty() && !isFilter(declaration) && !D2PsiUtil.isQuoted(segments.get(0))
                && D2PsiUtil.name(segments.get(0)).equals(key);
    }

    /** The shape whose map the caret's key belongs to: the shape itself, or a {@code style} line directly in its map. */
    private static @Nullable D2Declaration shape(PsiElement element) {
        D2Declaration declaration = declarationByKey(element);
        if (declaration == null) {
            return null;
        }
        if (startsWith(declaration, "style") && declaration.getParent() instanceof D2Block block
                && block.getParent() instanceof D2Declaration owner) {
            declaration = owner;
        }
        List<D2KeySegment> segments = segments(declaration);
        if (declaration.getBlock() == null || segments.isEmpty() || isFilter(declaration)
                || D2PsiUtil.isInside(declaration, "classes") || D2PsiUtil.isInside(declaration, "vars")) {
            return null;
        }
        D2Resolve.Target target = D2Resolve.target(segments.get(segments.size() - 1));
        if (target == null || target.kind() != D2Resolve.Kind.SHAPE) {
            return null;
        }
        return styles(declaration).isEmpty() ? null : declaration;
    }

    /** The {@code style: { }} and {@code style.x: y} lines of the shape's map; none when it already has a class. */
    private static List<D2Declaration> styles(D2Declaration shape) {
        List<D2Declaration> styles = new ArrayList<>();
        for (D2Declaration child : PsiTreeUtil.getChildrenOfTypeAsList(shape.getBlock(), D2Declaration.class)) {
            if (startsWith(child, "class")) {
                return List.of();
            }
            if (startsWith(child, "style")) {
                styles.add(child);
            }
        }
        return styles;
    }

    @Override
    @Nullable String name(@NotNull PsiElement element, @NotNull Editor editor) {
        return shape(element) != null ? getFamilyName() : null;
    }

    @Override
    void run(@NotNull Project project, @NotNull Editor editor, @NotNull PsiElement element) {
        D2Declaration shape = shape(element);
        if (shape == null) {
            return;
        }
        PsiFile file = shape.getContainingFile();
        Document document = editor.getDocument();
        List<D2KeySegment> segments = segments(shape);
        String name = D2Edit.uniqueName(D2PsiUtil.name(segments.get(segments.size() - 1)), D2Resolve.index(file).classNames());
        String unit = D2Statements.indentUnit(file);

        List<D2Edit.Change> changes = new ArrayList<>();
        StringBuilder body = new StringBuilder();
        boolean first = true;
        for (D2Declaration style : styles(shape)) {
            body.append('\n').append(D2Edit.indent(D2Edit.dedent(style.getText()), unit));
            if (first) {
                TextRange range = style.getTextRange();
                changes.add(new D2Edit.Change(range.getStartOffset(), range.getEndOffset(), "class: " + name));
                first = false;
            } else {
                TextRange range = D2Edit.removal(document, style);
                changes.add(new D2Edit.Change(range.getStartOffset(), range.getEndOffset(), ""));
            }
        }
        changes.add(D2Edit.addToSection(file, document, "classes", name + ": {" + body + "\n}"));
        D2Edit.apply(project, document, changes);
    }
}
