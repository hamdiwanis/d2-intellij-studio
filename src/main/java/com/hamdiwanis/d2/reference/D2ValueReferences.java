package com.hamdiwanis.d2.reference;

import com.hamdiwanis.d2.D2Keywords;
import com.hamdiwanis.d2.psi.D2Array;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.hamdiwanis.d2.psi.D2Resolve;
import com.hamdiwanis.d2.psi.D2Types;
import com.hamdiwanis.d2.psi.D2Value;
import com.intellij.lang.ASTNode;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiReference;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.TokenSet;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The names a value refers to:
 * <ul>
 *   <li>{@code ${a.b}} anywhere except in single quotes: the variable {@code a} and its entry {@code b};</li>
 *   <li>{@code class: x} and {@code class: [x; y]}: entries of {@code classes};</li>
 *   <li>{@code link: layers.x}: a board, relative to the board the link is written in
 *       ({@code _} is the parent board, {@code root} the top one);</li>
 *   <li>{@code near: a.b}: a shape, by its full path within the board.</li>
 * </ul>
 */
public final class D2ValueReferences {

    private static final Pattern SUBSTITUTION = Pattern.compile("\\$\\{([^}\\n]*)}");
    private static final TokenSet SUBSTITUTED = TokenSet.create(D2Types.UNQUOTED_VALUE, D2Types.STRING, D2Types.SUBSTITUTION, D2Types.BLOCK_STRING);
    private static final TokenSet NAMES = TokenSet.create(D2Types.UNQUOTED_VALUE, D2Types.STRING, D2Types.SINGLE_STRING);
    private static final Set<String> NEAR_OWNERS = Set.of("label", "icon", "tooltip");

    private D2ValueReferences() {
    }

    /** A piece of a dotted path and where it is, relative to the host element. */
    private record Piece(String name, TextRange range) {
    }

    /** @param host a {@link D2Value} or a spread */
    public static PsiReference @NotNull [] of(@NotNull PsiElement host) {
        PsiElement leaf;
        if (host instanceof D2Value) {
            leaf = host.getFirstChild();
        } else {
            ASTNode node = host.getNode().findChildByType(D2Types.SUBSTITUTION);
            leaf = node == null ? null : node.getPsi();
        }
        if (leaf == null || leaf.getFirstChild() != null) {
            return PsiReference.EMPTY_ARRAY;
        }
        IElementType type = leaf.getNode().getElementType();
        String text = leaf.getText();
        int base = leaf.getStartOffsetInParent();
        List<PsiReference> result = new ArrayList<>();
        if (text.contains("${")) {
            if (SUBSTITUTED.contains(type)) {
                variables(host, text, base, result);
            }
        } else if (host instanceof D2Value value && NAMES.contains(type)) {
            keywordValue(value, text, base, type != D2Types.UNQUOTED_VALUE, result);
        }
        return result.toArray(PsiReference.EMPTY_ARRAY);
    }

    /**
     * A {@code ${a.b}} written in a value.
     *
     * @param path        the variable path, e.g. {@code [a, b]}
     * @param startOffset the offset of the {@code $}, relative to the host element
     * @param endOffset   the offset just after the closing brace, relative to the host element
     */
    public record Substitution(@NotNull List<String> path, int startOffset, int endOffset) {
    }

    /** The {@code ${...}} in a {@link D2Value}, in order; none in single quotes, where D2 does not substitute. */
    public static @NotNull List<Substitution> substitutions(@NotNull D2Value host) {
        PsiElement leaf = host.getFirstChild();
        List<Substitution> result = new ArrayList<>();
        if (leaf == null || leaf.getFirstChild() != null || !SUBSTITUTED.contains(leaf.getNode().getElementType())) {
            return result;
        }
        Matcher matcher = SUBSTITUTION.matcher(leaf.getText());
        while (matcher.find()) {
            List<String> path = new ArrayList<>();
            for (Piece piece : split(matcher.group(1), 0)) {
                path.add(piece.name());
            }
            if (!path.isEmpty()) {
                result.add(new Substitution(path, leaf.getStartOffsetInParent() + matcher.start(),
                        leaf.getStartOffsetInParent() + matcher.end()));
            }
        }
        return result;
    }

