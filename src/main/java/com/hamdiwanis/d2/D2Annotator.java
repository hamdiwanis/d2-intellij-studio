package com.hamdiwanis.d2;

import com.intellij.lang.annotation.AnnotationHolder;
import com.intellij.lang.annotation.Annotator;
import com.intellij.lang.annotation.HighlightSeverity;
import com.intellij.openapi.editor.DefaultLanguageHighlighterColors;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiLiteralExpression;
import com.hamdiwanis.d2.psi.D2Property;
import org.jetbrains.annotations.NotNull;

import java.util.List;

final class D2Annotator implements Annotator {

    // Define strings for the D2 language prefix - used for annotations, line markers, etc.
    public static final String D2_PREFIX_STR = "D2";
    public static final String D2_SEPARATOR_STR = ":";

    @Override
    public void annotate(@NotNull final PsiElement element, @NotNull AnnotationHolder holder) {
        // Ensure the PSI Element is an expression
        if (!(element instanceof PsiLiteralExpression literalExpression)) {
            return;
        }

        // Ensure the Psi element contains a string that starts with the prefix and separator
        String value = literalExpression.getValue() instanceof String ? (String) literalExpression.getValue() : null;
        if (value == null || !value.startsWith(D2_PREFIX_STR + D2_SEPARATOR_STR)) {
            return;
        }

        // Define the text ranges (start is inclusive, end is exclusive)
        // "D2:key"
        //  01234567890
        TextRange prefixRange = TextRange.from(element.getTextRange().getStartOffset(), D2_PREFIX_STR.length() + 1);
        TextRange separatorRange = TextRange.from(prefixRange.getEndOffset(), D2_SEPARATOR_STR.length());
        TextRange keyRange = new TextRange(separatorRange.getEndOffset(), element.getTextRange().getEndOffset() - 1);

        // highlight "D2" prefix and ":" separator
        holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
                .range(prefixRange).textAttributes(DefaultLanguageHighlighterColors.KEYWORD).create();
        holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
                .range(separatorRange).textAttributes(D2SyntaxHighlighter.SEPARATOR).create();


        // Get the list of properties for given key
        String key = value.substring(D2_PREFIX_STR.length() + D2_SEPARATOR_STR.length());
        List<D2Property> properties = D2Util.findProperties(element.getProject(), key);
        if (properties.isEmpty()) {
            // todo
//            holder.newAnnotation(HighlightSeverity.ERROR, "Unresolved property")
//                    .range(keyRange)
//                    .highlightType(ProblemHighlightType.LIKE_UNKNOWN_SYMBOL)
//                    // ** Tutorial step 19. - Add a quick fix for the string containing possible properties
//                    .withFix(new D2CreatePropertyQuickFix(key))
//                    .create();
        } else {
            // Found at least one property, force the text attributes to D2 syntax value character
            holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
                    .range(keyRange).textAttributes(D2SyntaxHighlighter.VALUE).create();
        }
    }

}
