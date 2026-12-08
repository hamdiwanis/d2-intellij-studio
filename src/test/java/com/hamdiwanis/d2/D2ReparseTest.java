package com.hamdiwanis.d2;

import com.hamdiwanis.d2.psi.D2Block;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.editor.Document;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiErrorElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiFileFactory;
import com.intellij.psi.impl.DebugUtil;
import com.intellij.psi.impl.source.tree.LazyParseableElement;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Random;

/** Maps are parsed when looked into and parsed again on their own when edited; the tree must come out the same as a full parse. */
public class D2ReparseTest extends BasePlatformTestCase {

    private static final String TEXT = "a: {\n  shape: circle\n  inner: {\n    x -> y\n  }\n}\nb: Label {\n  style.fill: red\n}\nc -> d\n";

    private String fresh(String text) {
        PsiFile file = PsiFileFactory.getInstance(getProject()).createFileFromText("fresh.d2", D2Language.INSTANCE, text);
        return DebugUtil.psiToString(file, true, false);
    }

    private void edit(Runnable change) {
        WriteCommandAction.runWriteCommandAction(getProject(), change);
        PsiDocumentManager.getInstance(getProject()).commitAllDocuments();
    }

    public void testMapsAreParsedWhenLookedInto() {
        PsiFile file = myFixture.configureByText("a.d2", TEXT);
        List<D2Declaration> top = PsiTreeUtil.getChildrenOfTypeAsList(file, D2Declaration.class);
        D2Block block = top.get(0).getBlock();
        assertNotNull(block);
        LazyParseableElement node = (LazyParseableElement) block.getNode();
        assertFalse(node.isParsed());
        assertEquals(2, PsiTreeUtil.getChildrenOfTypeAsList(block, D2Declaration.class).size());
        assertTrue(node.isParsed());
        assertNull(PsiTreeUtil.findChildOfType(file, PsiErrorElement.class));
    }

    public void testEditInsideAMapKeepsTheRestOfTheTree() {
        PsiFile file = myFixture.configureByText("a.d2", TEXT);
        Document document = myFixture.getEditor().getDocument();
        List<D2Declaration> before = PsiTreeUtil.getChildrenOfTypeAsList(file, D2Declaration.class);
        D2Declaration a = before.get(0);
        D2Declaration b = before.get(1);
        b.getBlock().getFirstChild(); // parsed, so that it could be thrown away
        edit(() -> document.insertString(TEXT.indexOf("circle"), "big "));
        List<D2Declaration> after = PsiTreeUtil.getChildrenOfTypeAsList(file, D2Declaration.class);
        // Only the map that was edited was parsed again: the statements around it are the very same objects.
        assertSame(a, after.get(0));
        assertSame(b, after.get(1));
        assertTrue(a.isValid() && b.isValid() && b.getBlock().isValid());
        assertEquals(fresh(document.getText()), DebugUtil.psiToString(file, true, false));
    }

    public void testBraceTypedAndRemoved() {
        PsiFile file = myFixture.configureByText("a.d2", TEXT);
        Document document = myFixture.getEditor().getDocument();
        int inside = TEXT.indexOf("x -> y");
        edit(() -> document.insertString(inside, "{"));
        assertEquals(fresh(document.getText()), DebugUtil.psiToString(file, true, false));
        assertNotNull(PsiTreeUtil.findChildOfType(file, PsiErrorElement.class));
        edit(() -> document.deleteString(inside, inside + 1));
        assertEquals(TEXT, document.getText());
        assertEquals(fresh(TEXT), DebugUtil.psiToString(file, true, false));
        assertNull(PsiTreeUtil.findChildOfType(file, PsiErrorElement.class));
        int close = TEXT.lastIndexOf("}");
        edit(() -> document.deleteString(close, close + 1));
        assertEquals(fresh(document.getText()), DebugUtil.psiToString(file, true, false));
    }

    public void testUnclosedBlockStringInsideAMap() {
        PsiFile file = myFixture.configureByText("a.d2", TEXT);
        Document document = myFixture.getEditor().getDocument();
        edit(() -> document.insertString(TEXT.indexOf("shape: circle"), "note: |md\n  text { \n  "));
        assertEquals(fresh(document.getText()), DebugUtil.psiToString(file, true, false));
    }

    /** Many small edits to real diagrams: after each one the tree is what a parse from scratch gives. */
    public void testRandomEditsMatchAFullParse() throws Exception {
        File[] samples = new File("src/test/testData/valid").listFiles((dir, name) -> name.endsWith(".d2"));
        assertNotNull(samples);
        String[] inserts = {"x", " ", "\n", "{", "}", "{}", "|", ":", ";", "a: {\n  b\n}\n", "-> q", "\"", "[", "]", "#", "${v}", "."};
        Random random = new Random(7);
        for (File sample : samples) {
            String text = Files.readString(sample.toPath(), StandardCharsets.UTF_8);
            PsiFile file = myFixture.configureByText(sample.getName(), text);
            Document document = myFixture.getEditor().getDocument();
            for (int i = 0; i < 80; i++) {
                int length = document.getTextLength();
                int offset = length == 0 ? 0 : random.nextInt(length);
                boolean delete = length > 0 && random.nextInt(3) == 0;
                String insert = inserts[random.nextInt(inserts.length)];
                edit(() -> {
                    if (delete) {
                        document.deleteString(offset, Math.min(length, offset + 1 + random.nextInt(3)));
                    } else {
                        document.insertString(offset, insert);
                    }
                });
                String expected = fresh(document.getText());
                String actual = DebugUtil.psiToString(file, true, false);
                if (!expected.equals(actual)) {
                    assertEquals(sample.getName() + " after edit " + i + " at " + offset + "\n" + document.getText(), expected, actual);
                }
            }
        }
    }
}
