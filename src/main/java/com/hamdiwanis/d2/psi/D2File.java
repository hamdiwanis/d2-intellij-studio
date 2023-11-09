package com.hamdiwanis.d2.psi;

import com.hamdiwanis.d2.D2FileType;
import com.hamdiwanis.d2.D2Language;
import com.intellij.extapi.psi.PsiFileBase;
import com.intellij.openapi.fileTypes.FileType;
import com.intellij.psi.FileViewProvider;
import org.jetbrains.annotations.NotNull;

public class D2File extends PsiFileBase {

    public D2File(@NotNull FileViewProvider viewProvider) {
        super(viewProvider, D2Language.INSTANCE);
    }

    @NotNull
    @Override
    public FileType getFileType() {
        return D2FileType.INSTANCE;
    }

    @Override
    public String toString() {
        return "D2 File";
    }

}