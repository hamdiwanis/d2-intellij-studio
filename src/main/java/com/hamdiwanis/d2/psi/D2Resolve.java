package com.hamdiwanis.d2.psi;

import com.hamdiwanis.d2.D2Keywords;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.util.CachedValueProvider;
import com.intellij.psi.util.CachedValuesManager;
import com.intellij.psi.util.PsiModificationTracker;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * What the names in a D2 file refer to.
 * <p>
 * A key can name four kinds of thing:
 * <ul>
 *   <li>a <b>shape</b>: keys are relative to the map they are written in, {@code _} steps out one level;</li>
 *   <li>a <b>board</b>: an entry of {@code layers}, {@code scenarios} or {@code steps}. Each board has its own
 *       shapes; scenarios and steps also see the shapes of the board they are based on;</li>
 *   <li>a <b>class</b>: an entry of {@code classes};</li>
 *   <li>a <b>variable</b>: anything below {@code vars}, visible in the map that holds the {@code vars} and below it.</li>
 * </ul>
 * The first key that names a thing is its declaration; every later one refers to it. Imported files are read
 * at the place of their {@code @import}, so a file sees what the files it imports declare.
 */
public final class D2Resolve {

    public enum Kind {
        SHAPE("shape"), BOARD("board"), CLASS("class"), VAR("variable");

        private final String label;

