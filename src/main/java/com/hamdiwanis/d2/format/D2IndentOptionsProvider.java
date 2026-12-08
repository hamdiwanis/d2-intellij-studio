package com.hamdiwanis.d2.format;

import com.hamdiwanis.d2.D2FileType;
import com.intellij.openapi.fileTypes.FileType;
import com.intellij.psi.PsiFile;
import com.intellij.psi.codeStyle.CommonCodeStyleSettings;
import com.intellij.psi.codeStyle.FileTypeIndentOptionsProvider;
import org.jetbrains.annotations.NotNull;

/** Two spaces, like {@code d2 fmt} writes. Shown and changeable under Settings | Editor | Code Style | Other File Types. */
public final class D2IndentOptionsProvider implements FileTypeIndentOptionsProvider {

    @Override
    public CommonCodeStyleSettings.@NotNull IndentOptions createIndentOptions() {
        CommonCodeStyleSettings.IndentOptions options = new CommonCodeStyleSettings.IndentOptions();
        options.INDENT_SIZE = 2;
        options.TAB_SIZE = 2;
        options.CONTINUATION_INDENT_SIZE = 2;
        options.USE_TAB_CHARACTER = false;
        return options;
    }

    @Override
    public @NotNull FileType getFileType() {
        return D2FileType.INSTANCE;
    }

    @Override
    public String getPreviewText() {
        return "server: {\n  api -> db: reads\n  db: {\n    shape: cylinder\n  }\n}\n";
    }

    @Override
    public void prepareForReformat(PsiFile psiFile) {
    }
}
