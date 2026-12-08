package com.hamdiwanis.d2.editing;

import com.hamdiwanis.d2.psi.D2File;
import com.intellij.codeInsight.template.TemplateActionContext;
import com.intellij.codeInsight.template.TemplateContextType;
import org.jetbrains.annotations.NotNull;

/** Where the D2 live templates apply: anywhere in a D2 file. */
public final class D2TemplateContext extends TemplateContextType {

    public D2TemplateContext() {
        super("D2");
    }

    @Override
    public boolean isInContext(@NotNull TemplateActionContext context) {
        return context.getFile() instanceof D2File;
    }
}
