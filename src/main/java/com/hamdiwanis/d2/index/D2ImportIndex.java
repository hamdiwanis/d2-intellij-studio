package com.hamdiwanis.d2.index;

import com.hamdiwanis.d2.D2FileType;
import com.hamdiwanis.d2.lexer.D2LexerAdapter;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.hamdiwanis.d2.psi.D2Types;
import com.intellij.lexer.Lexer;
import com.intellij.psi.TokenType;
import com.intellij.psi.tree.IElementType;
import com.intellij.util.indexing.DataIndexer;
import com.intellij.util.indexing.DefaultFileTypeSpecificInputFilter;
import com.intellij.util.indexing.FileBasedIndex;
import com.intellij.util.indexing.FileContent;
import com.intellij.util.indexing.ID;
import com.intellij.util.indexing.ScalarIndexExtension;
import com.intellij.util.io.EnumeratorStringDescriptor;
import com.intellij.util.io.KeyDescriptor;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Which D2 files import a file of a given name: the key is the imported file's name without directory and
 * extension, in lower case. {@code @lib.key} is listed under both {@code lib.key} and {@code lib}, because
 * only looking at the disk tells which part is the file.
 */
public final class D2ImportIndex extends ScalarIndexExtension<String> {

    public static final ID<String, Void> NAME = ID.create("com.hamdiwanis.d2.imports");

    public static @NotNull String key(@NotNull String fileNameWithoutExtension) {
        return fileNameWithoutExtension.toLowerCase(Locale.ROOT);
    }

    @Override
    public @NotNull ID<String, Void> getName() {
        return NAME;
    }

    @Override
    public @NotNull DataIndexer<String, Void, FileContent> getIndexer() {
        return content -> {
            Map<String, Void> keys = new HashMap<>();
            Lexer lexer = new D2LexerAdapter();
            lexer.start(content.getContentAsText());
            boolean afterAt = false;
            for (IElementType type = lexer.getTokenType(); type != null; lexer.advance(), type = lexer.getTokenType()) {
                if (type == D2Types.AT) {
                    afterAt = true;
                } else if (type != TokenType.WHITE_SPACE) {
                    if (afterAt && (type == D2Types.UNQUOTED_VALUE || type == D2Types.STRING || type == D2Types.SINGLE_STRING)) {
                        String path = D2PsiUtil.unquote(lexer.getTokenText());
                        String name = path.substring(path.lastIndexOf('/') + 1);
                        if (name.endsWith(".d2")) {
                            keys.put(key(name.substring(0, name.length() - 3)), null);
                        }
                        for (int end = name.length(); end > 0; end = name.lastIndexOf('.', end - 1)) {
                            keys.put(key(name.substring(0, end)), null);
                        }
                    }
                    afterAt = false;
                }
            }
            return keys;
        };
    }

    @Override
    public @NotNull KeyDescriptor<String> getKeyDescriptor() {
        return EnumeratorStringDescriptor.INSTANCE;
    }

    @Override
    public int getVersion() {
        return 1;
    }

    @Override
    public @NotNull FileBasedIndex.InputFilter getInputFilter() {
        return new DefaultFileTypeSpecificInputFilter(D2FileType.INSTANCE);
    }

    @Override
    public boolean dependsOnFileContent() {
        return true;
    }
}
