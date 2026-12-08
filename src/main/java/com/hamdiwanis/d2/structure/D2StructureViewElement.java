package com.hamdiwanis.d2.structure;

import com.hamdiwanis.d2.psi.D2Block;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2KeyPath;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.hamdiwanis.d2.psi.D2Value;
import com.intellij.icons.AllIcons;
import com.intellij.ide.projectView.PresentationData;
import com.intellij.ide.structureView.StructureViewTreeElement;
import com.intellij.ide.util.treeView.smartTree.TreeElement;
import com.intellij.navigation.ItemPresentation;
import com.intellij.navigation.NavigationItem;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;

import javax.swing.Icon;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** A node of the structure view: the file, a shape (with the shapes inside it), a connection or a section. */
final class D2StructureViewElement implements StructureViewTreeElement {

    /** Keywords that open a section worth showing; other properties (shape, style, ...) are left out. */
    private static final Set<String> SECTIONS = Set.of("vars", "classes", "layers", "scenarios", "steps");

    private final PsiElement element;

    D2StructureViewElement(@NotNull PsiElement element) {
        this.element = element;
    }

    @Override
    public Object getValue() {
        return element;
    }

    @Override
    public void navigate(boolean requestFocus) {
        if (element instanceof NavigationItem item) {
            item.navigate(requestFocus);
        }
    }

    @Override
    public boolean canNavigate() {
        return element instanceof NavigationItem item && item.canNavigate();
    }

    @Override
    public boolean canNavigateToSource() {
        return element instanceof NavigationItem item && item.canNavigateToSource();
    }

    @Override
    public @NotNull ItemPresentation getPresentation() {
        if (element instanceof PsiFile file) {
            return new PresentationData(file.getName(), null, file.getIcon(0), null);
        }
        D2Declaration declaration = (D2Declaration) element;
        return new PresentationData(subject(declaration), label(declaration), icon(declaration), null);
    }

    @Override
    public TreeElement @NotNull [] getChildren() {
        PsiElement parent = element instanceof D2Declaration declaration ? declaration.getBlock() : element;
        if (parent == null) {
            return EMPTY_ARRAY;
        }
        List<TreeElement> children = new ArrayList<>();
        for (D2Declaration child : PsiTreeUtil.getChildrenOfTypeAsList(parent, D2Declaration.class)) {
            if (isShown(child)) {
                children.add(new D2StructureViewElement(child));
            }
        }
        return children.toArray(EMPTY_ARRAY);
    }

    private static boolean isShown(D2Declaration declaration) {
        if (declaration.getConnection() != null) {
            return true;
        }
        D2KeyPath path = declaration.getKeyPath();
        if (path == null || path.getKeySegmentList().isEmpty()) {
            return false;
        }
        List<D2KeySegment> segments = path.getKeySegmentList();
        D2KeySegment last = segments.get(segments.size() - 1);
        return !D2PsiUtil.isKeyword(last) || (segments.size() == 1 && SECTIONS.contains(D2PsiUtil.name(last)));
    }

    private static String subject(D2Declaration declaration) {
        PsiElement subject = declaration.getConnection() != null ? declaration.getConnection() : declaration.getKeyPath();
        return subject == null ? "" : subject.getText().replaceAll("\\s+", " ");
    }

    /** The shape's or connection's label, when it is a short single-line value. */
    private static String label(D2Declaration declaration) {
        D2Value value = declaration.getValue();
        if (value == null || value.getArray() != null || value.getImportExpr() != null) {
            return null;
        }
        String text = D2PsiUtil.unquote(value.getText());
        if (text.contains("\n") || text.startsWith("|")) {
            return null;
        }
        return text.length() > 40 ? text.substring(0, 40) + "..." : text;
    }

    private static Icon icon(D2Declaration declaration) {
        if (declaration.getConnection() != null) {
            return AllIcons.General.ArrowRight;
        }
        D2Block block = declaration.getBlock();
        if (SECTIONS.contains(String.valueOf(D2PsiUtil.lastKey(declaration)))) {
            return AllIcons.Nodes.Tag;
        }
        if (block != null) {
            for (D2Declaration child : PsiTreeUtil.getChildrenOfTypeAsList(block, D2Declaration.class)) {
                if (isShown(child)) {
                    return AllIcons.Nodes.Package;
                }
            }
        }
        return AllIcons.Nodes.Class;
    }
}
