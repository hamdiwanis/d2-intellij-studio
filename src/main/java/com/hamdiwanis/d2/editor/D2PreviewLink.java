package com.hamdiwanis.d2.editor;

import com.hamdiwanis.d2.psi.D2Connection;
import com.hamdiwanis.d2.psi.D2Connector;
import com.hamdiwanis.d2.psi.D2EdgeRef;
import com.hamdiwanis.d2.psi.D2KeyPath;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2Resolve;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ties the text to the rendered diagram. d2 marks every shape and connection in the SVG with its ID within
 * the board, such as {@code x.a} or {@code x.(a -> b)[0]}; this turns a caret position into such an ID and
 * such an ID back into the place in the text. Call under a read action.
 */
public final class D2PreviewLink {

    /**
     * @param board the board the caret is in, as {@code [kind, name, kind, name, ...]}; empty for the root board
     * @param id    the ID of the shape at the caret, or null when the caret is not in a shape
     */
    public record Place(@NotNull List<String> board, @Nullable String id) {
    }

    private static final Pattern EDGE = Pattern.compile("^(?:(.*)\\.)?\\((.*?)\\s(<->|->|<-|--)\\s(.*)\\)\\[(\\d+)]$");

    private D2PreviewLink() {
    }

    /** What d2's {@code --target} takes for a board: {@code layers.x.steps.y}, and nothing for the root board. */
    public static @NotNull String target(@NotNull List<String> board) {
        return id(board);
    }

    /** The boards of the file in the order they are written, without the root board. */
    public static @NotNull List<List<String>> boards(@NotNull PsiFile file) {
        return D2Resolve.index(file).boards();
    }

    /** A path as d2 writes it: joined with dots, a name that has a dot of its own in quotes. */
    public static @NotNull String id(@NotNull List<String> path) {
        StringBuilder id = new StringBuilder();
        for (String name : path) {
            if (!id.isEmpty()) {
                id.append('.');
            }
            id.append(name.contains(".") ? '"' + name + '"' : name);
        }
        return id.toString();
    }

