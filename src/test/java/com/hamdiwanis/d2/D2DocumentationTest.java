package com.hamdiwanis.d2;

import com.hamdiwanis.d2.documentation.D2DocumentationProvider;
import com.hamdiwanis.d2.hints.D2RangeHintsProvider;
import com.hamdiwanis.d2.hints.D2VariableHintsProvider;
import com.intellij.codeInsight.hints.declarative.CollapseState;
import com.intellij.codeInsight.hints.declarative.CollapsiblePresentationTreeBuilder;
import com.intellij.codeInsight.hints.declarative.HintFormat;
import com.intellij.codeInsight.hints.declarative.InlayActionData;
import com.intellij.codeInsight.hints.declarative.InlayHintsProvider;
import com.intellij.codeInsight.hints.declarative.InlayPayload;
import com.intellij.codeInsight.hints.declarative.InlayPosition;
import com.intellij.codeInsight.hints.declarative.InlayTreeSink;
import com.intellij.codeInsight.hints.declarative.InlineInlayPosition;
import com.intellij.codeInsight.hints.declarative.PresentationTreeBuilder;
import com.intellij.codeInsight.hints.declarative.SharedBypassCollector;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/** Quick Documentation and inlay hints. */
public class D2DocumentationTest extends BasePlatformTestCase {

    private final D2DocumentationProvider provider = new D2DocumentationProvider();

    /** The documentation shown with the caret where {@code <caret>} is, or null. */
    private String doc(String text) {
        return doc("a.d2", text);
    }

    private String doc(String fileName, String text) {
        myFixture.configureByText(fileName, text);
        int offset = myFixture.getCaretOffset();
        PsiFile file = myFixture.getFile();
        PsiElement context = file.findElementAt(offset);
        PsiElement target = provider.getCustomDocumentationElement(myFixture.getEditor(), file, context, offset);
        if (target == null) {
            try {
                target = myFixture.getElementAtCaret();
            } catch (AssertionError noElement) {
                return null;
            }
        }
        return provider.generateDoc(target, context);
    }

    private static void assertHas(String doc, String... parts) {
        assertNotNull("no documentation", doc);
        for (String part : parts) {
            assertTrue("'" + part + "' not in: " + doc, doc.contains(part));
        }
    }

    // ---- keywords ----

    public void testStylePropertyWithRange() {
        String doc = doc("a.style.opa<caret>city: 0.4\n");
        assertHas(doc, "<b>opacity</b>", "style property", "0 to 1", "https://d2lang.com/tour/style/");
    }

    public void testDocumentationFromTheValue() {
        assertHas(doc("a.style.opacity: 0.<caret>4\n"), "<b>opacity</b>", "0 to 1");
        String shape = doc("a.shape: cyl<caret>inder\n");
        assertHas(shape, "<b>shape</b>", "cylinder", "sql-table", "https://d2lang.com/tour/shapes/");
        assertFalse(shape, shape.contains("sql_table"));
    }

    public void testKeywordInsideMap() {
        assertHas(doc("a: {\n  direc<caret>tion: right\n}\n"), "<b>direction</b>", "up, down, right, left");
        assertHas(doc("a: {\n  style: {\n    sha<caret>dow: true\n  }\n}\n"), "<b>shadow</b>", "true or false");
    }

    public void testArrowheadShapeHasItsOwnValues() {
        String doc = doc("a -> b: {\n  target-arrowhead: {\n    sha<caret>pe: diamond\n  }\n}\n");
        assertHas(doc, "arrowhead", "cf-many");
        assertFalse(doc, doc.contains("cylinder"));
    }

    public void testConfigKeys() {
        assertHas(doc("vars: {\n  d2-config: {\n    layout-en<caret>gine: elk\n  }\n}\n"), "<b>layout-engine</b>", "configuration", "dagre, elk, tala");
        assertHas(doc("vars: {\n  d2-con<caret>fig: {\n    sketch: true\n  }\n}\n"), "<b>d2-config</b>");
        assertHas(doc("va<caret>rs: {\n  x: 1\n}\n"), "<b>vars</b>", "https://d2lang.com/tour/vars/");
    }

