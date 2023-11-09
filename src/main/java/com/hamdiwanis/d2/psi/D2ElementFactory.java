package com.hamdiwanis.d2.psi;

import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFileFactory;
import com.hamdiwanis.d2.D2FileType;

public class D2ElementFactory {

    public static D2Property createProperty(Project project, String name) {
        final D2File file = createFile(project, name);
        return (D2Property) file.getFirstChild();
    }

    public static D2File createFile(Project project, String text) {
        String name = "dummy.d2";
        return (D2File) PsiFileFactory.getInstance(project).createFileFromText(name, D2FileType.INSTANCE, text);
    }

    public static D2Property createProperty(Project project, String name, String value) {
        final D2File file = createFile(project, name + " = " + value);
        return (D2Property) file.getFirstChild();
    }

    public static PsiElement createCRLF(Project project) {
        final D2File file = createFile(project, "\n");
        return file.getFirstChild();
    }

}
