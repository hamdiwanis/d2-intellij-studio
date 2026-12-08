package com.hamdiwanis.d2;

import com.hamdiwanis.d2.editing.D2BreadcrumbsProvider;
import com.hamdiwanis.d2.editing.D2SurroundDescriptor;
import com.intellij.application.options.CodeStyle;
import com.intellij.codeInsight.generation.surroundWith.SurroundWithHandler;
import com.intellij.codeInsight.template.impl.TemplateManagerImpl;
import com.intellij.openapi.actionSystem.IdeActions;
import com.intellij.psi.PsiElement;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Typing and editing: Enter, live templates, Surround With, Move Statement, Join Lines, selection, breadcrumbs. */
public class D2EditingTest extends BasePlatformTestCase {

    private void type(String before, String typed, String after) {
        myFixture.configureByText("a.d2", before);
        myFixture.type(typed);
        myFixture.checkResult(after);
    }

    private void action(String before, String actionId, String after) {
        myFixture.configureByText("a.d2", before);
        myFixture.performEditorAction(actionId);
        myFixture.checkResult(after);
    }

    // ---- indentation ----

    public void testIndentIsTwoSpaces() {
        myFixture.configureByText("a.d2", "a\n");
        assertEquals(2, CodeStyle.getIndentOptions(myFixture.getFile()).INDENT_SIZE);
    }

    public void testEnterBetweenBraces() {
        type("a: {<caret>}\n", "\n", "a: {\n  <caret>\n}\n");
    }

    public void testEnterBetweenNestedBraces() {
        type("a: {\n  b: {<caret>}\n}\n", "\n", "a: {\n  b: {\n    <caret>\n  }\n}\n");
    }

    public void testEnterAfterStatementKeepsLevel() {
        type("a: {\n  b<caret>\n}\n", "\n", "a: {\n  b\n  <caret>\n}\n");
        type("a<caret>\n", "\n", "a\n<caret>\n");
    }

    public void testEnterAfterOpeningBraceOfFilledMap() {
        type("a: {<caret>\n  b\n}\n", "\n", "a: {\n  <caret>\n  b\n}\n");
    }

    public void testEnterInArray() {
        type("a.class: [<caret>]\n", "\n", "a.class: [\n  <caret>\n]\n");
    }

    public void testTypingBraceOpensAndCloses() {
        type("a: <caret>\n", "{", "a: {<caret>}\n");
    }

    // ---- text blocks and block comments ----

    public void testEnterAfterBlockOpenerIndentsAndCloses() {
        type("a: |md<caret>", "\n", "a: |md\n  <caret>\n|");
    }

    public void testEnterAfterBlockOpenerInsideMap() {
        type("x: {\n  a: |md<caret>\n}\n", "\n", "x: {\n  a: |md\n    <caret>\n  |\n}\n");
    }

    public void testEnterAfterOpenerOfClosedBlockDoesNotCloseAgain() {
        type("a: |md<caret>\n  text\n|\n", "\n", "a: |md\n  <caret>\n  text\n|\n");
    }

    public void testEnterInsideBlockKeepsItsIndent() {
        type("x: {\n  a: |md\n    # Title<caret>\n  |\n}\n", "\n", "x: {\n  a: |md\n    # Title\n    <caret>\n  |\n}\n");
    }

    public void testTripleBarBlock() {
        type("a: |||ts<caret>", "\n", "a: |||ts\n  <caret>\n|||");
    }

    public void testEnterAfterCommentOpenerCloses() {
        type("\"\"\"<caret>", "\n", "\"\"\"\n<caret>\n\"\"\"");
        type("a\n\"\"\"\nnote<caret>\n\"\"\"\n", "\n", "a\n\"\"\"\nnote\n<caret>\n\"\"\"\n");
    }

    public void testEnterAfterClosedBlockIsOrdinary() {
        type("x: {\n  a: |md hi|<caret>\n}\n", "\n", "x: {\n  a: |md hi|\n  <caret>\n}\n");
    }

    // ---- live templates ----

    private String expand(String before, String abbreviation) {
        TemplateManagerImpl.setTemplateTesting(myFixture.getTestRootDisposable());
        myFixture.configureByText("a.d2", before);
        myFixture.type(abbreviation + "\t");
        // Compare without the trailing spaces of lines that only hold the caret.
        return myFixture.getEditor().getDocument().getText().replaceAll("[ \\t]+\\n", "\n");
    }

    public void testConnectionTemplate() {
        assertEquals("a -> b: label\n", expand("<caret>\n", "conn"));
    }

    public void testShapeTemplate() {
        assertEquals("name: Label {\n  shape: rectangle\n}\n", expand("<caret>\n", "shp"));
    }

    public void testTemplateIsIndentedInsideMap() {
        assertEquals("x: {\n  grid: {\n    grid-columns: 3\n\n  }\n}\n", expand("x: {\n  <caret>\n}\n", "grid"));
        assertEquals("x: {\n  table: {\n    shape: sql-table\n    id: int {constraint: primary-key}\n    name: varchar\n  }\n}\n",
                expand("x: {\n  <caret>\n}\n", "sql"));
    }

    public void testOtherTemplates() {
        assertEquals("classes: {\n  name: {\n    style.fill: \"#e0e0e0\"\n  }\n}\n", expand("<caret>\n", "cls"));
        assertEquals("flow: {\n  shape: sequence_diagram\n  alice -> bob: request\n  bob -> alice: response\n}\n", expand("<caret>\n", "seq"));
        assertEquals("vars: {\n  name: value\n}\n", expand("<caret>\n", "var"));
        assertEquals("note: |md\n  # Title\n|\n", expand("<caret>\n", "md"));
        assertEquals("layers: {\n  detail: {\n\n  }\n}\n", expand("<caret>\n", "layer"));
    }

