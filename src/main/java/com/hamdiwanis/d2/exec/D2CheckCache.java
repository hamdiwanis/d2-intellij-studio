package com.hamdiwanis.d2.exec;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * What d2 said about a text a moment ago. The error check and the preview look at the same text within the
 * same second; whoever asks d2 first leaves the answer here, so a text that is known not to compile is not
 * rendered, and a text that has just been rendered is not checked again.
 * <p>
 * Entries are only good for a few seconds: an imported file may change while the text stays the same.
 */
public final class D2CheckCache {

    private static final long KEEP_MS = 4000;
    private static final int MAX_ENTRIES = 8;

    private record Checked(long time, List<D2Problem> problems) {
    }

    private static final Map<String, Checked> ENTRIES = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Checked> eldest) {
            return size() > MAX_ENTRIES;
        }
    };

    private D2CheckCache() {
    }

    private static String key(String text, @Nullable File workDir) {
        return Objects.toString(workDir, "") + '\n' + D2Executable.find() + '\n' + text;
    }

    /** The problems d2 found in this text; empty when it compiled; null when it has not been looked at lately. */
    public static synchronized @Nullable List<D2Problem> get(@NotNull String text, @Nullable File workDir) {
        Checked entry = ENTRIES.get(key(text, workDir));
        return entry == null || System.currentTimeMillis() - entry.time() > KEEP_MS ? null : entry.problems();
    }

    public static synchronized void put(@NotNull String text, @Nullable File workDir, @NotNull List<D2Problem> problems) {
        ENTRIES.put(key(text, workDir), new Checked(System.currentTimeMillis(), List.copyOf(problems)));
    }

    /** True when one of them stops the diagram from compiling. */
    public static boolean hasErrors(@NotNull List<D2Problem> problems) {
        return problems.stream().anyMatch(problem -> !problem.warning());
    }

    public static synchronized void clear() {
        ENTRIES.clear();
    }
}
