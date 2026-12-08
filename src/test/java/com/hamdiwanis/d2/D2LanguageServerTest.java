package com.hamdiwanis.d2;

import com.google.gson.JsonParser;
import com.hamdiwanis.d2.exec.D2CheckCache;
import com.hamdiwanis.d2.exec.D2Executable;
import com.hamdiwanis.d2.exec.D2LanguageServer;
import com.hamdiwanis.d2.exec.D2Problem;
import com.hamdiwanis.d2.settings.D2Settings;
import com.intellij.codeInsight.daemon.impl.HighlightInfo;
import com.intellij.lang.annotation.HighlightSeverity;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** Error checking through d2's language server, and the answers shared with the preview. */
public class D2LanguageServerTest extends BasePlatformTestCase {

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        D2CheckCache.clear();
    }

    @Override
    protected void tearDown() throws Exception {
        try {
            D2Settings.get().useLanguageServer = true;
            D2CheckCache.clear();
        } finally {
            super.tearDown();
        }
    }

    public void testDiagnosticsToProblems() {
        List<D2Problem> problems = D2LanguageServerAccess.problems("""
                [{"range":{"start":{"line":1,"character":9},"end":{"line":1,"character":13}},"severity":1,"message":"unknown shape"},
                 {"range":{"start":{"line":2,"character":0},"end":{"line":4,"character":0}},"severity":2,"message":"careful"},
                 {"range":{"start":{"line":0,"character":0},"end":{"line":0,"character":1}},"severity":2,"code":"deprecated-shape-name","message":"old"}]
                """);
        assertEquals(List.of(new D2Problem(null, 2, 10, "unknown shape", 2, 14, false),
                new D2Problem(null, 3, 1, "careful", 5, 1, true)), problems);
    }

    public void testServerAnswers() {
        if (D2Executable.find() == null) {
            return;
        }
        D2LanguageServer server = D2LanguageServer.getInstance();
        List<D2Problem> good = server.check("a -> b\n", null);
        if (good == null) {
            return; // this d2 has no language server
        }
        assertEquals(List.of(), good);
        assertEquals(List.of(new D2Problem(null, 2, 10, "unknown shape \"nope\"", 2, 14, false)), server.check("a -> b\nc.shape: nope\n", null));
        // The same process answers again and again.
        for (int i = 0; i < 20; i++) {
            assertEquals(List.of(), server.check("a -> b" + i + "\n", null));
        }
    }

    public void testServerFindsImportsBesideTheFile() throws Exception {
        if (D2Executable.find() == null || D2LanguageServer.getInstance().check("a\n", null) == null) {
            return;
        }
        File dir = Files.createTempDirectory("d2-lsp").toFile();
        Files.writeString(new File(dir, "lib.d2").toPath(), "x: {\n  shape: circle\n}\n");
        File main = new File(dir, "main.d2"); // not written: the text comes from the editor
        assertEquals(List.of(), D2LanguageServer.getInstance().check("...@lib\ny\n", main));
        List<D2Problem> missing = D2LanguageServer.getInstance().check("...@nothing\ny\n", main);
        assertEquals(1, missing.size());
        assertEquals(1, missing.get(0).line());
    }

    private List<String> errors(String text) {
        myFixture.configureByText("a.d2", text);
        List<String> found = new ArrayList<>();
        for (HighlightInfo info : myFixture.doHighlighting(HighlightSeverity.ERROR)) {
            found.add(info.getText() + ": " + info.getDescription());
        }
        return found;
    }

    public void testEditorShowsTheSameErrorEitherWay() {
        if (D2Executable.find() == null) {
            return;
        }
        String text = "a -> b\nvars: {\n  v: 1\n}\nc: ${nothing}\n";
        List<String> withServer = errors(text);
        assertEquals(1, withServer.size());
        assertTrue(withServer.get(0), withServer.get(0).contains("could not resolve variable"));
        D2CheckCache.clear();
        D2Settings.get().useLanguageServer = false;
        List<String> withValidate = errors(text + "\n");
        assertEquals(1, withValidate.size());
        assertTrue(withValidate.get(0), withValidate.get(0).contains("could not resolve variable"));
    }

    public void testAnswerIsShared() {
        D2CheckCache.put("a -> b\n", null, List.of());
        assertEquals(List.of(), D2CheckCache.get("a -> b\n", null));
        assertNull(D2CheckCache.get("a -> c\n", null));
        assertNull(D2CheckCache.get("a -> b\n", new File("/somewhere")));
        List<D2Problem> problems = List.of(new D2Problem(null, 1, 1, "bad"));
        D2CheckCache.put("x", null, problems);
        assertTrue(D2CheckCache.hasErrors(D2CheckCache.get("x", null)));
        assertFalse(D2CheckCache.hasErrors(List.of(new D2Problem(null, 1, 1, "hm", 1, 2, true))));
    }

    /** Reaches the package-private conversion through the JSON the server sends. */
    private static final class D2LanguageServerAccess {
        static List<D2Problem> problems(String json) {
            return D2LanguageServer.problems(JsonParser.parseString(json).getAsJsonArray());
        }
    }
}