    // ---- surround with ----

    public void testSurroundWithContainer() {
        myFixture.configureByText("a.d2", "a: {\n  <selection>b\n  c -> d: {\n    style.stroke: red\n  }</selection>\n  e\n}\n");
        SurroundWithHandler.invoke(getProject(), myFixture.getEditor(), myFixture.getFile(), new D2SurroundDescriptor().getSurrounders()[0]);
        myFixture.checkResult("a: {\n  <selection>container</selection>: {\n    b\n    c -> d: {\n      style.stroke: red\n    }\n  }\n  e\n}\n");
    }

    public void testSurroundNeedsWholeStatements() {
        myFixture.configureByText("a.d2", "a -<selection>> b\nc</selection>\n");
        assertEquals(0, new D2SurroundDescriptor().getElementsToSurround(myFixture.getFile(),
                myFixture.getEditor().getSelectionModel().getSelectionStart(), myFixture.getEditor().getSelectionModel().getSelectionEnd()).length);
    }

    // ---- move statement ----

    public void testMoveConnectionAboveContainer() {
        action("a: {\n  x\n}\nb -> <caret>c\nd\n", IdeActions.ACTION_MOVE_STATEMENT_UP_ACTION, "b -> c\na: {\n  x\n}\nd\n");
    }

    public void testMoveContainerDownFromAnyOfItsLines() {
        action("a: {\n  x\n<caret>}\nb -> c\nd\n", IdeActions.ACTION_MOVE_STATEMENT_DOWN_ACTION, "b -> c\na: {\n  x\n}\nd\n");
    }

    public void testMoveStaysInsideContainer() {
        action("a: {\n  x<caret>\n  y\n}\nb\n", IdeActions.ACTION_MOVE_STATEMENT_UP_ACTION, "a: {\n  x\n  y\n}\nb\n");
        action("a: {\n  x\n  y<caret>\n}\nb\n", IdeActions.ACTION_MOVE_STATEMENT_DOWN_ACTION, "a: {\n  x\n  y\n}\nb\n");
        action("a: {\n  x\n  y<caret>\n}\nb\n", IdeActions.ACTION_MOVE_STATEMENT_UP_ACTION, "a: {\n  y\n  x\n}\nb\n");
    }

    public void testMoveTextBlockAsOne() {
        action("a: |md\n  # T<caret>itle\n|\nb\n", IdeActions.ACTION_MOVE_STATEMENT_DOWN_ACTION, "b\na: |md\n  # Title\n|\n");
    }

    // ---- join lines ----

    public void testJoinStatements() {
        action("a<caret>\nb -> c\n", IdeActions.ACTION_EDITOR_JOIN_LINES, "a; b -> c\n");
    }

    public void testJoinIntoBraces() {
        action("a: {<caret>\n  b\n}\n", IdeActions.ACTION_EDITOR_JOIN_LINES, "a: {b\n}\n");
        action("a: {b<caret>\n}\n", IdeActions.ACTION_EDITOR_JOIN_LINES, "a: {b}\n");
    }

    public void testJoinInsideTextBlockIsPlain() {
        action("a: |md\n  one<caret>\n  two\n|\n", IdeActions.ACTION_EDITOR_JOIN_LINES, "a: |md\n  one two\n|\n");
    }

    // ---- extend selection ----

    public void testExtendSelection() {
        myFixture.configureByText("a.d2", "a: {\n  b<caret>b: \"some text\"\n  c\n}\nd\n");
        List<String> steps = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            myFixture.performEditorAction(IdeActions.ACTION_EDITOR_SELECT_WORD_AT_CARET);
            String selected = myFixture.getEditor().getSelectionModel().getSelectedText();
            if (selected != null && (steps.isEmpty() || !steps.get(steps.size() - 1).equals(selected))) {
                steps.add(selected);
            }
        }
        int content = -1;
        int map = -1;
        for (int i = 0; i < steps.size(); i++) {
            String step = steps.get(i);
            if (content < 0 && step.contains("bb: \"some text\"\n  c") && !step.contains("{")) {
                content = i;
            }
            if (map < 0 && step.trim().equals("{\n  bb: \"some text\"\n  c\n}")) {
                map = i;
            }
        }
        assertTrue(steps.toString(), steps.get(0).equals("bb"));
        assertTrue(steps.toString(), content > 0 && map > content);
    }

    public void testExtendSelectionInsideQuotes() {
        myFixture.configureByText("a.d2", "a: \"some te<caret>xt\"\n");
        List<String> steps = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            myFixture.performEditorAction(IdeActions.ACTION_EDITOR_SELECT_WORD_AT_CARET);
            steps.add(String.valueOf(myFixture.getEditor().getSelectionModel().getSelectedText()));
        }
        assertTrue(steps.toString(), steps.indexOf("some text") >= 0 && steps.indexOf("\"some text\"") > steps.indexOf("some text"));
    }

    // ---- breadcrumbs ----

    public void testBreadcrumbs() {
        myFixture.configureByText("a.d2", "cloud: AWS {\n  vpc.subnet: {\n    api -> d<caret>b: reads {\n      style.stroke: red\n    }\n  }\n}\n");
        D2BreadcrumbsProvider provider = new D2BreadcrumbsProvider();
        List<String> crumbs = new ArrayList<>();
        for (PsiElement element = myFixture.getFile().findElementAt(myFixture.getCaretOffset()); element != null; element = element.getParent()) {
            if (provider.acceptElement(element)) {
                crumbs.add(provider.getElementInfo(element));
            }
        }
        Collections.reverse(crumbs);
        assertEquals(List.of("cloud", "vpc.subnet", "api -> db"), crumbs);
    }
}
