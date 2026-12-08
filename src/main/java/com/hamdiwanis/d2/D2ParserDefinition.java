package com.hamdiwanis.d2;

import com.hamdiwanis.d2.lexer.D2LexerAdapter;
import com.hamdiwanis.d2.parser.D2Parser;
import com.hamdiwanis.d2.psi.D2File;
import com.hamdiwanis.d2.psi.D2TokenSets;
import com.hamdiwanis.d2.psi.D2Types;
import com.intellij.lang.ASTNode;
import com.intellij.lang.ParserDefinition;
import com.intellij.lang.PsiParser;
import com.intellij.lexer.Lexer;
import com.intellij.openapi.project.Project;
import com.intellij.psi.FileViewProvider;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.tree.IFileElementType;
import com.intellij.psi.tree.TokenSet;
import org.jetbrains.annotations.NotNull;

final class D2ParserDefinition implements ParserDefinition {

    public static final IFileElementType FILE = new IFileElementType(D2Language.INSTANCE);

    @NotNull
    @Override
    public Lexer createLexer(Project project) {
        return new D2LexerAdapter();
    }

    @NotNull
    @Override
    public TokenSet getCommentTokens() {
        return D2TokenSets.COMMENTS;
    }

    @NotNull
    @Override
    public TokenSet getStringLiteralElements() {
        return D2TokenSets.STRINGS;
    }

    @NotNull
    @Override
    public PsiParser createParser(final Project project) {
        return new D2Parser();
    }

    @NotNull
    @Override
    public IFileElementType getFileNodeType() {
        return FILE;
    }

    @NotNull
    @Override
    public PsiFile createFile(@NotNull FileViewProvider viewProvider) {
        return new D2File(viewProvider);
    }

    @NotNull
    @Override
    public PsiElement createElement(ASTNode node) {
        return D2Types.Factory.createElement(node);
    }
}
