package com.hamdiwanis.d2;

import com.intellij.formatting.*;
import com.intellij.psi.codeStyle.CodeStyleSettings;
import com.hamdiwanis.d2.psi.D2Types;
import org.jetbrains.annotations.NotNull;

final class D2FormattingModelBuilder implements FormattingModelBuilder {

    private static SpacingBuilder createSpaceBuilder(CodeStyleSettings settings) {
        return new SpacingBuilder(settings, D2Language.INSTANCE)
                .around(D2Types.SEPARATOR)
                .spaceIf(settings.getCommonSettings(D2Language.INSTANCE.getID()).SPACE_AROUND_ASSIGNMENT_OPERATORS)
                .before(D2Types.PROPERTY)
                .none();
    }

    @Override
    public @NotNull FormattingModel createModel(@NotNull FormattingContext formattingContext) {
        final CodeStyleSettings codeStyleSettings = formattingContext.getCodeStyleSettings();
        return FormattingModelProvider
                .createFormattingModelForPsiFile(formattingContext.getContainingFile(),
                        new D2Block(formattingContext.getNode(),
                                Wrap.createWrap(WrapType.NONE, false),
                                Alignment.createAlignment(),
                                createSpaceBuilder(codeStyleSettings)),
                        codeStyleSettings);
    }

}
