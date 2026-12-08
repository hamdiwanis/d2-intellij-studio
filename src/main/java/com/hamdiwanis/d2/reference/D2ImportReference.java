package com.hamdiwanis.d2.reference;

import com.hamdiwanis.d2.psi.D2ElementFactory;
import com.hamdiwanis.d2.psi.D2ImportPath;
import com.hamdiwanis.d2.psi.D2Imports;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.intellij.openapi.util.TextRange;
import com.intellij.openapi.vfs.VfsUtilCore;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFileSystemItem;
import com.intellij.psi.PsiReferenceBase;
import com.intellij.util.IncorrectOperationException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Resolves {@code @path/to/file} relative to the importing file. The {@code .d2} extension is optional, and
 * in {@code @file.key} only {@code file} is the reference.
 */
public final class D2ImportReference extends PsiReferenceBase<D2ImportPath> {

    public D2ImportReference(@NotNull D2ImportPath element) {
        super(element, rangeOf(element), true);
    }

    private static boolean isQuoted(D2ImportPath element) {
        String text = element.getText();
        return text.startsWith("\"") || text.startsWith("'");
    }

    private static TextRange rangeOf(D2ImportPath element) {
        int start = isQuoted(element) ? 1 : 0;
        D2Imports.Resolved resolved = D2Imports.resolve(element);
        int length = resolved != null ? resolved.pathLength() : D2PsiUtil.unquote(element.getText()).length();
        return TextRange.from(start, Math.min(length, element.getTextLength() - start));
    }

    @Override
    public @Nullable PsiElement resolve() {
        D2Imports.Resolved resolved = D2Imports.resolve(getElement());
        return resolved == null ? null : resolved.file();
    }

    /** Writes a new path, keeping the quotes. {@code keys} is the {@code .key} suffix of a partial import, or empty. */
    private PsiElement write(String filePath, String keys) {
        D2ImportPath element = getElement();
        String newPath = filePath + keys;
        element.getFirstChild().replace(D2ElementFactory.createValueToken(element.getProject(),
                isQuoted(element) ? '"' + newPath + '"' : newPath));
        return element;
    }

    private String path() {
        return D2PsiUtil.unquote(getElement().getText());
    }

    private static String withoutExtension(String name, boolean keep) {
        return keep || !name.endsWith(".d2") ? name : name.substring(0, name.length() - ".d2".length());
    }

    @Override
    public PsiElement handleElementRename(@NotNull String newElementName) throws IncorrectOperationException {
        String path = path();
        D2Imports.Resolved resolved = D2Imports.resolve(getElement());
        String old = resolved == null ? path : path.substring(0, resolved.pathLength());
        int slash = old.lastIndexOf('/');
        return write((slash < 0 ? "" : old.substring(0, slash + 1)) + withoutExtension(newElementName, old.endsWith(".d2")),
                path.substring(old.length()));
    }

    /** Called when the imported file is moved: writes the path to its new place. */
    @Override
    public PsiElement bindToElement(@NotNull PsiElement element) throws IncorrectOperationException {
        VirtualFile target = element instanceof PsiFileSystemItem item ? item.getVirtualFile() : null;
        VirtualFile source = getElement().getContainingFile().getOriginalFile().getVirtualFile();
        VirtualFile dir = source == null ? null : source.getParent();
        if (target == null || dir == null) {
            return getElement();
        }
        // The file has already moved, so the old path no longer resolves: tell the file name from
        // a ".key" suffix by the name of the file itself.
        String path = path();
        String last = path.substring(path.lastIndexOf('/') + 1);
        boolean extension = false;
        String keys = "";
        if (last.equals(target.getName())) {
            extension = true;
        } else if (last.startsWith(target.getName() + ".")) {
            extension = true;
            keys = last.substring(target.getName().length());
        } else if (last.startsWith(target.getNameWithoutExtension() + ".")) {
            keys = last.substring(target.getNameWithoutExtension().length());
        }
        String relative = path.startsWith("/") ? target.getPath() : VfsUtilCore.findRelativePath(dir, target, '/');
        if (relative == null) {
            return getElement();
        }
        return write(withoutExtension(relative, extension), keys);
    }
}
