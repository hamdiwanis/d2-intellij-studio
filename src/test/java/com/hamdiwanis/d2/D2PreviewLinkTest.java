package com.hamdiwanis.d2;

import com.hamdiwanis.d2.actions.D2CreateFileAction;
import com.hamdiwanis.d2.editor.D2PreviewLink;
import com.hamdiwanis.d2.exec.D2Executable;
import com.hamdiwanis.d2.exec.D2Runner;
import com.intellij.codeInsight.daemon.GutterMark;
import com.intellij.ide.fileTemplates.FileTemplate;
import com.intellij.ide.fileTemplates.FileTemplateManager;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiErrorElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

import java.util.ArrayList;
import java.util.List;

/** Preview and editor together: IDs of shapes, boards, gutter icons, file templates. */
public class D2PreviewLinkTest extends BasePlatformTestCase {

    private static final String BOARDS = """
            x: {
              a: Hello
              "b.c"
              a -> "b.c": go
            }
            y -> x.a
            y -> x.a: again
            layers: {
              one: {
                p -> q
                steps: {
                  s1: {
                    r
                  }
                }
              }
            }
            scenarios: {
              alt: {
                x.a.style.fill: red
                z
              }
            }
            """;

    private D2PreviewLink.Place at(String marker) {
        PsiFile file = myFixture.configureByText("a.d2", BOARDS);
        return D2PreviewLink.at(file, BOARDS.indexOf(marker));
    }

    private int find(List<String> board, String id) {
        PsiFile file = myFixture.configureByText("a.d2", BOARDS);
        PsiElement element = D2PreviewLink.find(file, board, id);
        return element == null ? -1 : element.getTextOffset();
    }

    public void testIdAndPath() {
        assertEquals("x.\"b.c\".d", D2PreviewLink.id(List.of("x", "b.c", "d")));
        assertEquals(List.of("x", "b.c", "d"), D2PreviewLink.path("x.\"b.c\".d"));
        assertEquals("layers.one.steps.s1", D2PreviewLink.target(List.of("layers", "one", "steps", "s1")));
        assertEquals("", D2PreviewLink.target(List.of()));
    }

    public void testBoards() {
        PsiFile file = myFixture.configureByText("a.d2", BOARDS);
        assertEquals(List.of(List.of("layers", "one"), List.of("layers", "one", "steps", "s1"), List.of("scenarios", "alt")),
                D2PreviewLink.boards(file));
    }

    public void testCaretOnShape() {
        assertEquals(new D2PreviewLink.Place(List.of(), "x.a"), at("a: Hello"));
        assertEquals(new D2PreviewLink.Place(List.of(), "x.\"b.c\""), at("\"b.c\"\n"));
        assertEquals(new D2PreviewLink.Place(List.of(), "y"), at("y -> x.a\n"));
    }

    public void testCaretInsideAShapeOrABoard() {
        assertEquals(new D2PreviewLink.Place(List.of(), "x"), at("-> \"b.c\": go"));
        assertEquals(new D2PreviewLink.Place(List.of("layers", "one"), "p"), at("p -> q"));
        assertEquals(new D2PreviewLink.Place(List.of("layers", "one", "steps", "s1"), "r"), at("r\n"));
        // A scenario shows the shapes of the board it builds on under the same IDs.
        assertEquals(new D2PreviewLink.Place(List.of("scenarios", "alt"), "x.a"), at("style.fill: red"));
        assertNull(at("layers: {").id());
    }

    public void testFindShape() {
        assertEquals(BOARDS.indexOf("a: Hello"), find(List.of(), "x.a"));
        assertEquals(BOARDS.indexOf("\"b.c\""), find(List.of(), "x.\"b.c\""));
        assertEquals(BOARDS.indexOf("x: {"), find(List.of(), "X"));
        assertEquals(BOARDS.indexOf("p -> q"), find(List.of("layers", "one"), "p"));
        assertEquals(-1, find(List.of(), "p"));
        assertEquals(BOARDS.indexOf("a: Hello"), find(List.of("scenarios", "alt"), "x.a"));
        assertEquals(BOARDS.indexOf("z\n"), find(List.of("scenarios", "alt"), "z"));
    }

