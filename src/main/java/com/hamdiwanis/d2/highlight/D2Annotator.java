package com.hamdiwanis.d2.highlight;

import com.hamdiwanis.d2.psi.D2Block;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2ImportPath;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.hamdiwanis.d2.psi.D2Resolve;
import com.hamdiwanis.d2.psi.D2Types;
import com.hamdiwanis.d2.psi.D2Value;
import com.hamdiwanis.d2.reference.D2ValueReferences;
import com.intellij.lang.annotation.AnnotationHolder;
import com.intellij.lang.annotation.Annotator;
import com.intellij.lang.annotation.HighlightSeverity;
import com.intellij.openapi.editor.colors.EditorColorsManager;
import com.intellij.openapi.editor.colors.TextAttributesKey;
import com.intellij.openapi.editor.markup.TextAttributes;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.ui.JBColor;
import org.jetbrains.annotations.NotNull;

import java.awt.Color;
import java.util.List;

/**
 * Highlighting that depends on position rather than on the token alone: reserved words are only
 * keywords where D2 reads them as properties, and {@code ${...}} can appear inside a longer value.
 */
public final class D2Annotator implements Annotator, DumbAware {

    /**
     * One colour per variable, the same where it is defined and in every {@code ${...}} that uses it, so a
     * use can be matched to its definition at a glance. Picked by the variable's path, so it is also the same
     * in every file. Light and dark value of each.
     */
    private static final JBColor[] VARIABLE_COLOURS = {
            new JBColor(0x0F7B8A, 0x4EC9D4), new JBColor(0x9B3DB8, 0xD19AE8), new JBColor(0x2E7D32, 0x8BCB6B),
            new JBColor(0xB5540A, 0xF0A45D), new JBColor(0x1E62C4, 0x6FA8F7), new JBColor(0xB0276B, 0xF08CB8),
            new JBColor(0x6B6F00, 0xC9CC5A), new JBColor(0x5B4BC4, 0xA79BF5), new JBColor(0x00796B, 0x5FD1B8),
            new JBColor(0xA1432E, 0xE8937D), new JBColor(0x3D6E8F, 0x8DBBDD), new JBColor(0x7A5A00, 0xDDB45A),
    };

    @Override
    public void annotate(@NotNull PsiElement element, @NotNull AnnotationHolder holder) {
        if (element instanceof D2KeySegment segment) {
            if (D2PsiUtil.isKeyword(segment)) {
                color(holder, segment.getTextRange(), D2SyntaxHighlighter.KEYWORD);
            } else {
                // What the name stands for, from where it is written: a shape, a class, a variable or a board.
                D2Resolve.Target target = D2Resolve.rawTarget(segment);
                if (target != null && target.kind() == D2Resolve.Kind.VAR) {
                    variable(holder, segment.getTextRange(), target.path());
                } else if (target != null) {
                    color(holder, segment.getTextRange(), switch (target.kind()) {
                        case SHAPE -> D2SyntaxHighlighter.SHAPE;
                        case CLASS -> D2SyntaxHighlighter.CLASS;
                        case VAR -> D2SyntaxHighlighter.VARIABLE; // handled above
                        case BOARD -> D2SyntaxHighlighter.BOARD;
                    });
                }
            }
        } else if (element instanceof D2ImportPath) {
            color(holder, element.getTextRange(), D2SyntaxHighlighter.IMPORT);
        } else if (element instanceof D2Value value) {
            PsiElement token = value.getFirstChild();
            IElementType type = token == null ? null : token.getNode().getElementType();
            if ((type == D2Types.UNQUOTED_VALUE || type == D2Types.STRING || type == D2Types.SINGLE_STRING) && namesClass(value)) {
                color(holder, token.getTextRange(), D2SyntaxHighlighter.CLASS); // class: name, class: [a; b]
            }
            if (type == D2Types.UNQUOTED_VALUE || type == D2Types.STRING) {
                int start = value.getTextRange().getStartOffset();
                for (D2ValueReferences.Substitution each : D2ValueReferences.substitutions(value)) {
                    variable(holder, new TextRange(start + each.startOffset(), start + each.endOffset()), each.path());
                }
            }
        }
    }

    /** Whether this value is a class name: the value of {@code class}, or an entry of its list. */
    private static boolean namesClass(D2Value value) {
        D2Declaration owner = PsiTreeUtil.getParentOfType(value, D2Declaration.class);
        if (owner == null || !"class".equals(D2PsiUtil.lastKey(owner))) {
            return false;
        }
        // Not a value further down, such as one inside a map written after "class:".
        return PsiTreeUtil.getParentOfType(value, D2Block.class, D2Declaration.class) == owner;
    }

    /** The colour of the variable with this path below {@code vars}. */
    public static @NotNull Color variableColour(@NotNull List<String> path) {
        return VARIABLE_COLOURS[Math.floorMod(String.join(".", path).hashCode() * 31 + path.size(), VARIABLE_COLOURS.length)];
    }

    private static void variable(AnnotationHolder holder, TextRange range, List<String> path) {
        // The colour scheme's "Variable" settings stay in force for everything but the text colour.
        TextAttributes attributes = EditorColorsManager.getInstance().getGlobalScheme()
                .getAttributes(D2SyntaxHighlighter.VARIABLE).clone();
        attributes.setForegroundColor(variableColour(path));
        holder.newSilentAnnotation(HighlightSeverity.INFORMATION).range(range)
                .enforcedTextAttributes(attributes).create();
    }

    private static void color(AnnotationHolder holder, TextRange range, TextAttributesKey key) {
        holder.newSilentAnnotation(HighlightSeverity.INFORMATION).range(range).textAttributes(key).create();
    }
}
