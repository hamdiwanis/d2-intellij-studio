package com.hamdiwanis.d2;

import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.intellij.codeInsight.daemon.impl.HighlightInfo;
import com.intellij.lang.annotation.HighlightSeverity;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiReference;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import com.intellij.usageView.UsageInfo;

import java.util.Collection;
import java.util.List;

public class D2CodeInsightTest extends BasePlatformTestCase {

    // ---- name resolution ----

    public void testShapePathsAreRelativeToTheirContainer() {
        PsiFile file = myFixture.configureByText("a.d2", """
                db
                server: {
                  db
                  api -> db
                  _.db -> api
                  style.fill: red
                }
                server.api -> db
                """);
        List<String> paths = PsiTreeUtil.findChildrenOfType(file, D2KeySegment.class).stream()
                .map(s -> {
                    List<String> path = D2PsiUtil.shapePath(s);
                    return path == null ? "-" : String.join(".", path);
                })
                .toList();
        assertEquals(List.of("db", "server", "server.db", "server.api", "server.db", "-", "db", "server.api",
                "-", "-", "server", "server.api", "db"), paths);
    }

    public void testReferenceResolvesToFirstMention() {
        myFixture.configureByText("a.d2", """
                server: {
                  api
                }
                db
                server.a<caret>pi -> db
                """);
        PsiReference reference = myFixture.getFile().findReferenceAt(myFixture.getCaretOffset());
        assertNotNull(reference);
        PsiElement target = reference.resolve();
        assertInstanceOf(target, D2KeySegment.class);
        assertEquals("api", ((D2KeySegment) target).getName());
        assertEquals(myFixture.getFile().getText().indexOf("api"), target.getTextOffset());
    }

    public void testKeywordsAreNotReferences() {
        myFixture.configureByText("a.d2", "a.shape: circle\nb.sha<caret>pe: circle\n");
        assertNull(myFixture.getFile().findReferenceAt(myFixture.getCaretOffset()));
    }

    public void testFindUsages() {
        myFixture.configureByText("a.d2", """
                d<caret>b
                server: {
                  db
                }
                api -> db: reads
                db.shape: cylinder
                """);
        Collection<UsageInfo> usages = myFixture.findUsages(myFixture.getElementAtCaret());
        // The nested server.db is a different shape.
        assertEquals(2, usages.size());
    }

    public void testRenameFromUsage() {
        myFixture.configureByText("a.d2", """
                db
                server: {
                  db
                }
                api -> d<caret>b: reads
                db.shape: cylinder
                """);
        myFixture.renameElementAtCaret("main database");
        myFixture.checkResult("""
                main database
                server: {
                  db
                }
                api -> main database: reads
                main database.shape: cylinder
                """);
    }

    public void testRenameToNameThatNeedsQuotes() {
        myFixture.configureByText("a.d2", "a<caret> -> b\na.shape: circle\n");
        myFixture.renameElementAtCaret("a.b: c");
        myFixture.checkResult("\"a.b: c\" -> b\n\"a.b: c\".shape: circle\n");
    }

    public void testImportResolvesToFile() {
        myFixture.addFileToProject("models/user.d2", "user");
        myFixture.configureByText("a.d2", "x: @models/us<caret>er\n");
        PsiReference reference = myFixture.getFile().findReferenceAt(myFixture.getCaretOffset());
        assertNotNull(reference);
        PsiElement target = reference.resolve();
        assertInstanceOf(target, PsiFile.class);
        assertEquals("user.d2", ((PsiFile) target).getName());
    }

    // ---- completion ----

    public void testCompleteShapeValues() {
        myFixture.configureByText("a.d2", "a.shape: <caret>");
        myFixture.completeBasic();
        List<String> items = myFixture.getLookupElementStrings();
        assertNotNull(items);
        assertTrue(items.containsAll(List.of("circle", "cylinder", "sql-table", "sequence_diagram")));
        assertFalse(items.contains("cf-many"));
    }

    public void testCompleteArrowheadShapes() {
        myFixture.configureByText("a.d2", "a -> b: {\n  target-arrowhead: {\n    shape: <caret>\n  }\n}");
        myFixture.completeBasic();
        List<String> items = myFixture.getLookupElementStrings();
        assertNotNull(items);
        assertTrue(items.contains("cf-many"));
        assertFalse(items.contains("cylinder"));
    }

    public void testCompleteDashedValueReplacesWholeWord() {
        myFixture.configureByText("a.d2", "a.near: top-c<caret>");
        myFixture.completeBasic();
        myFixture.checkResult("a.near: top-center");
    }

    public void testCompleteStyleProperties() {
        myFixture.configureByText("a.d2", "a.style.<caret>");
        myFixture.completeBasic();
        List<String> items = myFixture.getLookupElementStrings();
        assertNotNull(items);
        assertTrue(items.containsAll(List.of("fill", "stroke", "opacity", "font-size")));
        assertFalse(items.contains("shape"));
    }

    public void testCompleteKeywordAddsColon() {
        myFixture.configureByText("a.d2", "a: {\n  direc<caret>\n}");
        myFixture.completeBasic();
        myFixture.checkResult("a: {\n  direction: <caret>\n}");
    }

    public void testCompleteDeclaredShapesInScope() {
        myFixture.configureByText("a.d2", "API Gateway\nserver: {\n  worker\n}\nx -> <caret>");
        myFixture.completeBasic();
        List<String> items = myFixture.getLookupElementStrings();
        assertNotNull(items);
        assertTrue(items.toString(), items.containsAll(List.of("API Gateway", "server")));
        assertFalse(items.contains("worker"));
        assertFalse(items.contains("shape"));
    }

