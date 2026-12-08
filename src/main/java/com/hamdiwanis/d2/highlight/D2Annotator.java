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
import com.hamdiwanis.d2.settings.D2Settings;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Highlighting that depends on position rather than on the token alone: reserved words are only
 * keywords where D2 reads them as properties, and {@code ${...}} can appear inside a longer value.
 */
public final class D2Annotator implements Annotator, DumbAware {

    /**
     * One colour per shape, class and variable, the same wherever it is written, so a use can be matched to
     * its definition at a glance: a shape in a connection, a class after {@code class:}, a variable in
     * {@code ${...}}. Picked by the path, so it is also the same in every file. Light and dark value of each.
     */
    private static final JBColor[] OWN_COLOURS = {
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
                if (target != null) {
                    switch (target.kind()) {
                        case VAR -> own(holder, segment.getTextRange(), D2SyntaxHighlighter.VARIABLE, target.path());
                        case CLASS -> own(holder, segment.getTextRange(), D2SyntaxHighlighter.CLASS, target.path());
                        case SHAPE -> own(holder, segment.getTextRange(), D2SyntaxHighlighter.SHAPE, shape(target));
                        case BOARD -> color(holder, segment.getTextRange(), D2SyntaxHighlighter.BOARD);
                    }
                }
            }
        } else if (element instanceof D2ImportPath) {
            color(holder, element.getTextRange(), D2SyntaxHighlighter.IMPORT);
        } else if (element instanceof D2Value value) {
            PsiElement token = value.getFirstChild();
            IElementType type = token == null ? null : token.getNode().getElementType();
            if ((type == D2Types.UNQUOTED_VALUE || type == D2Types.STRING || type == D2Types.SINGLE_STRING) && namesClass(value)) {
                // class: name, class: [a; b]
                own(holder, token.getTextRange(), D2SyntaxHighlighter.CLASS, List.of(D2PsiUtil.unquote(token.getText())));
            }
            // A value that is nothing but ${name} is a token of its own.
            if (type == D2Types.UNQUOTED_VALUE || type == D2Types.STRING || type == D2Types.SUBSTITUTION) {
                int start = value.getTextRange().getStartOffset();
                for (D2ValueReferences.Substitution each : D2ValueReferences.substitutions(value)) {
                    own(holder, new TextRange(start + each.startOffset(), start + each.endOffset()), D2SyntaxHighlighter.VARIABLE, each.path());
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

    /** A shape's path with its board, in lower case: D2 does not tell {@code API} from {@code api}. */
    private static List<String> shape(D2Resolve.Target target) {
        List<String> path = new ArrayList<>(target.board());
        for (String name : target.path()) {
            path.add(name.toLowerCase(Locale.ROOT));
        }
        return path;
    }

    /** The colour of the thing with this path: below {@code vars}, in {@code classes}, or of a shape in its board. */
    public static @NotNull Color colourOf(@NotNull List<String> path) {
        return OWN_COLOURS[Math.floorMod(String.join(".", path).hashCode() * 31 + path.size(), OWN_COLOURS.length)];
    }

    /** Colours a name with the colour of what it names; {@code kind} gives everything but the text colour. */
    private static void own(AnnotationHolder holder, TextRange range, TextAttributesKey kind, List<String> path) {
        if (!D2Settings.get().ownColours) {
            color(holder, range, kind); // one colour per kind, from the colour scheme
            return;
        }
        TextAttributes attributes = EditorColorsManager.getInstance().getGlobalScheme().getAttributes(kind).clone();
        attributes.setForegroundColor(colourOf(path));
        holder.newSilentAnnotation(HighlightSeverity.INFORMATION).range(range)
                .enforcedTextAttributes(attributes).create();
    }

    private static void color(AnnotationHolder holder, TextRange range, TextAttributesKey key) {
        holder.newSilentAnnotation(HighlightSeverity.INFORMATION).range(range).textAttributes(key).create();
    }
}
