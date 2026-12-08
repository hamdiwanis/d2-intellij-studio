package com.hamdiwanis.d2.psi.impl;

import com.hamdiwanis.d2.psi.D2ElementFactory;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2Imports;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.hamdiwanis.d2.psi.D2Resolve;
import com.hamdiwanis.d2.reference.D2KeyReference;
import com.intellij.extapi.psi.ASTWrapperPsiElement;
import com.intellij.icons.AllIcons;
import com.intellij.lang.ASTNode;
import com.intellij.navigation.ItemPresentation;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiNameIdentifierOwner;
import com.intellij.psi.PsiReference;
import com.intellij.psi.search.LocalSearchScope;
import com.intellij.psi.search.SearchScope;
import com.intellij.util.IncorrectOperationException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.Icon;
import java.util.ArrayList;
import java.util.List;

/**
 * One key of a key path. The first key in a file that names a shape, board, class or variable is its
 * declaration; every later key naming the same thing is a reference to it.
 */
public abstract class D2KeySegmentMixin extends ASTWrapperPsiElement implements PsiNameIdentifierOwner {

    protected D2KeySegmentMixin(@NotNull ASTNode node) {
        super(node);
    }

    private D2KeySegment self() {
        return (D2KeySegment) this;
    }

    @Override
    public String getName() {
        return D2PsiUtil.name(self());
    }

    @Override
    public PsiElement setName(@NotNull String name) throws IncorrectOperationException {
        PsiElement token = getFirstChild();
        if (token != null) {
            token.replace(D2ElementFactory.createKeyToken(getProject(), name));
        }
        return this;
    }

    /** Only the declaring key has a name identifier, so that the others navigate through their reference. */
    @Override
    public @Nullable PsiElement getNameIdentifier() {
        return D2PsiUtil.findDeclaration(self()) == this ? getFirstChild() : null;
    }

    @Override
    public PsiReference getReference() {
        D2KeySegment declaration = D2PsiUtil.findDeclaration(self());
        return declaration == null || declaration == this ? null : new D2KeyReference(self());
    }

    @Override
    public @NotNull SearchScope getUseScope() {
        // This file and the files that import it: those are the only places that can name what is declared here.
        PsiFile file = getContainingFile();
        List<PsiElement> files = new ArrayList<>();
        files.add(file);
        files.addAll(D2Imports.importers(file));
        return new LocalSearchScope(files.toArray(PsiElement.EMPTY_ARRAY));
    }

    @Override
    public ItemPresentation getPresentation() {
        return new ItemPresentation() {
            @Override
            public String getPresentableText() {
                return getName();
            }

            @Override
            public String getLocationString() {
                D2Resolve.Target target = D2Resolve.target(self());
                String file = getContainingFile().getName();
                if (target == null || target.path().size() < 2) {
                    return file;
                }
                List<String> container = target.path().subList(0, target.path().size() - 1);
                return "in " + String.join(".", container) + ", " + file;
            }

            @Override
            public Icon getIcon(boolean unused) {
                D2Resolve.Target target = D2Resolve.target(self());
                if (target == null) {
                    return AllIcons.Nodes.Class;
                }
                return switch (target.kind()) {
                    case SHAPE -> AllIcons.Nodes.Class;
                    case BOARD -> AllIcons.Nodes.Package;
                    case CLASS -> AllIcons.Nodes.Tag;
                    case VAR -> AllIcons.Nodes.Variable;
                };
            }
        };
    }
}
