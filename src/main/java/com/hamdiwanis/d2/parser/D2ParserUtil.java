package com.hamdiwanis.d2.parser;

import com.hamdiwanis.d2.psi.D2Types;
import com.intellij.lang.PsiBuilder;
import com.intellij.lang.PsiBuilderUtil;
import com.intellij.lang.parser.GeneratedParserUtilBase;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;

/** Hand-written parts of the D2 parser, called from the grammar. */
public final class D2ParserUtil extends GeneratedParserUtilBase {

    private D2ParserUtil() {
    }

    /**
     * Takes a whole {@code { ... }} as one unparsed piece when its braces match. Returns false, having
     * consumed nothing, when they do not; the grammar then parses the map the ordinary way.
     */
    public static boolean lazyBlock(@NotNull PsiBuilder builder, int level) {
        if (builder.getTokenType() != D2Types.LBRACE) {
            return false;
        }
        return PsiBuilderUtil.parseBlockLazy(builder, D2Types.LBRACE, D2Types.RBRACE, D2Types.BLOCK) != null;
    }

    /** Parses the text of one map, braces included, into the children of a node of type {@code block}. */
    public static void parseBlock(@NotNull IElementType block, @NotNull PsiBuilder builder) {
        PsiBuilder adapted = adapt_builder_(block, builder, new D2Parser(), null);
        PsiBuilder.Marker marker = enter_section_(adapted, 0, _NONE_, null);
        boolean result = D2Parser.block_inner(adapted, 1);
        // Whatever the rule left over stays in this map, marked as an error.
        exit_section_(adapted, 0, marker, block, result, true, TRUE_CONDITION);
    }
}
