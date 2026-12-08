package com.hamdiwanis.d2.editing;

import com.intellij.lang.Commenter;
import org.jetbrains.annotations.Nullable;

public final class D2Commenter implements Commenter {
    private static final String BLOCK = "\"\"\"";

    @Nullable
    @Override
    public String getLineCommentPrefix() {
        return "# ";
    }

    @Nullable
    @Override
    public String getBlockCommentPrefix() {
        return BLOCK;
    }

    @Nullable
    @Override
    public String getBlockCommentSuffix() {
        return BLOCK;
    }

    @Nullable
    @Override
    public String getCommentedBlockCommentPrefix() {
        return null;
    }

    @Nullable
    @Override
    public String getCommentedBlockCommentSuffix() {
        return null;
    }
}
