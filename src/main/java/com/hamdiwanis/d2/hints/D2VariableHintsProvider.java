package com.hamdiwanis.d2.hints;

import com.hamdiwanis.d2.documentation.D2Describe;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2Resolve;
import com.hamdiwanis.d2.psi.D2Value;
import com.hamdiwanis.d2.reference.D2ValueReferences;
import com.intellij.codeInsight.hints.declarative.HintFormat;
import com.intellij.codeInsight.hints.declarative.InlayHintsCollector;
import com.intellij.codeInsight.hints.declarative.InlayHintsProvider;
import com.intellij.codeInsight.hints.declarative.InlineInlayPosition;
import com.intellij.codeInsight.hints.declarative.SharedBypassCollector;
import com.intellij.openapi.editor.Editor;
import com.intellij.psi.PsiFile;
import kotlin.Unit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.regex.Pattern;

/** Shows what a variable holds, after the {@code ${name}} that uses it: {@code ${region}} <i>= eu</i>. */
public final class D2VariableHintsProvider implements InlayHintsProvider {

    private static final int MAX = 30;
    private static final Pattern URL = Pattern.compile("[A-Za-z][A-Za-z0-9+.-]*://");

    @Override
    public @Nullable InlayHintsCollector createCollector(@NotNull PsiFile file, @NotNull Editor editor) {
        return (SharedBypassCollector) (element, sink) -> {
            if (!(element instanceof D2Value value)) {
                return;
            }
            List<D2ValueReferences.Substitution> substitutions = D2ValueReferences.substitutions(value);
            if (substitutions.isEmpty()) {
                return;
            }
            D2Resolve.Index index = D2Resolve.index(file);
            int start = value.getTextRange().getStartOffset();
            for (D2ValueReferences.Substitution substitution : substitutions) {
                D2KeySegment declaration = index.findVar(value, substitution.path());
                D2Resolve.Target target = declaration == null ? null : index.target(declaration);
                List<D2KeySegment> mentions = target == null ? null : index.mentions().get(target);
                String text = mentions == null ? null : D2Describe.variableValue(mentions);
                if (text == null || URL.matcher(text).lookingAt()) {
                    continue; // not found, or a map; an address is long and says little, so it is left out
                }
                String shown = "= " + (text.length() > MAX ? text.substring(0, MAX - 1) + "…" : text);
                sink.addPresentation(new InlineInlayPosition(start + substitution.endOffset(), true, 0), null,
                        "Value of " + String.join(".", substitution.path()), HintFormat.Companion.getDefault(), builder -> {
                            builder.text(shown, null);
                            return Unit.INSTANCE;
                        });
            }
        };
    }
}