        Kind(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    /**
     * @param board the board the thing lives in, as {@code [kind, name, kind, name, ...]}; empty for the root board
     *              (and always empty for classes and variables)
     * @param path  the path within the board (shape), the name (class) or the path below {@code vars} (variable)
     * @param scope for a variable, the map (or file) that holds its {@code vars}; otherwise null
     */
    public record Target(@NotNull Kind kind, @NotNull List<String> board, @NotNull List<String> path, @Nullable PsiElement scope) {
    }

    /** The place a key is looked up in: a board and a shape within it (empty = the board itself). */
    public record Scope(@NotNull List<String> board, @NotNull List<String> path) {
    }

    public static final Set<String> BOARD_KEYS = Set.of("layers", "scenarios", "steps");

    private enum Mode {SHAPES, BOARD_NAME, CLASS_NAME, VARS, NONE}

    private D2Resolve() {
    }

    // ---- walking key paths ----

    private static final class State {
        Mode mode = Mode.SHAPES;
        final List<String> board = new ArrayList<>();
        List<String> path = new ArrayList<>();
        String boardKind;
        PsiElement varScope;
        /** Where top-level {@code vars} of the walked content belong: the file, or the map an import sits in. */
        PsiElement rootScope;
        /** The map whose content is walked when only part of a file is imported; null for a whole file. */
        D2Block rootBlock;

        static State root(PsiElement scope) {
            State state = new State();
            state.rootScope = scope;
            return state;
        }

        State none() {
            State state = copy();
            state.mode = Mode.NONE;
            return state;
        }

        State copy() {
            State state = new State();
            state.mode = mode;
            state.board.addAll(board);
            state.path = new ArrayList<>(path);
            state.boardKind = boardKind;
            state.varScope = varScope;
            state.rootScope = rootScope;
            state.rootBlock = rootBlock;
            return state;
        }

        @Nullable Target step(D2KeySegment segment, boolean firstInPath) {
            String name = D2PsiUtil.name(segment);
            boolean quoted = D2PsiUtil.isQuoted(segment);
            switch (mode) {
                case BOARD_NAME -> {
                    board.add(boardKind);
                    board.add(name);
                    path = new ArrayList<>();
                    mode = Mode.SHAPES;
                    return new Target(Kind.BOARD, List.copyOf(board), List.of(), null);
                }
                case CLASS_NAME -> {
                    mode = Mode.NONE;
                    return !quoted && name.contains("*") ? null : new Target(Kind.CLASS, List.of(), List.of(name), null);
                }
                case VARS -> {
                    if (path.isEmpty() && !quoted && name.equals("d2-config")) {
                        mode = Mode.NONE;
                        return null;
                    }
                    path.add(name);
                    return new Target(Kind.VAR, List.of(), List.copyOf(path), varScope);
                }
                case SHAPES -> {
                    if (quoted) {
                        path.add(name);
                        return shape();
                    }
                    if (name.equals("_")) {
                        if (path.isEmpty()) {
                            mode = Mode.NONE;
                        } else {
                            path.remove(path.size() - 1);
                        }
                        return null;
                    }
                    String word = name.toLowerCase();
                    if (path.isEmpty() && BOARD_KEYS.contains(word)) {
                        mode = Mode.BOARD_NAME;
                        boardKind = word;
                        return null;
                    }
                    if (path.isEmpty() && word.equals("classes")) {
                        mode = Mode.CLASS_NAME;
                        return null;
                    }
                    if (firstInPath && word.equals("vars")) {
                        mode = Mode.VARS;
                        path = new ArrayList<>();
                        D2Block block = PsiTreeUtil.getParentOfType(segment, D2Block.class);
                        varScope = block != null && block != rootBlock ? block : rootScope;
                        return null;
                    }
                    if (name.contains("*") || D2Keywords.isReserved(name)) {
                        mode = Mode.NONE;
                        return null;
                    }
                    path.add(name);
                    return shape();
                }
                default -> {
                    return null;
                }
            }
        }

        private Target shape() {
            return new Target(Kind.SHAPE, List.copyOf(board), List.copyOf(path), null);
        }
    }

    /**
     * The state inside the map that directly contains {@code element}.
     *
     * @param base the state at the top of the walked content: empty for a file on its own, the place of the
     *             import for a file seen through {@code @file}
     */
    private static State containerState(@NotNull PsiElement element, @NotNull State base) {
        D2Block block = PsiTreeUtil.getParentOfType(element, D2Block.class);
        if (block == null || block == base.rootBlock) {
            return base.copy();
        }
        if (!(block.getParent() instanceof D2Declaration declaration)) {
            return base.none();
        }
        State state = containerState(declaration, base);
        D2KeyPath owner = declaration.getKeyPath();
        if (owner == null) {
            state.mode = Mode.NONE; // the map of a connection holds properties, not shapes
            return state;
        }
        walk(state, owner);
        return state;
    }

    private static void walk(State state, D2KeyPath path) {
        boolean first = true;
        for (D2KeySegment segment : path.getKeySegmentList()) {
            state.step(segment, first);
            first = false;
        }
    }

    /** The state a key path starts in: its container, or for {@code x.(a -> b)} the shape {@code x}. */
    private static @Nullable State startState(@NotNull D2KeyPath path, @NotNull State base) {
        PsiElement parent = path.getParent();
        if (parent instanceof D2EdgeRef) {
            return null; // (a -> b)[0].style.x: properties of the connection
        }
        State state = containerState(path, base);
        if (parent instanceof D2Connection && parent.getParent() instanceof D2EdgeRef edgeRef && edgeRef.getEdgeScope() != null) {
            walk(state, edgeRef.getEdgeScope().getKeyPath());
        }
        return state;
    }

    /** The state at the top of a file looked at on its own. */
    private static State own(@NotNull PsiElement element) {
        return State.root(element.getContainingFile());
    }

    /**
     * The state the content of an imported file starts in: the map holding {@code ...@file}, or the key of
     * {@code key: @file}. Null where an import adds nothing that can be named (arrays, connections).
     */
    private static @Nullable State importState(@NotNull D2ImportExpr importExpr, @NotNull State base) {
        PsiElement parent = importExpr.getParent();
        State state;
        if (parent instanceof D2SpreadExpr spread) {
            if (spread.getParent() instanceof D2Array) {
                return null;
            }
            state = containerState(spread, base);
        } else if (parent instanceof D2Value value && value.getParent() instanceof D2Declaration declaration
                && declaration.getKeyPath() != null) {
            state = containerState(declaration, base);
            walk(state, declaration.getKeyPath());
        } else {
            return null;
        }
        if (state.mode == Mode.NONE) {
            return null;
        }
        D2Block block = PsiTreeUtil.getParentOfType(importExpr, D2Block.class);
        state.rootScope = block == null || block == base.rootBlock ? base.rootScope : block;
        state.rootBlock = null;
        return state;
    }

    /** What this key names by its position alone, before scenarios and steps are matched to their base board. */
    public static @Nullable Target rawTarget(@NotNull D2KeySegment segment) {
        if (!(segment.getParent() instanceof D2KeyPath path)) {
            return null;
        }
        State state = startState(path, own(path));
        if (state == null) {
            return null;
        }
        boolean first = true;
        for (D2KeySegment each : path.getKeySegmentList()) {
            Target target = state.step(each, first);
            if (each == segment) {
                return target;
            }
            first = false;
        }
        return null;
    }

    /** Where this key is looked up: the state just before it. Null when it cannot name a shape here. */
    public static @Nullable Scope keyScope(@NotNull D2KeySegment segment) {
        if (!(segment.getParent() instanceof D2KeyPath path)) {
            return null;
        }
        State state = startState(path, own(path));
        if (state == null) {
            return null;
        }
        boolean first = true;
        for (D2KeySegment each : path.getKeySegmentList()) {
            if (each == segment) {
                break;
            }
            state.step(each, first);
            first = false;
        }
        return state.mode == Mode.SHAPES ? new Scope(List.copyOf(state.board), List.copyOf(state.path)) : null;
    }

    /** The shape whose map directly contains {@code element}. Null inside {@code style}, {@code vars}, a connection's map... */
    public static @Nullable Scope containerScope(@NotNull PsiElement element) {
        State state = containerState(element, own(element));
        return state.mode == Mode.SHAPES ? new Scope(List.copyOf(state.board), List.copyOf(state.path)) : null;
    }

    /** The board {@code element} is written in. */
    public static @NotNull List<String> boardOf(@NotNull PsiElement element) {
        return List.copyOf(containerState(element, own(element)).board);
    }

    // ---- the index of a file ----

    public static final class Index {
        private final Map<D2KeySegment, Target> targets = new HashMap<>();
        private final Map<Target, List<D2KeySegment>> mentions = new LinkedHashMap<>();
        private final Set<Target> raw = new LinkedHashSet<>();
        private final List<List<String>> boards = new ArrayList<>();

        private Index(PsiFile file) {
            Map<Target, List<D2KeySegment>> rawMentions = new LinkedHashMap<>();
            Set<PsiFile> chain = new LinkedHashSet<>();
            chain.add(file.getOriginalFile());
            collect(file, State.root(file), chain, rawMentions);
            raw.addAll(rawMentions.keySet());
            for (Map.Entry<Target, List<D2KeySegment>> entry : rawMentions.entrySet()) {
                Target target = normalize(entry.getKey());
                List<D2KeySegment> list = mentions.computeIfAbsent(target, k -> new ArrayList<>());
                // The mentions in the board that owns the shape come first, so one of them is the declaration.
                list.addAll(target.equals(entry.getKey()) ? 0 : list.size(), entry.getValue());
                for (D2KeySegment segment : entry.getValue()) {
                    targets.putIfAbsent(segment, target);
                }
            }
        }

        /**
         * Walks the keys of {@code root} (a file, or one map of it) in document order. An import is walked at
         * the place it is written, so what the imported file declares before a key counts as declared before it.
         */
        private void collect(PsiElement root, State base, Set<PsiFile> chain, Map<Target, List<D2KeySegment>> rawMentions) {
            for (PsiElement element : PsiTreeUtil.findChildrenOfAnyType(root, D2KeyPath.class, D2ImportExpr.class)) {
                if (element instanceof D2ImportExpr importExpr) {
                    collectImport(importExpr, base, chain, rawMentions);
                    continue;
                }
                D2KeyPath path = (D2KeyPath) element;
                State state = startState(path, base);
                if (state == null) {
                    continue;
                }
                boolean first = true;
                for (D2KeySegment segment : path.getKeySegmentList()) {
                    Target target = state.step(segment, first);
                    first = false;
                    if (target == null) {
                        continue;
                    }
                    rawMentions.computeIfAbsent(target, k -> new ArrayList<>()).add(segment);
                    if (target.kind() == Kind.BOARD && !boards.contains(target.board())) {
                        boards.add(target.board());
                    }
                }
            }
        }

        private void collectImport(D2ImportExpr importExpr, State base, Set<PsiFile> chain, Map<Target, List<D2KeySegment>> rawMentions) {
            State state = importState(importExpr, base);
            D2Imports.Resolved resolved = state == null || importExpr.getImportPath() == null ? null
                    : D2Imports.resolve(importExpr.getImportPath());
            if (resolved == null || !chain.add(resolved.file())) {
                return; // not found, or a file that imports itself
            }
            try {
                if (resolved.keys().isEmpty()) {
                    collect(resolved.file(), state, chain, rawMentions);
                } else {
                    for (D2Block block : D2Imports.blocksAt(resolved.file(), resolved.keys())) {
                        State inner = state.copy();
                        inner.rootBlock = block;
                        collect(block, inner, chain, rawMentions);
                    }
                }
            } finally {
                chain.remove(resolved.file());
            }
        }

        /** A shape seen from a scenario or step is the shape of the board it comes from, when that board has it. */
        public @NotNull Target normalize(@NotNull Target target) {
            if (target.kind() != Kind.SHAPE) {
                return target;
            }
            for (List<String> board : chain(target.board())) {
                Target candidate = new Target(Kind.SHAPE, board, target.path(), null);
                if (raw.contains(candidate)) {
                    return candidate;
                }
            }
            return target;
        }

        /** The boards of the file in the order they are written, without the root board. */
        public @NotNull List<List<String>> boards() {
            return List.copyOf(boards);
        }

        /** The boards whose shapes {@code board} sees, the most distant first and {@code board} itself last. */
        public @NotNull List<List<String>> chain(@NotNull List<String> board) {
            List<List<String>> result = new ArrayList<>();
            if (board.size() < 2) {
                result.add(board);
                return result;
            }
            String kind = board.get(board.size() - 2);
            if (kind.equals("layers")) {
                result.add(board);
                return result;
            }
            List<String> parent = board.subList(0, board.size() - 2);
            result.addAll(chain(parent));
            if (kind.equals("steps")) {
                // A step builds on the steps before it.
                for (List<String> other : boards) {
                    if (other.equals(board)) {
                        break;
                    }
                    if (other.size() == board.size() && other.subList(0, other.size() - 1).equals(board.subList(0, board.size() - 1))) {
                        result.add(other);
                    }
                }
            }
            result.add(board);
            return result;
        }

        /** What a key of this file names, or null (keywords, globs, style properties...). */
        public @Nullable Target target(@NotNull D2KeySegment segment) {
            return targets.get(segment);
        }

        public @NotNull Map<Target, List<D2KeySegment>> mentions() {
            return mentions;
        }

        /** The declaring key of {@code target}: its first mention. */
        public @Nullable D2KeySegment find(@NotNull Target target) {
            List<D2KeySegment> list = mentions.get(normalize(target));
            return list == null || list.isEmpty() ? null : list.get(0);
        }

        public @Nullable D2KeySegment findShape(@NotNull List<String> board, @NotNull List<String> path) {
            return find(new Target(Kind.SHAPE, board, path, null));
        }

        public @Nullable D2KeySegment findBoard(@NotNull List<String> board) {
            return find(new Target(Kind.BOARD, board, List.of(), null));
        }

        public @Nullable D2KeySegment findClass(@NotNull String name) {
            return find(new Target(Kind.CLASS, List.of(), List.of(name), null));
        }

        /** Looks {@code path} up in the {@code vars} of the maps around {@code element}, the innermost first. */
        public @Nullable D2KeySegment findVar(@NotNull PsiElement element, @NotNull List<String> path) {
            for (PsiElement scope : varScopes(element)) {
                D2KeySegment found = find(new Target(Kind.VAR, List.of(), path, scope));
                if (found != null) {
                    return found;
                }
            }
            return null;
        }

        /** The names defined directly below {@code prefix} in the {@code vars} visible from {@code element}. */
        public @NotNull Set<String> varNames(@NotNull PsiElement element, @NotNull List<String> prefix) {
            List<PsiElement> scopes = varScopes(element);
            Set<String> names = new LinkedHashSet<>();
            for (Target target : mentions.keySet()) {
                if (target.kind() == Kind.VAR && target.path().size() == prefix.size() + 1
                        && target.path().subList(0, prefix.size()).equals(prefix) && scopes.contains(target.scope())) {
                    names.add(target.path().get(prefix.size()));
                }
            }
            return names;
        }

        public @NotNull Set<String> classNames() {
            Set<String> names = new LinkedHashSet<>();
            for (Target target : mentions.keySet()) {
                if (target.kind() == Kind.CLASS) {
                    names.add(target.path().get(0));
                }
            }
            return names;
        }
    }

    private static List<PsiElement> varScopes(PsiElement element) {
        List<PsiElement> scopes = new ArrayList<>();
        for (D2Block block = PsiTreeUtil.getParentOfType(element, D2Block.class); block != null;
             block = PsiTreeUtil.getParentOfType(block, D2Block.class)) {
            scopes.add(block);
        }
        scopes.add(element.getContainingFile());
        return scopes;
    }

    public static @NotNull Index index(@NotNull PsiFile file) {
        // Depends on every file it imports, so any change to the project's PSI rebuilds it.
        return CachedValuesManager.getCachedValue(file,
                () -> CachedValueProvider.Result.create(new Index(file), file, PsiModificationTracker.MODIFICATION_COUNT));
    }

    /** What this key names, with scenarios and steps matched to the board they are based on. */
    public static @Nullable Target target(@NotNull D2KeySegment segment) {
        return index(segment.getContainingFile()).target(segment);
    }

    /** The first key in the file that names the same thing as {@code segment}. */
    public static @Nullable D2KeySegment declaration(@NotNull D2KeySegment segment) {
        Index index = index(segment.getContainingFile());
        Target target = index.target(segment);
        return target == null ? null : index.find(target);
    }

    // ---- connections ----

    /**
     * The connection {@code (a -> b)[n]} points at: the n-th connection between the same two shapes with the
     * same arrow, counting every link of a chain such as {@code a -> b -> c}.
     */
    public static @Nullable D2Connection findConnection(@NotNull D2EdgeRef edgeRef) {
        D2Connection wanted = edgeRef.getConnection();
        D2EdgeIndex edgeIndex = edgeRef.getEdgeIndex();
        if (wanted == null || edgeIndex == null) {
            return null;
        }
        int number;
        try {
            number = Integer.parseInt(edgeIndex.getText().replaceAll("[\\[\\]\\s]", ""));
        } catch (NumberFormatException e) {
            return null; // [*]
        }
        List<D2KeyPath> ends = wanted.getKeyPathList();
        List<D2Connector> arrows = wanted.getConnectorList();
        if (ends.size() != 2 || arrows.size() != 1) {
            return null;
        }
        Index index = index(edgeRef.getContainingFile());
        Object from = endpoint(index, ends.get(0));
        Object to = endpoint(index, ends.get(1));
        IElementType arrow = arrowType(arrows.get(0));
        int seen = 0;
        for (D2Connection connection : PsiTreeUtil.findChildrenOfType(edgeRef.getContainingFile(), D2Connection.class)) {
            if (connection.getParent() instanceof D2EdgeRef) {
                continue;
            }
            List<D2KeyPath> paths = connection.getKeyPathList();
            List<D2Connector> connectors = connection.getConnectorList();
            for (int i = 0; i < connectors.size() && i + 1 < paths.size(); i++) {
                if (arrowType(connectors.get(i)) == arrow && from.equals(endpoint(index, paths.get(i)))
                        && to.equals(endpoint(index, paths.get(i + 1)))) {
                    if (seen++ == number) {
                        return connection;
                    }
                }
            }
        }
        return null;
    }

    private static Object endpoint(Index index, D2KeyPath path) {
        List<D2KeySegment> segments = path.getKeySegmentList();
        Target target = segments.isEmpty() ? null : index.target(segments.get(segments.size() - 1));
        return target != null ? target : Objects.toString(path.getText(), "");
    }

    private static IElementType arrowType(D2Connector connector) {
        PsiElement token = connector.getFirstChild();
        return token == null ? null : token.getNode().getElementType();
    }
}