    public void testFindConnection() {
        assertEquals(BOARDS.indexOf("-> \"b.c\": go"), find(List.of(), "x.(a -> \"b.c\")[0]"));
        assertEquals(BOARDS.indexOf("-> x.a\n"), find(List.of(), "(y -> x.a)[0]"));
        assertEquals(BOARDS.indexOf("-> x.a: again"), find(List.of(), "(y -> x.a)[1]"));
        assertEquals(-1, find(List.of(), "(y -> x.a)[2]"));
        assertEquals(-1, find(List.of(), "(y <- x.a)[0]"));
        assertEquals(BOARDS.indexOf("-> q"), find(List.of("layers", "one"), "(p -> q)[0]"));
    }

    public void testRenderOneBoard() {
        if (D2Executable.find() == null) {
            return;
        }
        // d2 refuses a diagram with several boards on stdout unless one is named.
        D2Runner.Result root = D2Runner.renderSvg(BOARDS, null, null, true);
        assertTrue(root.errorText(), root.ok());
        D2Runner.Result layer = D2Runner.renderSvg(BOARDS, null, null, true, "layers.one");
        assertTrue(layer.errorText(), layer.ok());
        assertFalse(root.stdout().equals(layer.stdout()));
    }

    public void testGutterIcons() {
        myFixture.configureByText("a.d2", "a.shape: cylinder\nb: {\n  shape: \"diamond\"\n}\nc.shape: ${kind}\nd.icon: ${pic}\ne.label: x\n");
        List<String> tips = new ArrayList<>();
        for (GutterMark mark : myFixture.findAllGutters()) {
            tips.add(mark.getTooltipText());
        }
        assertEquals(List.of("Shape: cylinder", "Shape: diamond"), tips);
    }

    public void testLocalIconInGutter() throws Exception {
        myFixture.addFileToProject("pic.svg", "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"64\" height=\"32\"><rect width=\"64\" height=\"32\"/></svg>");
        PsiFile file = myFixture.addFileToProject("icons.d2", "a.icon: pic.svg\nb.icon: missing.svg\n");
        myFixture.configureFromExistingVirtualFile(file.getVirtualFile());
        // The picture is read in the background; the gutter shows it once it is there.
        javax.swing.Icon icon = null;
        for (int i = 0; i < 100 && icon == null; i++) {
            icon = com.hamdiwanis.d2.gutter.D2IconCache.get("pic.svg", getProject(), file.getVirtualFile());
            if (icon == null) {
                Thread.sleep(50);
            }
        }
        assertNotNull("the picture was not loaded", icon);
        List<GutterMark> marks = myFixture.findAllGutters();
        assertEquals(1, marks.size());
        assertEquals("Icon: pic.svg", marks.get(0).getTooltipText());
        assertTrue(marks.get(0).getIcon().getIconWidth() <= 16 && marks.get(0).getIcon().getIconWidth() > 1);
    }

    public void testFileTemplatesAreValidD2() throws Exception {
        for (String[] template : D2CreateFileAction.TEMPLATES) {
            FileTemplate found = FileTemplateManager.getInstance(getProject()).getInternalTemplate(template[1]);
            assertEquals("d2", found.getExtension());
            String text = found.getText(FileTemplateManager.getInstance(getProject()).getDefaultProperties());
            PsiFile file = myFixture.configureByText("t.d2", text);
            assertNull(template[1], PsiTreeUtil.findChildOfType(file, PsiErrorElement.class));
            if (D2Executable.find() != null && !text.isBlank()) {
                D2Runner.Result result = D2Runner.validate(text, null);
                assertTrue(template[1] + ": " + result.errorText(), result.ok());
            }
        }
    }
}