    /** The reverse of {@link #id}. */
    public static @NotNull List<String> path(@NotNull String id) {
        List<String> path = new ArrayList<>();
        StringBuilder name = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < id.length(); i++) {
            char c = id.charAt(i);
            if (c == '"') {
                quoted = !quoted;
            } else if (c == '.' && !quoted) {
                path.add(name.toString().trim());
                name.setLength(0);
            } else {
                name.append(c);
            }
        }
        path.add(name.toString().trim());
        return path;
    }

    /** The board and shape the text at {@code offset} belongs to. */
    public static @NotNull Place at(@NotNull PsiFile file, int offset) {
        PsiElement element = file.findElementAt(offset);
        if (element == null && offset > 0) {
            element = file.findElementAt(offset - 1);
        }
        if (element == null) {
            return new Place(List.of(), null);
        }
        List<String> board = D2Resolve.boardOf(element);
        D2KeySegment key = PsiTreeUtil.getParentOfType(element, D2KeySegment.class, false);
        if (key != null && key.getParent() instanceof D2KeyPath keys) {
            // On a.b.style.fill the shape is a.b, whichever of the keys the caret is on.
            List<D2KeySegment> segments = keys.getKeySegmentList();
            for (int i = segments.size() - 1; i >= 0; i--) {
                D2Resolve.Target target = D2Resolve.index(file).target(segments.get(i));
                boolean upToCaret = segments.get(i).getTextRange().getStartOffset() <= key.getTextRange().getStartOffset();
                if (target != null && target.kind() == D2Resolve.Kind.SHAPE && !target.path().isEmpty()
                        && (upToCaret || i == lastShape(file, segments))) {
                    return new Place(board, id(target.path()));
                }
            }
        }
        // Somewhere inside a shape's map: on style.fill, in a label...
        D2Resolve.Scope scope = D2Resolve.containerScope(element);
        return new Place(board, scope == null || scope.path().isEmpty() ? null : id(scope.path()));
    }

    private static int lastShape(PsiFile file, List<D2KeySegment> segments) {
        for (int i = segments.size() - 1; i >= 0; i--) {
            D2Resolve.Target target = D2Resolve.index(file).target(segments.get(i));
            if (target != null && target.kind() == D2Resolve.Kind.SHAPE) {
                return i;
            }
        }
        return -1;
    }

    /** Where the shape or connection with this ID is written, seen from {@code board}; null when it is not in this file. */
    public static @Nullable PsiElement find(@NotNull PsiFile file, @NotNull List<String> board, @NotNull String id) {
        D2Resolve.Index index = D2Resolve.index(file);
        Matcher edge = EDGE.matcher(id);
        if (edge.matches()) {
            List<String> prefix = edge.group(1) == null ? List.of() : path(edge.group(1));
            return connection(file, index, board, join(prefix, path(edge.group(2))), edge.group(3),
                    join(prefix, path(edge.group(4))), Integer.parseInt(edge.group(5)));
        }
        D2KeySegment shape = shape(index, board, path(id));
        return shape != null && shape.getContainingFile() == file ? shape : null;
    }

    private static List<String> join(List<String> prefix, List<String> path) {
        List<String> all = new ArrayList<>(prefix);
        all.addAll(path);
        return all;
    }

    private static @Nullable D2KeySegment shape(D2Resolve.Index index, List<String> board, List<String> path) {
        D2KeySegment exact = index.findShape(board, path);
        if (exact != null) {
            return exact;
        }
        // D2 does not tell upper from lower case in keys; the ID has the spelling of the first mention.
        List<List<String>> visible = index.chain(board);
        for (Map.Entry<D2Resolve.Target, List<D2KeySegment>> entry : index.mentions().entrySet()) {
            D2Resolve.Target target = entry.getKey();
            if (target.kind() == D2Resolve.Kind.SHAPE && visible.contains(target.board()) && same(target.path(), path)
                    && !entry.getValue().isEmpty()) {
                return entry.getValue().get(0);
            }
        }
        return null;
    }

    private static boolean same(List<String> a, List<String> b) {
        if (a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            if (!a.get(i).equalsIgnoreCase(b.get(i))) {
                return false;
            }
        }
        return true;
    }

    /** The n-th connection from {@code from} to {@code to} with this arrow, counting the links of chains. */
    private static @Nullable PsiElement connection(PsiFile file, D2Resolve.Index index, List<String> board, List<String> from,
                                                   String arrow, List<String> to, int number) {
        List<List<String>> visible = index.chain(board);
        int seen = 0;
        for (D2Connection connection : PsiTreeUtil.findChildrenOfType(file, D2Connection.class)) {
            if (connection.getParent() instanceof D2EdgeRef) {
                continue;
            }
            List<D2KeyPath> ends = connection.getKeyPathList();
            List<D2Connector> arrows = connection.getConnectorList();
            for (int i = 0; i < arrows.size() && i + 1 < ends.size(); i++) {
                if (kind(arrows.get(i).getText()).equals(arrow) && isShape(index, visible, ends.get(i), from)
                        && isShape(index, visible, ends.get(i + 1), to) && seen++ == number) {
                    return arrows.get(i);
                }
            }
        }
        return null;
    }

    /** {@code -->} is the same arrow as {@code ->}. */
    private static String kind(String arrow) {
        boolean left = arrow.startsWith("<");
        boolean right = arrow.endsWith(">");
        return left && right ? "<->" : left ? "<-" : right ? "->" : "--";
    }

    private static boolean isShape(D2Resolve.Index index, List<List<String>> boards, D2KeyPath end, List<String> path) {
        List<D2KeySegment> segments = end.getKeySegmentList();
        D2Resolve.Target target = segments.isEmpty() ? null : index.target(segments.get(segments.size() - 1));
        return target != null && target.kind() == D2Resolve.Kind.SHAPE && boards.contains(target.board()) && same(target.path(), path);
    }
}
