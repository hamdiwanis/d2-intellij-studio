package com.hamdiwanis.d2.exec;

import com.hamdiwanis.d2.settings.D2Settings;
import com.intellij.execution.ExecutionException;
import com.intellij.execution.configurations.GeneralCommandLine;
import com.intellij.execution.process.CapturingProcessHandler;
import com.intellij.execution.process.ProcessOutput;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.ui.JBColor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;

/**
 * Runs the d2 command line. The diagram text is always passed on stdin, so unsaved editor content can be
 * rendered and nothing on disk is touched unless an output file is asked for. Must not be called on the EDT.
 */
public final class D2Runner {

    private static final Logger LOG = Logger.getInstance(D2Runner.class);
    private static final String LAYOUT_FLAG = "--layout=";
    private static final String NO_BUNDLE = "--bundle=false";

    /**
     * @param stdout    what d2 wrote to stdout (the SVG or the formatted text)
     * @param problems  the errors d2 reported; empty when it succeeded
     */
    public record Result(boolean ok, @NotNull String stdout, @NotNull String stderr, @NotNull List<D2Problem> problems,
                         boolean cancelled) {

        static Result failure(String message) {
            return new Result(false, "", message, List.of(new D2Problem(null, 0, 0, message)), false);
        }

        /** The outcome for a text that is already known not to compile, without running d2 again. */
        public static Result failed(@NotNull List<D2Problem> problems) {
            return new Result(false, "", "", List.copyOf(problems), false);
        }

        public @NotNull String errorText() {
            if (problems.isEmpty()) {
                return stderr.isBlank() ? "d2 failed" : stderr.strip();
            }
            StringBuilder text = new StringBuilder();
            for (D2Problem problem : problems) {
                text.append(text.isEmpty() ? "" : "\n").append(problem.display());
            }
            return text.toString();
        }
    }

    /** Lets a newer request stop the d2 process of an older one. */
    public static final class Handle {
        private final AtomicReference<CapturingProcessHandler> process = new AtomicReference<>();
        private volatile boolean cancelled;

        public void cancel() {
            cancelled = true;
            CapturingProcessHandler handler = process.get();
            if (handler != null) {
                handler.destroyProcess();
            }
        }

        public boolean isCancelled() {
            return cancelled;
        }
    }

    /** A diagram that picks its own engine in vars.d2-config; a --layout flag would override it. */
    private static final Pattern OWN_LAYOUT = Pattern.compile("(?m)^\\s*(?:[\\w-]+\\.)*layout-engine\\s*:");

    /** Engines this d2 rejected (older builds have no tala), keyed by executable + engine. */
    private static final Set<String> UNSUPPORTED_LAYOUTS = ConcurrentHashMap.newKeySet();

    private D2Runner() {
    }

    /**
     * The flags for layout, theme and sketch mode from the settings.
     *
     * @param text     the diagram; when it sets its own layout engine no --layout flag is passed
     * @param forFile  true for output that is saved or exported: it always uses the light theme,
     *                 so the file does not depend on the IDE theme of whoever rendered it
     */
    public static @NotNull List<String> renderOptions(@NotNull String text, boolean forFile) {
        D2Settings.State s = D2Settings.get();
        List<String> options = new ArrayList<>();
        String layout = s.layout.trim();
        if (!layout.isEmpty() && !OWN_LAYOUT.matcher(text).find()
                && !UNSUPPORTED_LAYOUTS.contains(D2Executable.find() + "|" + layout)) {
            options.add(LAYOUT_FLAG + layout);
        }
        boolean dark = !forFile && usesDarkTheme();
        options.add("--theme=" + (dark ? s.darkTheme : s.lightTheme));
        if (s.sketch) {
            options.add("--sketch");
        }
        if (!forFile) {
            // By default d2 downloads every icon and puts it inside the SVG, and fails the whole render when one
            // cannot be fetched. The preview is a browser: it loads the pictures itself, and one that is missing
            // is only a gap in the diagram. It also saves the downloads on every keystroke.
            options.add(NO_BUNDLE);
        }
        return options;
    }

    /** True when the preview is currently rendered with the dark theme. */
    public static boolean usesDarkTheme() {
        return D2Settings.get().followIdeTheme && !JBColor.isBright();
    }

    /** Renders the root board of {@code text} to SVG on stdout. */
    public static @NotNull Result renderSvg(@NotNull String text, @Nullable File workDir, @Nullable Handle handle, boolean forFile) {
        return renderSvg(text, workDir, handle, forFile, "");
    }

    /**
     * Renders one board of {@code text} to SVG on stdout.
     *
     * @param board the board as d2's --target takes it, e.g. {@code layers.x}; empty for the root board.
     *              One board is always named: d2 refuses to write a diagram with several boards to stdout.
     */
    public static @NotNull Result renderSvg(@NotNull String text, @Nullable File workDir, @Nullable Handle handle, boolean forFile,
                                            @NotNull String board) {
        return renderSvg(text, workDir, handle, forFile, board, "");
    }

