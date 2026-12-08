package com.hamdiwanis.d2.index;

import com.hamdiwanis.d2.D2FileType;
import com.hamdiwanis.d2.lexer.D2LexerAdapter;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.hamdiwanis.d2.psi.D2Types;
import com.intellij.lexer.Lexer;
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
import java.util.Map;

/**
 * The names written in each D2 file, for Go to Symbol. It lists every key and quoted string, which is more
 * than the declarations; {@link com.hamdiwanis.d2.reference.D2SymbolContributor} keeps only those.
 */
public final class D2SymbolIndex extends ScalarIndexExtension<String> {

    public static final ID<String, Void> NAME = ID.create("com.hamdiwanis.d2.symbols");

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
            for (IElementType type = lexer.getTokenType(); type != null; lexer.advance(), type = lexer.getTokenType()) {
                if (type == D2Types.KEY || type == D2Types.STRING || type == D2Types.SINGLE_STRING) {
                    String name = D2PsiUtil.unquote(lexer.getTokenText());
                    if (!name.isEmpty() && name.length() <= 200) {
                        keys.put(name, null);
                    }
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
