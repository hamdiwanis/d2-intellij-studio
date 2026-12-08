package com.hamdiwanis.d2.psi;

import com.hamdiwanis.d2.D2Keywords;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Helpers for reading keys and declarations. What a key refers to is worked out in {@link D2Resolve}.
 */
public final class D2PsiUtil {

    private D2PsiUtil() {
    }

    /** The key's text without surrounding quotes. */
    public static @NotNull String name(@NotNull D2KeySegment segment) {
        return unquote(segment.getText());
    }

    public static @NotNull String unquote(@NotNull String text) {
        if (text.length() >= 2) {
            char first = text.charAt(0);
            char last = text.charAt(text.length() - 1);
            if (first == '"' && last == '"') {
                return text.substring(1, text.length() - 1).replace("\\\"", "\"").replace("\\\\", "\\");
            }
            if (first == '\'' && last == '\'') {
                return text.substring(1, text.length() - 1);
            }
        }
        if (text.startsWith("\"") || text.startsWith("'")) {
            return text.substring(1);
        }
        return text;
    }

    public static boolean isQuoted(@NotNull D2KeySegment segment) {
        PsiElement token = segment.getFirstChild();
        IElementType type = token == null ? null : token.getNode().getElementType();
        return type != null && D2TokenSets.QUOTED.contains(type);
    }

    /** True for an unquoted reserved word in a position where D2 treats it as a property, not a shape. */
    public static boolean isKeyword(@NotNull D2KeySegment segment) {
        if (isQuoted(segment)) {
            return false;
        }
        String name = name(segment);
        if (D2Keywords.isReserved(name)) {
            return true;
        }
        if (!D2Keywords.isStyle(name) && !D2Keywords.CONFIG.contains(name)) {
            return false;
        }
        // Style and config names are only keywords below `style` / `d2-config`.
        String owner = ownerKey(segment);
        return owner != null && (D2Keywords.isStyle(name) ? owner.equals("style") : owner.equals("d2-config"));
    }

    /** The key directly before this one: the previous segment of its path, or the key of the enclosing map. */
    public static @Nullable String ownerKey(@NotNull D2KeySegment segment) {
        D2KeySegment previous = PsiTreeUtil.getPrevSiblingOfType(segment, D2KeySegment.class);
        if (previous != null) {
            return name(previous).toLowerCase();
        }
        return enclosingKey(segment);
    }

    /** The last key of the declaration whose {@code { }} map contains {@code element}, or null at the top level. */
    public static @Nullable String enclosingKey(@NotNull PsiElement element) {
        D2Block block = PsiTreeUtil.getParentOfType(element, D2Block.class);
        if (block == null || !(block.getParent() instanceof D2Declaration declaration)) {
            return null;
        }
        return lastKey(declaration);
    }

    /** The last key segment a declaration assigns to, e.g. {@code fill} for {@code a.style.fill: red}. */
    public static @Nullable String lastKey(@NotNull D2Declaration declaration) {
        D2KeyPath path = declaration.getKeyPath();
        if (path == null && declaration.getEdgeRef() != null) {
            path = declaration.getEdgeRef().getKeyPath();
        }
        if (path == null) {
            return null;
        }
        List<D2KeySegment> segments = path.getKeySegmentList();
        return segments.isEmpty() ? null : name(segments.get(segments.size() - 1)).toLowerCase();
    }

    /**
     * The path, within its board, of the shape this key names, or null when it does not name a shape
     * (keywords, globs, board and class names, keys inside a connection's map or below {@code style}/{@code vars}/...).
     */
    public static @Nullable List<String> shapePath(@NotNull D2KeySegment segment) {
        D2Resolve.Target target = D2Resolve.rawTarget(segment);
        return target == null || target.kind() != D2Resolve.Kind.SHAPE ? null : target.path();
    }

    /** The first key in the file that names the same thing as {@code segment}; that key is its declaration. */
    public static @Nullable D2KeySegment findDeclaration(@NotNull D2KeySegment segment) {
        return D2Resolve.declaration(segment);
    }

    /** The key before the last one of a declaration: the previous segment of its path, or the key of the enclosing map. */
    public static @Nullable String parentKey(@NotNull D2Declaration declaration) {
        D2KeyPath path = declaration.getKeyPath();
        if (path == null && declaration.getEdgeRef() != null) {
            path = declaration.getEdgeRef().getKeyPath();
        }
        if (path != null) {
            List<D2KeySegment> segments = path.getKeySegmentList();
            if (segments.size() >= 2) {
                return name(segments.get(segments.size() - 2)).toLowerCase();
            }
        }
        return enclosingKey(declaration);
    }

    /** The last key segment of a declaration when D2 reads it as a keyword (a property), otherwise null. */
    public static @Nullable D2KeySegment keywordSegment(@NotNull D2Declaration declaration) {
        D2KeyPath path = declaration.getKeyPath();
        if (path == null && declaration.getEdgeRef() != null) {
            path = declaration.getEdgeRef().getKeyPath();
        }
        if (path == null || path.getKeySegmentList().isEmpty() || isInside(declaration, "vars")) {
            return null;
        }
        List<D2KeySegment> segments = path.getKeySegmentList();
        D2KeySegment last = segments.get(segments.size() - 1);
        return isKeyword(last) ? last : null;
    }

    /** True when {@code element} is somewhere below a declaration whose key is {@code key}, e.g. inside {@code vars}. */
    public static boolean isInside(@NotNull PsiElement element, @NotNull String key) {
        for (D2Declaration parent = PsiTreeUtil.getParentOfType(element, D2Declaration.class); parent != null;
             parent = PsiTreeUtil.getParentOfType(parent, D2Declaration.class)) {
            D2KeyPath path = parent.getKeyPath();
            if (path != null && !path.getKeySegmentList().isEmpty() && key.equals(name(path.getKeySegmentList().get(0)))) {
                return true;
            }
        }
        return false;
    }

    /** The entries of the top-level maps called {@code section} ({@code classes} or {@code vars}), in order. */
    public static @NotNull List<D2Declaration> sectionEntries(@NotNull PsiFile file, @NotNull String section) {
        List<D2Declaration> entries = new ArrayList<>();
        for (D2Declaration declaration : PsiTreeUtil.getChildrenOfTypeAsList(file, D2Declaration.class)) {
            D2Block block = declaration.getBlock();
            D2KeyPath path = declaration.getKeyPath();
            if (block == null || path == null || path.getKeySegmentList().size() != 1 || !section.equals(lastKey(declaration))) {
                continue;
            }
            for (D2Declaration entry : PsiTreeUtil.getChildrenOfTypeAsList(block, D2Declaration.class)) {
                if (entry.getKeyPath() != null && !entry.getKeyPath().getKeySegmentList().isEmpty()) {
                    entries.add(entry);
                }
            }
        }
        return entries;
    }

    /** The name an entry of {@code classes} or {@code vars} defines: the first key of its path. */
    public static @NotNull String entryName(@NotNull D2Declaration entry) {
        D2KeyPath path = entry.getKeyPath();
        return path == null || path.getKeySegmentList().isEmpty() ? "" : name(path.getKeySegmentList().get(0));
    }

    /** True when the file pulls in other files, so names may be defined or used outside it. */
    public static boolean hasImports(@NotNull PsiFile file) {
        return PsiTreeUtil.findChildOfType(file, D2ImportExpr.class) != null;
    }
}