    private static void variables(PsiElement host, String text, int base, List<PsiReference> result) {
        Matcher matcher = SUBSTITUTION.matcher(text);
        while (matcher.find()) {
            List<String> path = new ArrayList<>();
            for (Piece piece : split(matcher.group(1), base + matcher.start(1))) {
                path.add(piece.name());
                List<String> current = List.copyOf(path);
                result.add(new D2NameReference(host, piece.range(), index -> index.findVar(host, current)));
            }
        }
    }

    private static void keywordValue(D2Value value, String text, int base, boolean quoted, List<PsiReference> result) {
        D2Declaration declaration = owner(value);
        if (declaration == null || D2PsiUtil.keywordSegment(declaration) == null) {
            return;
        }
        String key = D2PsiUtil.lastKey(declaration);
        if (key == null) {
            return;
        }
        boolean direct = value.getParent() == declaration;
        int start = 0;
        int end = text.length();
        if (quoted) {
            start = 1;
            if (end >= 2 && text.charAt(end - 1) == text.charAt(0)) {
                end--;
            }
        }
        if (end <= start) {
            return;
        }
        String content = text.substring(start, end);
        switch (key) {
            case "class" -> {
                String name = content.trim();
                if (!name.isEmpty()) {
                    int lead = content.indexOf(name);
                    TextRange range = TextRange.from(base + start + lead, name.length());
                    result.add(new D2NameReference(value, range, index -> index.findClass(name)));
                }
            }
            case "near" -> {
                String parent = D2PsiUtil.parentKey(declaration);
                if (direct && !NEAR_OWNERS.contains(String.valueOf(parent))
                        && !D2Keywords.valuesFor("near", parent).contains(content.trim().toLowerCase())) {
                    List<String> board = D2Resolve.boardOf(value);
                    List<String> path = new ArrayList<>();
                    for (Piece piece : split(content, base + start)) {
                        path.add(piece.name());
                        List<String> current = List.copyOf(path);
                        result.add(new D2NameReference(value, piece.range(), index -> index.findShape(board, current)));
                    }
                }
            }
            case "link" -> {
                if (direct) {
                    boards(value, split(content, base + start), result);
                }
            }
            default -> {
            }
        }
    }

    private static void boards(D2Value value, List<Piece> pieces, List<PsiReference> result) {
        if (pieces.isEmpty()) {
            return;
        }
        List<String> board = new ArrayList<>(D2Resolve.boardOf(value));
        int i = 0;
        if (pieces.get(0).name().equals("root")) {
            board.clear();
            i = 1;
        }
        while (i < pieces.size()) {
            String name = pieces.get(i).name();
            if (name.equals("_") && board.size() >= 2) {
                board.remove(board.size() - 1);
                board.remove(board.size() - 1);
                i++;
            } else if (D2Resolve.BOARD_KEYS.contains(name) && i + 1 < pieces.size()) {
                Piece target = pieces.get(i + 1);
                board.add(name);
                board.add(target.name());
                List<String> current = List.copyOf(board);
                result.add(new D2NameReference(value, target.range(), index -> index.findBoard(current)));
                i += 2;
            } else {
                break; // a URL or a file path
            }
        }
    }

    /** The declaration a value belongs to, directly or as an item of its array. */
    private static @Nullable D2Declaration owner(D2Value value) {
        PsiElement parent = value.getParent();
        if (parent instanceof D2Array && parent.getParent() instanceof D2Value outer) {
            parent = outer.getParent();
        }
        return parent instanceof D2Declaration declaration ? declaration : null;
    }

    /** Splits {@code a.b.c} at the dots; stops at the first empty piece. */
    private static List<Piece> split(String content, int offset) {
        List<Piece> pieces = new ArrayList<>();
        int from = 0;
        while (from <= content.length()) {
            int dot = content.indexOf('.', from);
            int to = dot < 0 ? content.length() : dot;
            String raw = content.substring(from, to);
            String name = raw.trim();
            if (name.isEmpty()) {
                break;
            }
            pieces.add(new Piece(name, TextRange.from(offset + from + raw.indexOf(name), name.length())));
            if (dot < 0) {
                break;
            }
            from = dot + 1;
        }
        return pieces;
    }
}