    public void testVariableNamedLikeAKeywordIsAVariable() {
        String doc = doc("vars: {\n  sha<caret>pe: round\n}\na: ${shape}\n");
        assertHas(doc, "variable <b>shape</b>", "round");
        assertFalse(doc, doc.contains("The kind of shape"));
    }

    public void testBoardKeywords() {
        assertHas(doc("lay<caret>ers: {\n  x: {\n    a\n  }\n}\n"), "<b>layers</b>", "https://d2lang.com/tour/layers/");
    }

    public void testCompletionItemDocumentation() {
        myFixture.configureByText("a.d2", "a.style.fi<caret>\n");
        PsiElement position = myFixture.getFile().findElementAt(myFixture.getCaretOffset() - 1);
        PsiElement element = provider.getDocumentationElementForLookupItem(getPsiManager(), "fill", position);
        assertNotNull(element);
        assertHas(provider.generateDoc(element, position), "<b>fill</b>", "background colour");
        assertNull(provider.getDocumentationElementForLookupItem(getPsiManager(), "my shape", position));
    }

    // ---- names ----

    public void testShape() {
        String doc = doc("""
                server: Backend {
                  shape: cylinder
                  link: https://example.com
                }
                server.class: [big; warn]
                server.style.fill: red
                api -> ser<caret>ver: calls
                """);
        assertHas(doc, "shape <b>server</b>", "Label:", "Backend", "Shape:", "cylinder", "Class:", "[big; warn]",
                "Link:", "https://example.com", "Declared in:", "a.d2, line 1", "Mentioned:", "4 times");
        assertFalse(doc, doc.contains("calls"));
    }

    public void testNestedShapeAndLaterLabelWins() {
        String doc = doc("server: {\n  api: Old\n}\nserver.api.label: New <b>\nx -> server.a<caret>pi\n");
        assertHas(doc, "shape <b>server.api</b>", "New &lt;b&gt;");
        assertFalse(doc, doc.contains("Old"));
    }

    public void testShapeOnABoard() {
        assertHas(doc("layers: {\n  detail: {\n    d<caret>b: Store\n  }\n}\n"), "shape <b>db</b>", "Store", "Board:", "layers.detail");
    }

    public void testVariable() {
        assertHas(doc("vars: {\n  region: eu\n}\na: in ${reg<caret>ion}\n"), "variable <b>region</b>", "Value:", "eu");
        assertHas(doc("vars: {\n  net: {\n    cidr: 10.0.0.0/8\n    name: core\n  }\n}\na: ${n<caret>et.name}\n"),
                "variable <b>net</b>", "Entries:", "cidr: 10.0.0.0/8", "name: core");
        assertHas(doc("vars: {\n  net: {\n    name: core\n  }\n}\na: ${net.na<caret>me}\n"), "variable <b>net.name</b>", "core");
    }

    public void testClass() {
        assertHas(doc("classes: {\n  warn: {\n    style.fill: red\n    shape: hexagon\n  }\n}\na.class: wa<caret>rn\n"),
                "class <b>warn</b>", "Sets:", "style.fill: red", "shape: hexagon");
    }

    public void testBoard() {
        assertHas(doc("a.link: layers.det<caret>ail\nlayers: {\n  detail: {\n    x\n  }\n}\n"), "layer <b>detail</b>", "line 3");
        assertHas(doc("scenarios: {\n  out<caret>age: {\n    x\n  }\n}\n"), "scenario <b>outage</b>");
    }

    public void testImportedShapeShowsWhatTheImporterAdds() {
        myFixture.addFileToProject("lib.d2", "server: Backend\n");
        String doc = doc("main.d2", "...@lib\nserver.shape: cylinder\nx -> ser<caret>ver\n");
        assertHas(doc, "shape <b>server</b>", "Backend", "cylinder", "lib.d2, line 1");
    }

    public void testQuickNavigateInfo() {
        myFixture.configureByText("a.d2", "server: {\n  api: Public <API>\n}\nx -> server.a<caret>pi\n");
        PsiElement target = myFixture.getElementAtCaret();
        assertEquals("shape server.api: Public &lt;API&gt;", provider.getQuickNavigateInfo(target, null));
    }