    /**
     * @param imported the text of the files the diagram imports: one of them may choose the layout engine
     *                 (a shared {@code vars.d2-config}), and the layout from the settings must not override that
     */
    public static @NotNull Result renderSvg(@NotNull String text, @Nullable File workDir, @Nullable Handle handle, boolean forFile,
                                            @NotNull String board, @NotNull String imported) {
        List<String> args = new ArrayList<>(renderOptions(text + "\n" + imported, forFile));
        args.add("--target=" + board);
        args.add("-");
        args.add("-");
        return runRender(args, text, workDir, handle);
    }

    /** Renders {@code text} into {@code output}; d2 picks the format from the extension (svg, png, pdf, ...). */
    public static @NotNull Result renderToFile(@NotNull String text, @Nullable File workDir, @NotNull File output) {
        return renderToFile(text, workDir, output, "");
    }

    /** @param imported the text of the files the diagram imports, see {@link #renderSvg} */
    public static @NotNull Result renderToFile(@NotNull String text, @Nullable File workDir, @NotNull File output, @NotNull String imported) {
        List<String> args = new ArrayList<>(renderOptions(text + "\n" + imported, true));
        args.add("-");
        args.add(output.getAbsolutePath());
        return runRender(args, text, workDir, null);
    }

    /** Compiles {@code text} without laying it out and reports the errors. */
    public static @NotNull Result validate(@NotNull String text, @Nullable File workDir) {
        return run(List.of("validate", "-"), text, workDir, null);
    }

    /** Formats {@code text}; the formatted text is in {@link Result#stdout()}. */
    public static @NotNull Result format(@NotNull String text, @Nullable File workDir, @Nullable Handle handle) {
        return run(List.of("fmt", "-"), text, workDir, handle);
    }

    /** Runs a render; if this d2 does not know the configured layout engine, renders again with d2's default. */
    private static @NotNull Result runRender(List<String> args, String text, @Nullable File workDir, @Nullable Handle handle) {
        Result result = run(args, text, workDir, handle);
        if (!result.ok() && !result.cancelled() && !args.contains(NO_BUNDLE) && isBundleFailure(result.stderr())) {
            // A file that is saved or exported should carry its pictures, but a picture that cannot be
            // downloaded must not cost the whole diagram: write it with links to the pictures instead.
            List<String> linked = new ArrayList<>(args);
            linked.add(0, NO_BUNDLE);
            return runRender(linked, text, workDir, handle);
        }
        String layoutArg = args.stream().filter(a -> a.startsWith(LAYOUT_FLAG)).findFirst().orElse(null);
        if (result.ok() || result.cancelled() || layoutArg == null || !isUnknownLayout(result.stderr())) {
            return result;
        }
        UNSUPPORTED_LAYOUTS.add(D2Executable.find() + "|" + layoutArg.substring(LAYOUT_FLAG.length()));
        List<String> withoutLayout = new ArrayList<>(args);
        withoutLayout.remove(layoutArg);
        return run(withoutLayout, text, workDir, handle);
    }

    /** True when everything d2 complained about is a picture it could not download. */
    public static boolean isBundleFailure(@NotNull String stderr) {
        boolean found = false;
        for (String line : stderr.split("\\R")) {
            String lower = line.strip().toLowerCase();
            if (lower.startsWith("err")) {
                if (!lower.contains("failed to bundle")) {
                    return false;
                }
                found = true;
            }
        }
        return found;
    }

    static boolean isUnknownLayout(String stderr) {
        String lower = stderr.toLowerCase();
        return lower.contains("layout") && (lower.contains("not a supported") || lower.contains("failed to find")
                || lower.contains("not found") || lower.contains("unknown"));
    }

    private static @NotNull Result run(List<String> args, String stdin, @Nullable File workDir, @Nullable Handle handle) {
        String executable = D2Executable.find();
        if (executable == null) {
            return Result.failure("The d2 executable was not found");
        }
        GeneralCommandLine command = new GeneralCommandLine(executable)
                .withParameters(args)
                .withCharset(StandardCharsets.UTF_8);
        if (workDir != null && workDir.isDirectory()) {
            command.withWorkDirectory(workDir);
        }
        int timeoutMs = Math.max(1, D2Settings.get().timeoutSeconds) * 1000;
        try {
            CapturingProcessHandler handler = new CapturingProcessHandler(command);
            if (handle != null) {
                handle.process.set(handler);
                if (handle.isCancelled()) {
                    handler.destroyProcess();
                }
            }
            // d2 reads all of stdin before it writes anything, so the whole input can be sent up front.
            try (OutputStream input = handler.getProcessInput()) {
                input.write(stdin.getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                LOG.debug("Could not write the diagram to d2", e);
            }
            ProcessOutput output = handler.runProcess(timeoutMs, true);
            boolean cancelled = handle != null && handle.isCancelled();
            if (output.isTimeout()) {
                return Result.failure("d2 did not finish within " + (timeoutMs / 1000) + " seconds");
            }
            boolean ok = !cancelled && output.getExitCode() == 0;
            List<D2Problem> problems = ok ? List.of() : D2Problem.parse(output.getStderr());
            return new Result(ok, output.getStdout(), output.getStderr(), problems, cancelled);
        } catch (ExecutionException e) {
            return Result.failure("Could not start d2: " + e.getMessage());
        }
    }
}
