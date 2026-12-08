package com.hamdiwanis.d2;

import com.hamdiwanis.d2.injection.D2BlockInjector;
import com.hamdiwanis.d2.injection.D2BlockText;
import com.intellij.lang.injection.InjectedLanguageManager;
import com.intellij.psi.impl.source.tree.injected.InjectedLanguageEditorUtil;
import com.intellij.psi.PsiFile;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

/** The language named by a block string's tag is injected into its text. */
public class D2InjectionTest extends BasePlatformTestCase {

    /** The injected file at the caret, or null. The fixture answers with the injected file when the caret is in one. */
    private PsiFile injected(String text) {
        myFixture.configureByText("a.d2", text);
        PsiFile file = myFixture.getFile();
        return InjectedLanguageManager.getInstance(getProject()).isInjectedFragment(file) ? file : null;
    }

    private String hostText() {
        return InjectedLanguageEditorUtil.getTopLevelEditor(myFixture.getEditor()).getDocument().getText();
    }

    public void testParseOneLine() {
        D2BlockText block = D2BlockText.parse("|xml <a/> |");
        assertEquals("xml", block.tag());
        assertEquals(1, block.pieces().size());
        assertEquals("<a/>", block.pieces().get(0).range().substring("|xml <a/> |"));
    }

    public void testParseNotClosed() {
        assertNull(D2BlockText.parse("|md\n  # Title\n"));
        assertNull(D2BlockText.parse("\"text\""));
    }

    public void testXmlInjected() {
        PsiFile file = injected("a: |xml\n  <root>\n    <it<caret>em/>\n  </root>\n|\n");
        assertNotNull(file);
        assertEquals("XML", file.getLanguage().getID());
        assertEquals("<root>\n  <item/>\n</root>", file.getText());
    }

    public void testIndentOfTheDiagramIsNotPartOfTheText() {
        PsiFile file = injected("x: {\n  y: {\n    a: |||xml\n      <ro<caret>ot>\n\n        <item/>\n      </root>\n    |||\n  }\n}\n");
        assertNotNull(file);
        assertEquals("<root>\n\n  <item/>\n</root>", file.getText());
    }

    public void testMarkdownIsTheDefault() {
        PsiFile file = injected("a: |md\n  # Ti<caret>tle\n  text\n|\n");
        assertNotNull(file);
        assertEquals("Markdown", file.getLanguage().getID());
        assertEquals("# Title\ntext", file.getText());
        file = injected("a: |\n  # Ti<caret>tle\n|\n");
        assertNotNull(file);
        assertEquals("Markdown", file.getLanguage().getID());
    }

    public void testBacktickBlock() {
        PsiFile file = injected("a: |`xml <a>|<caret></a> `|\n");
        assertNotNull(file);
        assertEquals("<a>|</a>", file.getText());
    }

    public void testVariablesStayD2() {
        String text = "a: |go\n  x := ${count}\n  y := 1\n|";
        D2BlockText block = D2BlockText.parse(text.substring(3));
        StringBuilder seen = new StringBuilder();
        for (D2BlockText.Piece piece : block.pieces()) {
            seen.append(piece.prefix()).append(piece.range().substring(text.substring(3))).append(piece.suffix());
        }
        assertEquals("x := count\ny := 1", seen.toString());
        myFixture.configureByText("a.d2", "vars: {\n  count: 3\n}\na: |md\n  There are ${co<caret>unt} items\n|\n");
        assertNotNull(myFixture.getFile().findReferenceAt(myFixture.getCaretOffset()));
    }

    public void testUnknownTagAndOpenBlockAreLeftAlone() {
        assertNull(injected("a: |nosuchlanguage\n  te<caret>xt\n|\n"));
        assertNull(injected("a: |xml\n  <a<caret>/>\n"));
        assertNull(D2BlockInjector.language("nosuchlanguage"));
    }

    public void testTypingInsideGoesToTheDiagram() {
        myFixture.configureByText("a.d2", "a: |xml\n  <root><caret></root>\n|\n");
        myFixture.type("text");
        assertEquals("a: |xml\n  <root>text</root>\n|\n", hostText());
    }

    public void testEnterKeepsTheIndentInMarkdown() {
        myFixture.configureByText("a.d2", "x: {\n  a: |md\n    # Title<caret>\n  |\n}\n");
        myFixture.type("\n");
        assertEquals("x: {\n  a: |md\n    # Title\n    \n  |\n}\n", hostText());
    }
}