    public void testNothingForPlainLabels() {
        assertNull(doc("a: some la<caret>bel\n"));
    }

    // ---- hints ----

    /** Collects hints as {@code offset:text}. */
    private List<String> hints(InlayHintsProvider hintsProvider, String text) {
        myFixture.configureByText("a.d2", text);
        List<String> hints = new ArrayList<>();
        InlayTreeSink sink = new InlayTreeSink() {
            @Override
            public void addPresentation(@NotNull InlayPosition position, List<InlayPayload> payloads, String tooltip,
                                        @NotNull HintFormat hintFormat,
                                        @NotNull Function1<? super PresentationTreeBuilder, Unit> builder) {
                StringBuilder shown = new StringBuilder();
                builder.invoke(new PresentationTreeBuilder() {
                    @Override
                    public void list(@NotNull Function1<? super PresentationTreeBuilder, Unit> inner) {
                        inner.invoke(this);
                    }

                    @Override
                    public void collapsibleList(@NotNull CollapseState state,
                                                @NotNull Function1<? super CollapsiblePresentationTreeBuilder, Unit> expanded,
                                                @NotNull Function1<? super CollapsiblePresentationTreeBuilder, Unit> collapsed) {
                    }

                    @Override
                    public void text(@NotNull String part, InlayActionData actionData) {
                        shown.append(part);
                    }

                    @Override
                    public void clickHandlerScope(@NotNull InlayActionData actionData,
                                                  @NotNull Function1<? super PresentationTreeBuilder, Unit> inner) {
                        inner.invoke(this);
                    }
                });
                hints.add(((InlineInlayPosition) position).getOffset() + ":" + shown);
            }

            @Override
            public void whenOptionEnabled(@NotNull String optionId, @NotNull Function0<Unit> block) {
                block.invoke();
            }
        };
        SharedBypassCollector collector = (SharedBypassCollector) hintsProvider.createCollector(myFixture.getFile(), myFixture.getEditor());
        assertNotNull(collector);
        for (PsiElement element : PsiTreeUtil.findChildrenOfType(myFixture.getFile(), PsiElement.class)) {
            collector.collectFromElement(element, sink);
        }
        return hints;
    }

    public void testVariableHints() {
        String text = """
                vars: {
                  region: eu
                  net: {
                    name: core
                  }
                }
                a: in ${region} on ${net.name}
                b: "${region}"
                c: '${region}'
                d: ${net}
                e: ${missing}
                """;
        int a = text.indexOf("${region}") + "${region}".length();
        int name = text.indexOf("${net.name}") + "${net.name}".length();
        int b = text.indexOf("\"${region}") + "\"${region}".length();
        assertEquals(List.of(a + ":= eu", name + ":= core", b + ":= eu"), hints(new D2VariableHintsProvider(), text));
    }

    public void testVariableHintUsesTheLastAssignment() {
        String text = "vars: {\n  x: one\n}\nvars.x: two\na: ${x}\n";
        assertEquals(List.of((text.length() - 1) + ":= two"), hints(new D2VariableHintsProvider(), text));
    }

    public void testVariableHintLeavesOutAddresses() {
        String text = "vars: {\n  logo: \"https://example.com/logo.svg\"\n  name: core\n}\na: ${name} {icon: ${logo}}\n";
        assertEquals(List.of((text.indexOf("${name}") + 7) + ":= core"), hints(new D2VariableHintsProvider(), text));
    }

    public void testRangeHints() {
        String text = "a.style.opacity: 0.4\na.style: {\n  stroke-width: 2\n  border-radius: 4\n}\na.width: 100\nvars: {\n  opacity: 3\n}\n";
        int opacity = text.indexOf("0.4") + 3;
        int width = text.indexOf("stroke-width: 2") + "stroke-width: 2".length();
        assertEquals(List.of(opacity + ":0..1", width + ":0..15"), hints(new D2RangeHintsProvider(), text));
    }

    public void testCompleteBoundsOfARange() {
        myFixture.configureByText("a.d2", "a.style.font-size: <caret>\n");
        myFixture.completeBasic();
        assertEquals(List.of("8", "100"), myFixture.getLookupElementStrings());
    }
}
