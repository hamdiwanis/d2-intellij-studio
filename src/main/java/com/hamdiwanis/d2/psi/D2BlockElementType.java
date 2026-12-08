package com.hamdiwanis.d2.psi;

import com.hamdiwanis.d2.D2Language;
import com.hamdiwanis.d2.lexer.D2LexerAdapter;
import com.hamdiwanis.d2.parser.D2ParserUtil;
import com.intellij.lang.ASTNode;
import com.intellij.lang.Language;
import com.intellij.lang.PsiBuilder;
import com.intellij.lang.PsiBuilderFactory;
import com.intellij.lang.PsiBuilderUtil;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiElement;
import com.intellij.psi.impl.source.tree.LazyParseableElement;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.IReparseableElementType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The type of a {@code { ... }} map. A map is parsed only when something looks inside it, and when the text
 * inside it changes, the IDE parses that map again instead of the whole file, as long as its braces still match.
 */
public final class D2BlockElementType extends IReparseableElementType {

    private D2BlockElementType(@NotNull String name) {
        super(name, D2Language.INSTANCE);
    }

    /** Called by the generated {@code D2Types} for the {@code block} rule. */
    public static @NotNull IElementType create(@NotNull String name) {
        return new D2BlockElementType(name);
    }

    /** The unparsed piece: a node that keeps the text and asks {@link #parseContents} when its children are wanted. */
    @Override
    public @NotNull ASTNode createNode(@Nullable CharSequence text) {
        return new LazyParseableElement(this, text);
    }

    @Override
    public @Nullable ASTNode parseContents(@NotNull ASTNode chameleon) {
        PsiElement parent = chameleon.getTreeParent().getPsi();
        Project project = parent.getProject();
        PsiBuilder builder = PsiBuilderFactory.getInstance().createBuilder(project, chameleon, new D2LexerAdapter(),
                D2Language.INSTANCE, chameleon.getChars());
        D2ParserUtil.parseBlock(this, builder);
        return builder.getTreeBuilt().getFirstChildNode();
    }

    /** The new text can stand for the map by itself when it is still one {@code { ... }} with matching braces. */
    @Override
    public boolean isParsable(@Nullable ASTNode parent, @NotNull CharSequence buffer, @NotNull Language fileLanguage, @NotNull Project project) {
        return PsiBuilderUtil.hasProperBraceBalance(buffer, new D2LexerAdapter(), D2Types.LBRACE, D2Types.RBRACE);
    }
}