    public void testCompleteNestedShapesAfterDot() {
        myFixture.configureByText("a.d2", "server: {\n  worker\n  queue\n}\nserver.wo<caret> -> x");
        myFixture.completeBasic();
        myFixture.checkResult("server: {\n  worker\n  queue\n}\nserver.worker -> x");
    }

    public void testCompleteClassNames() {
        myFixture.configureByText("a.d2", "classes: {\n  big: {width: 400}\n  warn: {style.fill: red}\n}\na.class: <caret>");
        myFixture.completeBasic();
        assertEquals(List.of("big", "warn"), myFixture.getLookupElementStrings());
    }

    // ---- highlighting, folding, commenting ----

    public void testNoErrorsOnValidFile() {
        myFixture.configureByText("a.d2", """
                vars: {
                  d2-config: {
                    layout-engine: elk
                  }
                }
                a: A {
                  shape: circle
                  style.fill: "#ff0000"
                }
                a -> b: hi ${greeting}
                """.replace("vars: {", "vars: {\n  greeting: hello"));
        List<HighlightInfo> problems = myFixture.doHighlighting(HighlightSeverity.WARNING);
        assertEquals(List.of(), problems);
    }

    public void testNamesAreColouredByWhatTheyStandFor() {
        String text = """
                vars: {
                  region: eu
                }
                classes: {
                  service: {style.fill: red}
                }
                api: Gateway {
                  class: service
                  inner.shape: circle
                }
                api -> db
                layers: {
                  detail: {
                    queue
                  }
                }
                """;
        myFixture.configureByText("a.d2", text);
        java.util.Map<String, String> colours = new java.util.TreeMap<>();
        for (HighlightInfo info : myFixture.doHighlighting()) {
            if (info.forcedTextAttributesKey != null && info.forcedTextAttributesKey.getExternalName().startsWith("D2_")) {
                String name = info.forcedTextAttributesKey.getExternalName();
                if (!name.equals("D2_KEYWORD")) {
                    colours.merge(name, text.substring(info.getStartOffset(), info.getEndOffset()), (a, b) -> a + "," + b);
                }
            }
        }
        assertEquals("{D2_BOARD=detail, D2_CLASS=service,service, D2_SHAPE=api,inner,api,db,queue}",
                colours.toString());
    }

    public void testEachVariableHasItsOwnColour() {
        String text = "vars: {\n  region: eu\n  zone: a\n  net.name: core\n}\nx: ${region} ${zone}\ny: \"${net.name} in ${region}\"\n";
        myFixture.configureByText("a.d2", text);
        java.util.Map<String, java.util.Set<java.awt.Color>> colours = new java.util.TreeMap<>();
        for (HighlightInfo info : myFixture.doHighlighting()) {
            if (info.forcedTextAttributes != null && info.forcedTextAttributes.getForegroundColor() != null) {
                colours.computeIfAbsent(text.substring(info.getStartOffset(), info.getEndOffset()), k -> new java.util.HashSet<>())
                        .add(info.forcedTextAttributes.getForegroundColor());
            }
        }
        assertEquals("[${net.name}, ${region}, ${zone}, name, net, region, zone]", colours.keySet().toString());
        colours.values().forEach(set -> assertEquals(1, set.size())); // the same wherever it is written
        assertEquals(colours.get("region"), colours.get("${region}"));
        assertEquals(colours.get("zone"), colours.get("${zone}"));
        assertEquals(colours.get("name"), colours.get("${net.name}"));
        assertFalse(colours.get("region").equals(colours.get("zone")));
        assertFalse(colours.get("region").equals(colours.get("name")));
    }

    public void testSyntaxErrorIsReported() {
        myFixture.configureByText("a.d2", "a -> \n");
        assertFalse(myFixture.doHighlighting(HighlightSeverity.ERROR).isEmpty());
    }

    public void testFolding() {
        myFixture.configureByText("a.d2", "a: {\n  b\n}\nc: |md\n  text\n|\nd: {e}\n");
        com.intellij.codeInsight.folding.CodeFoldingManager.getInstance(getProject()).updateFoldRegions(myFixture.getEditor());
        myFixture.doHighlighting();
        // The one-line map is not foldable.
        assertEquals(2, myFixture.getEditor().getFoldingModel().getAllFoldRegions().length);
    }

    public void testLineComment() {
        myFixture.configureByText("a.d2", "a -> b<caret>\n");
        myFixture.performEditorAction("CommentByLineComment");
        myFixture.checkResult("# a -> b\n");
    }

    public void testColorSwatch() {
        myFixture.configureByText("a.d2", "a.style.fill: \"#ff8000\"\na.style.stroke: red\na.label: \"#ffffff\"\n");
        com.hamdiwanis.d2.highlight.D2ColorProvider provider = new com.hamdiwanis.d2.highlight.D2ColorProvider();
        String text = myFixture.getFile().getText();
        assertEquals(new java.awt.Color(0xff, 0x80, 0x00), provider.getColorFrom(myFixture.getFile().findElementAt(text.indexOf("\"#ff8000\""))));
        assertEquals(java.awt.Color.RED, provider.getColorFrom(myFixture.getFile().findElementAt(text.indexOf("red"))));
        assertNull(provider.getColorFrom(myFixture.getFile().findElementAt(text.indexOf("\"#ffffff\""))));
    }
}
