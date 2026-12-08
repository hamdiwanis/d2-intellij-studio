package com.hamdiwanis.d2.hints;

import com.hamdiwanis.d2.documentation.D2Describe;
import com.hamdiwanis.d2.documentation.D2Docs;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2Types;
import com.hamdiwanis.d2.psi.D2Value;
import com.intellij.codeInsight.hints.declarative.HintFormat;
import com.intellij.codeInsight.hints.declarative.InlayHintsCollector;
import com.intellij.codeInsight.hints.declarative.InlayHintsProvider;
import com.intellij.codeInsight.hints.declarative.InlineInlayPosition;
import com.intellij.codeInsight.hints.declarative.SharedBypassCollector;
import com.intellij.openapi.editor.Editor;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import kotlin.Unit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Shows the range a numeric style property accepts, after its value: {@code opacity: 0.4} <i>0..1</i>. */
public final class D2RangeHintsProvider implements InlayHintsProvider {

    @Override
    public @Nullable InlayHintsCollector createCollector(@NotNull PsiFile file, @NotNull Editor editor) {
        return (SharedBypassCollector) (element, sink) -> {
            if (!(element instanceof D2Declaration declaration)) {
                return;
            }
            D2Value value = declaration.getValue();
            PsiElement token = value == null ? null : value.getFirstChild();
            if (token == null || token.getNode().getElementType() != D2Types.NUMBER) {
                return;
            }
            double[] range = D2Describe.range(declaration);
            if (range == null) {
                return;
            }
            String shown = D2Docs.number(range[0]) + ".." + D2Docs.number(range[1]);
            sink.addPresentation(new InlineInlayPosition(value.getTextRange().getEndOffset(), true, 0), null,
                    "Allowed range", HintFormat.Companion.getDefault(), builder -> {
                        builder.text(shown, null);
                        return Unit.INSTANCE;
                    });
        };
    }
}
