package com.hamdiwanis.d2.documentation;

import com.hamdiwanis.d2.D2Keywords;
import com.hamdiwanis.d2.psi.D2Block;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2KeyPath;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.hamdiwanis.d2.psi.D2Resolve;
import com.hamdiwanis.d2.psi.D2Value;
import com.intellij.psi.PsiElement;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reads what the file says about a shape, class or variable: its label, its properties, its value. */
public final class D2Describe {

    /** The properties worth showing for a shape, in the order they are shown. */
    private static final List<String> SHOWN = List.of("label", "shape", "class", "icon", "link", "tooltip", "near");
    private static final int MAX = 80;

    private D2Describe() {
    }

    /**
     * The properties set on a shape anywhere it is mentioned; a later assignment replaces an earlier one.
     * The label is under {@code label}, whether written as {@code a: Label} or {@code a.label: Label}.
     */
    public static @NotNull Map<String, String> properties(@NotNull List<D2KeySegment> mentions) {
        Map<String, String> found = new LinkedHashMap<>();
        for (D2KeySegment mention : mentions) {
            if (!(mention.getParent() instanceof D2KeyPath path) || !(path.getParent() instanceof D2Declaration declaration)) {
                continue; // the end of a connection: a label there belongs to the connection
            }
            List<D2KeySegment> segments = path.getKeySegmentList();
            int index = segments.indexOf(mention);
            if (index == segments.size() - 1) {
                String label = scalar(declaration.getValue());
                if (label != null) {
                    found.put("label", label);
                }
                D2Block block = declaration.getBlock();
                if (block != null) {
                    for (D2Declaration child : PsiTreeUtil.getChildrenOfTypeAsList(block, D2Declaration.class)) {
                        D2KeyPath key = child.getKeyPath();
                        if (key != null && key.getKeySegmentList().size() == 1) {
                            property(key.getKeySegmentList().get(0), child, found);
                        }
                    }
                }
            } else if (index == segments.size() - 2) {
                property(segments.get(index + 1), declaration, found);
            }
        }
        Map<String, String> ordered = new LinkedHashMap<>();
        for (String key : SHOWN) {
            if (found.containsKey(key)) {
                ordered.put(key, found.get(key));
            }
        }
        return ordered;
    }

    private static void property(D2KeySegment key, D2Declaration declaration, Map<String, String> found) {
        String name = D2PsiUtil.name(key).toLowerCase();
        if (D2PsiUtil.isQuoted(key) || !SHOWN.contains(name)) {
            return;
        }
        D2Value value = declaration.getValue();
        String text = value != null && value.getArray() != null ? compact(value.getText()) : scalar(value);
        if (text != null) {
            found.put(name, text);
        }
    }

    /** What a variable is set to by the last assignment among {@code mentions}; null when it holds a map. */
    public static @Nullable String variableValue(@NotNull List<D2KeySegment> mentions) {
        String result = null;
        for (D2KeySegment mention : mentions) {
            D2Declaration declaration = assigned(mention);
            if (declaration != null && declaration.getValue() != null) {
                String text = declaration.getValue().getArray() != null ? compact(declaration.getValue().getText())
                        : scalar(declaration.getValue());
                if (text != null) {
                    result = text;
                }
            }
        }
        return result;
    }

    /** The keys directly inside the map a class or variable is defined with. */
    public static @NotNull List<String> entries(@NotNull List<D2KeySegment> mentions) {
        List<String> entries = new ArrayList<>();
        for (D2KeySegment mention : mentions) {
            D2Declaration declaration = assigned(mention);
            D2Block block = declaration == null ? null : declaration.getBlock();
            if (block == null) {
                continue;
            }
            for (D2Declaration child : PsiTreeUtil.getChildrenOfTypeAsList(block, D2Declaration.class)) {
                String text = compact(child.getText());
                if (text != null && !entries.contains(text)) {
                    entries.add(text);
                }
            }
        }
        return entries;
    }

    /** The declaration that assigns to exactly this key (it is the last key of its path). */
    private static @Nullable D2Declaration assigned(D2KeySegment mention) {
        if (!(mention.getParent() instanceof D2KeyPath path) || !(path.getParent() instanceof D2Declaration declaration)) {
            return null;
        }
        List<D2KeySegment> segments = path.getKeySegmentList();
        return segments.get(segments.size() - 1) == mention ? declaration : null;
    }

    /** A one-line value as the user would read it: no quotes, shortened. Null for maps, arrays, imports and blocks of text. */
    public static @Nullable String scalar(@Nullable D2Value value) {
        if (value == null || value.getArray() != null || value.getImportExpr() != null) {
            return null;
        }
        String text = value.getText();
        if (text.startsWith("|") || text.contains("\n")) {
            return null;
        }
        text = D2PsiUtil.unquote(text).trim();
        return text.isEmpty() ? null : shorten(text);
    }

    private static @Nullable String compact(String text) {
        String oneLine = text.replaceAll("\\s+", " ").trim();
        return oneLine.isEmpty() ? null : shorten(oneLine);
    }

    private static String shorten(String text) {
        return text.length() > MAX ? text.substring(0, MAX - 1) + "…" : text;
    }

    /** The mentions of whatever {@code segment} names, as seen from the file {@code context} is in. */
    public static @NotNull List<D2KeySegment> mentions(@NotNull D2KeySegment segment, @Nullable PsiElement context) {
        // Seen from an importing file the shape may sit under another key and have more mentions.
        if (context != null && context.getContainingFile() != null) {
            D2Resolve.Index index = D2Resolve.index(context.getContainingFile());
            D2Resolve.Target target = index.target(segment);
            List<D2KeySegment> list = target == null ? null : index.mentions().get(target);
            if (list != null) {
                return list;
            }
        }
        D2Resolve.Index index = D2Resolve.index(segment.getContainingFile());
        D2Resolve.Target target = index.target(segment);
        List<D2KeySegment> list = target == null ? null : index.mentions().get(target);
        return list == null ? List.of(segment) : list;
    }

    /** True for the numeric style properties that have a fixed range. */
    public static double @Nullable [] range(@NotNull D2Declaration declaration) {
        D2KeySegment key = D2PsiUtil.keywordSegment(declaration);
        if (key == null || !"style".equals(D2PsiUtil.ownerKey(key))) {
            return null;
        }
        return D2Keywords.RANGES.get(D2PsiUtil.name(key).toLowerCase());
    }
}
