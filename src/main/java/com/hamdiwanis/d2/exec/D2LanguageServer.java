package com.hamdiwanis.d2.exec;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.diagnostic.Logger;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Checks diagrams with d2's own language server ({@code d2 lsp}; d2 0.10.1 has it, older versions may not). One server process
 * stays running and answers each check in a few milliseconds, where {@code d2 validate} starts a process
 * per check; its answers also say where an error ends and include warnings.
 * <p>
 * Only diagnostics are used. The server speaks the Language Server Protocol on stdin and stdout; each check
 * opens the text as a document, waits for the diagnostics of that version and closes it again, so the server
 * keeps nothing of ours.
 */
@Service(Service.Level.APP)
public final class D2LanguageServer implements Disposable {

    private static final Logger LOG = Logger.getInstance(D2LanguageServer.class);
    private static final int START_TIMEOUT_MS = 5000;
    private static final int CHECK_TIMEOUT_MS = 5000;

    /** Executables whose d2 has no language server; they are not asked again. */
    private final Set<String> unsupported = ConcurrentHashMap.newKeySet();
    private final Map<Integer, CompletableFuture<JsonArray>> waiting = new ConcurrentHashMap<>();
    private volatile @Nullable CompletableFuture<Boolean> initialized;

    private @Nullable Process process;
    private @Nullable String executable;
    private int version;

    public static D2LanguageServer getInstance() {
        return ApplicationManager.getApplication().getService(D2LanguageServer.class);
    }

    /**
     * The errors and warnings in {@code text}. Must not be called on the EDT.
     *
     * @param file where the text lives (it need not be saved), so that imports are found; null for text without a file
     * @return null when the server is not available or did not answer; the caller then uses {@code d2 validate}
     */
    public synchronized @Nullable List<D2Problem> check(@NotNull String text, @Nullable File file) {
        String path = D2Executable.find();
        if (path == null || unsupported.contains(path) || !start(path)) {
            return null;
        }
        int number = ++version;
        String uri = (file != null ? file : new File(System.getProperty("java.io.tmpdir"), "d2-untitled-" + number + ".d2")).toURI().toString();
        CompletableFuture<JsonArray> answer = new CompletableFuture<>();
        waiting.put(number, answer);
        try {
            JsonObject document = new JsonObject();
            document.addProperty("uri", uri);
            document.addProperty("languageId", "d2");
            document.addProperty("version", number);
            document.addProperty("text", text);
            JsonObject open = new JsonObject();
            open.add("textDocument", document);
            send(notification("textDocument/didOpen", open));

            JsonArray diagnostics = answer.get(CHECK_TIMEOUT_MS, TimeUnit.MILLISECONDS);

            JsonObject closed = new JsonObject();
            closed.addProperty("uri", uri);
            JsonObject close = new JsonObject();
            close.add("textDocument", closed);
            send(notification("textDocument/didClose", close));
            return problems(diagnostics);
        } catch (Exception e) {
            // No answer or a broken pipe: start afresh next time.
            LOG.debug("d2 lsp did not answer", e);
            stop();
            return null;
        } finally {
            waiting.remove(number);
        }
    }

    // ---- the process ----

    private boolean start(String path) {
        if (process != null && process.isAlive() && path.equals(executable)) {
            return true;
        }
        stop();
        try {
            Process started = new ProcessBuilder(path, "lsp").redirectError(ProcessBuilder.Redirect.DISCARD).start();
            process = started;
            executable = path;
            CompletableFuture<Boolean> ready = new CompletableFuture<>();
            initialized = ready;
            Thread reader = new Thread(() -> read(started, ready), "d2 lsp reader");
            reader.setDaemon(true);
            reader.start();

            JsonObject params = new JsonObject();
            params.add("processId", null);
            params.add("rootUri", null);
            params.add("capabilities", new JsonObject());
            JsonObject request = notification("initialize", params);
            request.addProperty("id", 0);
            send(request);
            if (!ready.get(START_TIMEOUT_MS, TimeUnit.MILLISECONDS)) {
                throw new IOException("d2 lsp ended before it was ready");
            }
            send(notification("initialized", new JsonObject()));
            return true;
        } catch (Exception e) {
            // An older d2 takes "lsp" for a file name and exits.
            LOG.info("This d2 has no language server; using d2 validate (" + e.getMessage() + ")");
            unsupported.add(path);
            stop();
            return false;
        }
    }

