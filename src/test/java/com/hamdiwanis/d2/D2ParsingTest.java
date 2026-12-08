package com.hamdiwanis.d2;

import com.hamdiwanis.d2.psi.D2Connection;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2Value;
import com.intellij.psi.PsiErrorElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/** The files in testData/valid are accepted by the real d2 compiler; the plugin's parser must accept them too. */
public class D2ParsingTest extends BasePlatformTestCase {

    private PsiFile parse(String text) {
        return myFixture.configureByText("test.d2", text);
    }

    private static List<String> errors(PsiFile file) {
        return PsiTreeUtil.findChildrenOfType(file, PsiErrorElement.class).stream()
                .map(e -> e.getErrorDescription() + " at offset " + e.getTextOffset())
                .collect(Collectors.toList());
    }

    private void assertNoErrors(String text) {
        PsiFile file = parse(text);
        assertEquals("Errors in:\n" + text, List.of(), errors(file));
    }

    public void testValidSamples() throws IOException {
        File[] files = new File("src/test/testData/valid").listFiles((dir, name) -> name.endsWith(".d2"));
        assertNotNull(files);
        assertTrue(files.length >= 6);
        for (File sample : files) {
            String text = Files.readString(sample.toPath(), StandardCharsets.UTF_8);
            PsiFile file = parse(text);
            assertEquals("Errors in " + sample.getName(), List.of(), errors(file));
        }
    }

    public void testArrowWithoutSpaces() {
        PsiFile file = parse("a->b");
        assertEquals(List.of(), errors(file));
        assertNotNull(PsiTreeUtil.findChildOfType(file, D2Connection.class));
        assertEquals(List.of("a", "b"), names(file));
    }

    public void testKeysWithSpacesAndDashes() {
        PsiFile file = parse("API Gateway -> my-db: uses");
        assertEquals(List.of(), errors(file));
        assertEquals(List.of("API Gateway", "my-db"), names(file));
    }

    public void testTwoStringsOnOneLineAreSeparate() {
        PsiFile file = parse("\"a\" -> \"b\": \"x \\\" y\"");
        assertEquals(List.of(), errors(file));
        assertEquals(List.of("a", "b"), names(file));
        assertEquals("\"x \\\" y\"", PsiTreeUtil.findChildOfType(file, D2Value.class).getText());
    }

    public void testUrlDecimalAndSentenceValues() {
        PsiFile file = parse("""
                a.icon: https://icons.terrastruct.com/a.b/c.svg#frag
                a.style.opacity: 0.4
                a: Hello, World: again # comment
                """);
        assertEquals(List.of(), errors(file));
        List<String> values = PsiTreeUtil.findChildrenOfType(file, D2Value.class).stream().map(D2Value::getText).toList();
        assertEquals(List.of("https://icons.terrastruct.com/a.b/c.svg#frag", "0.4", "Hello, World: again"), values);
    }

    public void testKeywordsInsideDottedPaths() {
        assertNoErrors("a.shape: circle\na.style.fill: red\nx.class: y\ndirection: down");
    }

    public void testNonAsciiText() {
        PsiFile file = parse("خادم -> قاعدة البيانات: يكتب");
        assertEquals(List.of(), errors(file));
        assertEquals(List.of("خادم", "قاعدة البيانات"), names(file));
    }

    public void testBlockStringContainingBraces() {
        assertNoErrors("a: |js\n  function f() { return {a: 1}; }\n|\nb -> c");
    }

    public void testBrokenStatementDoesNotBreakTheRest() {
        PsiFile file = parse("a -> \nb: {\n  : oops\n  c -> d\n}\ne -> f: ok\n");
        assertFalse(errors(file).isEmpty());
        Collection<D2Connection> connections = PsiTreeUtil.findChildrenOfType(file, D2Connection.class);
        List<String> texts = connections.stream().map(c -> c.getText().replaceAll("\\s+", " ").trim()).toList();
        assertTrue(texts.toString(), texts.contains("c -> d"));
        assertTrue(texts.toString(), texts.contains("e -> f"));
    }

    private static List<String> names(PsiFile file) {
        return PsiTreeUtil.findChildrenOfType(file, D2KeySegment.class).stream().map(D2KeySegment::getName).toList();
    }
}
