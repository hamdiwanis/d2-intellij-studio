package com.hamdiwanis.d2.exec;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * One error reported by d2.
 *
 * @param file    the file d2 named, or null when the error is in the text that was passed in
 * @param line    1-based line, or 0 when d2 gave no position
 * @param column  1-based column, or 0
 * @param endLine   1-based line the problem ends on, or 0 when d2 only said where it starts
 * @param endColumn 1-based column just after the problem, or 0
 * @param warning   true for something d2 only warns about; the diagram still compiles
 */
public record D2Problem(@Nullable String file, int line, int column, @NotNull String message, int endLine, int endColumn,
                        boolean warning) {

    /** An error of which d2 only gave the start. */
    public D2Problem(@Nullable String file, int line, int column, @NotNull String message) {
        this(file, line, column, message, 0, 0, false);
    }

    // "err: failed to compile -: -:5:1: connection missing destination"
    // "err: github.com/d2lang/d2/d2cli.validateCmd: 5:1: connection missing destination"
    // "other.d2:3:7: ..." (continuation lines, or errors in imported files)
    private static final Pattern POSITIONED = Pattern.compile("(?:^|\\s)(?:([^\\s:]+):)?(\\d+):(\\d+): (.+)$");
    private static final Pattern PREFIX = Pattern.compile("^(?:err|error|warn(?:ing)?): *", Pattern.CASE_INSENSITIVE);

    /** Extracts the errors from what d2 printed on stderr. */
    public static @NotNull List<D2Problem> parse(@NotNull String stderr) {
        List<D2Problem> result = new ArrayList<>();
        for (String raw : stderr.split("\\R")) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("success:") || line.startsWith("info:")) {
                continue;
            }
            Matcher matcher = POSITIONED.matcher(line);
            if (matcher.find()) {
                String file = matcher.group(1);
                if (file != null && (file.equals("-") || file.isEmpty())) {
                    file = null;
                }
                result.add(new D2Problem(file, Integer.parseInt(matcher.group(2)), Integer.parseInt(matcher.group(3)),
                        matcher.group(4).strip()));
            } else if (line.regionMatches(true, 0, "err", 0, 3)) {
                result.add(new D2Problem(null, 0, 0, PREFIX.matcher(line).replaceFirst("")));
            }
        }
        return result;
    }

    /** The message as shown to the user, with the position when there is one. */
    public @NotNull String display() {
        String where = (file == null ? "" : file + ":") + (line > 0 ? line + ":" + column + ": " : file == null ? "" : " ");
        return where + message;
    }
}
