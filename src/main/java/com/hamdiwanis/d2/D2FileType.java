package com.hamdiwanis.d2;

import com.intellij.openapi.fileTypes.LanguageFileType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;

public final class D2FileType extends LanguageFileType {

    public static final D2FileType INSTANCE = new D2FileType();

    private D2FileType() {
        super(D2Language.INSTANCE);
    }

    @NotNull
    @Override
    public String getName() {
        return "D2 File";
    }

    @NotNull
    @Override
    public String getDescription() {
        return "D2 language file";
    }

    @NotNull
    @Override
    public String getDefaultExtension() {
        return "d2";
    }

    @Nullable
    @Override
    public Icon getIcon() {
        return D2Icons.FILE;
    }

}