    private void stop() {
        Process running = process;
        process = null;
        if (running != null) {
            running.destroy();
        }
        for (CompletableFuture<JsonArray> answer : waiting.values()) {
            answer.completeExceptionally(new IOException("d2 lsp stopped"));
        }
    }

    private static JsonObject notification(String method, JsonObject params) {
        JsonObject message = new JsonObject();
        message.addProperty("jsonrpc", "2.0");
        message.addProperty("method", method);
        message.add("params", params);
        return message;
    }

    private void send(JsonObject message) throws IOException {
        Process running = process;
        if (running == null) {
            throw new IOException("d2 lsp is not running");
        }
        byte[] body = message.toString().getBytes(StandardCharsets.UTF_8);
        OutputStream out = running.getOutputStream();
        out.write(("Content-Length: " + body.length + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        out.write(body);
        out.flush();
    }

    /** Runs on its own thread until the server's output ends. */
    private void read(Process from, CompletableFuture<Boolean> ready) {
        try (InputStream in = from.getInputStream()) {
            while (true) {
                int length = -1;
                for (String header = line(in); header != null && !header.isEmpty(); header = line(in)) {
                    if (header.regionMatches(true, 0, "Content-Length:", 0, 15)) {
                        length = Integer.parseInt(header.substring(15).trim());
                    }
                }
                if (length < 0) {
                    break;
                }
                byte[] body = in.readNBytes(length);
                if (body.length < length) {
                    break;
                }
                receive(JsonParser.parseString(new String(body, StandardCharsets.UTF_8)).getAsJsonObject(), ready);
            }
        } catch (IOException | RuntimeException e) {
            LOG.debug("d2 lsp output ended", e);
        }
        ready.complete(false);
        for (CompletableFuture<JsonArray> answer : waiting.values()) {
            answer.completeExceptionally(new IOException("d2 lsp ended"));
        }
    }

    private static @Nullable String line(InputStream in) throws IOException {
        ByteArrayOutputStream line = new ByteArrayOutputStream();
        for (int c = in.read(); ; c = in.read()) {
            if (c < 0) {
                return null;
            }
            if (c == '\n') {
                return line.toString(StandardCharsets.US_ASCII).stripTrailing();
            }
            line.write(c);
        }
    }

    private void receive(JsonObject message, CompletableFuture<Boolean> ready) {
        JsonElement method = message.get("method");
        if (method == null) {
            if (message.has("id") && message.get("id").getAsInt() == 0) {
                ready.complete(message.has("result"));
            }
            return;
        }
        if (!method.getAsString().equals("textDocument/publishDiagnostics") || !message.has("params")) {
            return;
        }
        JsonObject params = message.getAsJsonObject("params");
        // Closing a document also publishes (an empty list, without a version): not an answer to a check.
        JsonElement number = params.get("version");
        CompletableFuture<JsonArray> answer = number == null || number.isJsonNull() ? null : waiting.get(number.getAsInt());
        if (answer != null && params.has("diagnostics")) {
            answer.complete(params.getAsJsonArray("diagnostics"));
        }
    }

    // ---- diagnostics ----

    /** Lines and columns come 0-based from the server and are 1-based in {@link D2Problem}. */
    public static @NotNull List<D2Problem> problems(@NotNull JsonArray diagnostics) {
        List<D2Problem> problems = new ArrayList<>();
        for (JsonElement element : diagnostics) {
            JsonObject diagnostic = element.getAsJsonObject();
            JsonObject range = diagnostic.getAsJsonObject("range");
            JsonObject start = range == null ? null : range.getAsJsonObject("start");
            JsonObject end = range == null ? null : range.getAsJsonObject("end");
            String message = diagnostic.has("message") ? diagnostic.get("message").getAsString() : "";
            boolean warning = diagnostic.has("severity") && diagnostic.get("severity").getAsInt() > 1;
            String code = diagnostic.has("code") && diagnostic.get("code").isJsonPrimitive() ? diagnostic.get("code").getAsString() : "";
            if (message.isBlank() || code.startsWith("deprecated")) {
                continue; // deprecated names are an inspection of the plugin's own, with a quick fix
            }
            if (start == null || end == null) {
                problems.add(new D2Problem(null, 0, 0, message, 0, 0, warning));
                continue;
            }
            problems.add(new D2Problem(null, start.get("line").getAsInt() + 1, start.get("character").getAsInt() + 1, message,
                    end.get("line").getAsInt() + 1, end.get("character").getAsInt() + 1, warning));
        }
        return problems;
    }

    @Override
    public void dispose() {
        synchronized (this) {
            stop();
        }
    }
}
