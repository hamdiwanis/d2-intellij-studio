package com.hamdiwanis.d2.injection;

import com.intellij.openapi.util.TextRange;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A block string taken apart: {@code |md}, the text, {@code |}.
 *
 * @param tag    what follows the opening pipes, e.g. {@code md}, {@code go}; empty when nothing does
 * @param pieces the lines of text, without the indentation they share
 */
public record D2BlockText(@NotNull String tag, @NotNull List<Piece> pieces) {

    /**
     * A stretch of the text that goes to the other language as written.
     *
     * @param prefix what stands before it in the other language's text but is not in the diagram
     * @param range  where it is in the block string
     * @param suffix what follows it: line breaks, and a word in place of each {@code ${variable}}
     */
    public record Piece(@NotNull String prefix, @NotNull TextRange range, @NotNull String suffix) {
    }

    /** D2 replaces these before the other language sees the text, so they stay D2: Ctrl-click and rename work on them. */
    private static final Pattern SUBSTITUTION = Pattern.compile("\\$\\{([^}\\n]*)}");
    private static final Pattern OPENER = Pattern.compile("^(\\|`|\\|{1,3})([A-Za-z0-9_+#-]*)");

    /** Null when {@code text} is not a block string that has been closed. */
    public static @Nullable D2BlockText parse(@NotNull String text) {
        Matcher matcher = OPENER.matcher(text);
        if (!matcher.find()) {
            return null;
        }
        String opener = matcher.group(1);
        String closer = opener.equals("|`") ? "`|" : opener;
        int start = matcher.end();
        int end = text.length() - closer.length();
        if (end < start || !text.endsWith(closer)) {
            return null;
        }

        // The lines of the text, as [start, end) in the block string.
        List<int[]> lines = new ArrayList<>();
        for (int from = start; ; ) {
            int next = text.indexOf('\n', from);
            if (next < 0 || next >= end) {
                lines.add(new int[]{from, end});
                break;
            }
            lines.add(new int[]{from, next});
            from = next + 1;
        }
        // Lines below the opener are indented with the diagram; that part is not the other language's text.
        int common = Integer.MAX_VALUE;
        for (int i = 1; i < lines.size(); i++) {
            int[] line = lines.get(i);
            if (!text.substring(line[0], line[1]).isBlank()) {
                common = Math.min(common, blank(text, line[0], line[1]));
            }
        }
        List<Piece> pieces = new ArrayList<>();
        StringBuilder pending = new StringBuilder(); // text to put between the last piece and the next
        for (int i = 0; i < lines.size(); i++) {
            int[] line = lines.get(i);
            if (i > 0) {
                pending.append('\n');
            }
            if (text.substring(line[0], line[1]).isBlank()) {
                continue;
            }
            int blank = blank(text, line[0], line[1]);
            int from = line[0] + (i == 0 ? blank : Math.min(common, blank));
            int to = line[1];
            while (to > from && (text.charAt(to - 1) == '\r' || (i == lines.size() - 1 && Character.isWhitespace(text.charAt(to - 1))))) {
                to--;
            }
            Matcher substitution = SUBSTITUTION.matcher(text).region(from, to);
            while (substitution.find()) {
                from = add(pieces, pending, from, substitution.start(), substitution.end());
                // A word where the value will be, so that code around it still reads as code.
                String name = substitution.group(1).trim();
                pending.append(name.substring(name.lastIndexOf('.') + 1).replaceAll("[^A-Za-z0-9_]", "_"));
            }
            add(pieces, pending, from, to, to);
        }
        // What is left over follows the last piece; line breaks at the very end are not text.
        String rest = pending.toString().stripTrailing();
        if (!pieces.isEmpty() && !rest.isEmpty()) {
            Piece last = pieces.remove(pieces.size() - 1);
            pieces.add(new Piece(last.prefix(), last.range(), rest));
        }
        return new D2BlockText(matcher.group(2), pieces);
    }

    /** Adds {@code [from, to)} as a piece, with what is pending before it, and returns {@code next}. */
    private static int add(List<Piece> pieces, StringBuilder pending, int from, int to, int next) {
        if (to > from) {
            // Before the first piece only a word for a variable counts; blank lines there are not text.
            String prefix = pieces.isEmpty() ? pending.toString().stripLeading() : pending.toString();
            pieces.add(new Piece(prefix, new TextRange(from, to), ""));
            pending.setLength(0);
        }
        return next;
    }

    private static int blank(String text, int start, int end) {
        int i = start;
        while (i < end && (text.charAt(i) == ' ' || text.charAt(i) == '\t')) {
            i++;
        }
        return i - start;
    }
}
