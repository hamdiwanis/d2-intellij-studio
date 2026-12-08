package com.hamdiwanis.d2.highlight;

import com.hamdiwanis.d2.psi.D2ImportPath;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.hamdiwanis.d2.psi.D2Types;
import com.hamdiwanis.d2.psi.D2Value;
import com.intellij.lang.annotation.AnnotationHolder;
import com.intellij.lang.annotation.Annotator;
import com.intellij.lang.annotation.HighlightSeverity;
import com.intellij.openapi.editor.colors.TextAttributesKey;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Highlighting that depends on position rather than on the token alone: reserved words are only
 * keywords where D2 reads them as properties, and {@code ${...}} can appear inside a longer value.
 */
public final class D2Annotator implements Annotator, DumbAware {

    private static final Pattern SUBSTITUTION = Pattern.compile("\\$\\{[^}\\n]*}");

    @Override
    public void annotate(@NotNull PsiElement element, @NotNull AnnotationHolder holder) {
        if (element instanceof D2KeySegment segment) {
            if (D2PsiUtil.isKeyword(segment)) {
                color(holder, segment.getTextRange(), D2SyntaxHighlighter.KEYWORD);
            }
        } else if (element instanceof D2ImportPath) {
            color(holder, element.getTextRange(), D2SyntaxHighlighter.IMPORT);
        } else if (element instanceof D2Value value) {
            PsiElement token = value.getFirstChild();
            IElementType type = token == null ? null : token.getNode().getElementType();
            if (type == D2Types.UNQUOTED_VALUE || type == D2Types.STRING) {
                int start = token.getTextRange().getStartOffset();
                Matcher matcher = SUBSTITUTION.matcher(token.getText());
                while (matcher.find()) {
                    color(holder, new TextRange(start + matcher.start(), start + matcher.end()), D2SyntaxHighlighter.SUBSTITUTION);
                }
            }
        }
    }

    private static void color(AnnotationHolder holder, TextRange range, TextAttributesKey key) {
        holder.newSilentAnnotation(HighlightSeverity.INFORMATION).range(range).textAttributes(key).create();
    }
}
