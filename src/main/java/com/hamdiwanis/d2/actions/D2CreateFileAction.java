package com.hamdiwanis.d2.actions;

import com.hamdiwanis.d2.D2Icons;
import com.intellij.ide.actions.CreateFileFromTemplateAction;
import com.intellij.ide.actions.CreateFileFromTemplateDialog;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiDirectory;
import org.jetbrains.annotations.NotNull;

/** New | D2 Diagram: an empty file or one of a few starting points. */
public final class D2CreateFileAction extends CreateFileFromTemplateAction implements DumbAware {

    /** The names of the file templates in {@code fileTemplates/internal}, the first being the default. */
    public static final String[][] TEMPLATES = {
            {"Empty diagram", "D2 Diagram"},
            {"Flowchart", "D2 Flowchart"},
            {"Sequence diagram", "D2 Sequence Diagram"},
            {"Tables (ERD)", "D2 Tables"},
            {"Grid", "D2 Grid"},
            {"Layers", "D2 Layers"},
    };

    public D2CreateFileAction() {
        super("D2 Diagram", "Create a D2 diagram", D2Icons.FILE);
    }

    @Override
    protected void buildDialog(@NotNull Project project, @NotNull PsiDirectory directory, CreateFileFromTemplateDialog.@NotNull Builder builder) {
        builder.setTitle("New D2 Diagram");
        for (String[] template : TEMPLATES) {
            builder.addKind(template[0], D2Icons.FILE, template[1]);
        }
    }

    @Override
    protected String getActionName(PsiDirectory directory, @NotNull String newName, String templateName) {
        return "Create D2 Diagram " + newName;
    }
}
