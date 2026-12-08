package com.hamdiwanis.d2;

import com.intellij.codeInsight.intention.IntentionAction;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

import java.util.List;

/** The Alt-Enter intentions: each rewrites the text and must leave a file that still says the same. */
public class D2IntentionTest extends BasePlatformTestCase {

    private void intention(String before, String name, String after) {
        myFixture.configureByText("a.d2", before);
        IntentionAction action = myFixture.findSingleIntention(name);
        myFixture.checkPreviewAndLaunchAction(action);
        myFixture.checkResult(after);
    }

    private void none(String text, String name) {
        myFixture.configureByText("a.d2", text);
        List<IntentionAction> found = myFixture.filterAvailableIntentions(name);
        assertTrue("Not expected here: " + name, found.isEmpty());
    }

    // ---- keys ----

    public void testNestKey() {
        intention("a.<caret>b.c: x\n", "Convert to nested map", "a: {\n  b.c: x\n}\n");
    }

    public void testNestKeyWithMap() {
        intention("x: {\n  a<caret>.b: {\n    shape: circle\n  }\n}\n", "Convert to nested map",
                "x: {\n  a: {\n    b: {\n      shape: circle\n    }\n  }\n}\n");
    }

    public void testNestKeyNeedsTwoKeys() {
        none("a<caret>: x\n", "Convert to nested map");
        none("_.a<caret>: x\n", "Convert to nested map");
    }

    public void testFlattenKey() {
        intention("a<caret>: {\n  b: x\n}\n", "Convert to dotted key", "a.b: x\n");
    }

    public void testFlattenKeyWithMap() {
        intention("x: {\n  a<caret>: {\n    b: {\n      shape: circle\n    }\n  }\n}\n", "Convert to dotted key",
                "x: {\n  a.b: {\n    shape: circle\n  }\n}\n");
    }

    public void testFlattenKeyNeedsOneChild() {
        none("a<caret>: {\n  b: x\n  c\n}\n", "Convert to dotted key");
        none("a<caret>: Label {\n  b: x\n}\n", "Convert to dotted key");
        none("a<caret>: {\n  b -> c\n}\n", "Convert to dotted key");
    }

    public void testNestThenFlattenIsTheSame() {
        intention("a.<caret>b: x\n", "Convert to nested map", "a: {\n  b: x\n}\n");
        myFixture.getEditor().getCaretModel().moveToOffset(0);
        myFixture.launchAction(myFixture.findSingleIntention("Convert to dotted key"));
        myFixture.checkResult("a.b: x\n");
    }

    // ---- merge ----

    public void testMergeDottedIntoMap() {
        intention("a: {\n  shape: circle\n}\nb\na<caret>.style.fill: red\n", "Merge into the first 'a'",
                "a: {\n  shape: circle\n  style.fill: red\n}\nb\n");
    }

    public void testMergeMapIntoPlainShape() {
        intention("a: Server\nb\na<caret>: {\n  shape: circle\n  style: {\n    fill: red\n  }\n}\n", "Merge into the first 'a'",
                "a: Server {\n  shape: circle\n  style: {\n    fill: red\n  }\n}\nb\n");
    }

    public void testMergeIntoOneLineMap() {
        intention("a: {shape: circle}\na<caret>.b: x\n", "Merge into the first 'a'", "a: {\n  shape: circle\n  b: x\n}\n");
    }

    public void testMergeNeedsAnEarlierDeclaration() {
        none("a<caret>.style.fill: red\na: {\n  shape: circle\n}\n", "Merge into the first");
        none("a\nb<caret>.c: x\n", "Merge into the first");
    }

    // ---- connections ----

    public void testFlipArrow() {
        intention("a -<caret>> b: calls\n", "Flip arrow direction", "a <- b: calls\n");
        intention("a <-<caret>- b\n", "Flip arrow direction", "a --> b\n");
    }

    public void testFlipArrowInChainTakesTheOneBeforeTheCaret() {
        intention("a -> b -> c<caret>\n", "Flip arrow direction", "a -> b <- c\n");
    }

    public void testFlipArrowNotForLinesOrEdgeReferences() {
        none("a -<caret>- b\n", "Flip arrow direction");
        none("a <-<caret>> b\n", "Flip arrow direction");
        none("a -> b\n(a -<caret>> b)[0].style.stroke: red\n", "Flip arrow direction");
    }

    public void testSplitChain() {
        intention("x: {\n  a -<caret>> b <- c: next {\n    style.stroke: red\n  }\n}\n", "Split into separate connections",
                "x: {\n  a -> b: next {\n    style.stroke: red\n  }\n  b <- c: next {\n    style.stroke: red\n  }\n}\n");
    }

    public void testSplitChainNeedsAChain() {
        none("a -<caret>> b\n", "Split into separate connections");
    }

    // ---- variables ----

    public void testExtractVariableCreatesVars() {
        intention("a.style.fill: \"#f<caret>00\"\n", "Extract value to a variable",
                "vars: {\n  fill: \"#f00\"\n}\na.style.fill: ${fill}\n");
    }

    public void testExtractVariableAddsToVarsWithAFreeName() {
        intention("vars: {\n  fill: blue\n}\na.style.fill: re<caret>d\n", "Extract value to a variable",
                "vars: {\n  fill: blue\n  fill-2: red\n}\na.style.fill: ${fill-2}\n");
    }

    public void testExtractVariableNotInsideVarsOrOnASubstitution() {
        none("vars: {\n  a: re<caret>d\n}\n", "Extract value to a variable");
        none("vars: {\n  a: red\n}\nb.style.fill: ${<caret>a}\n", "Extract value to a variable");
    }

    public void testInlineVariableFromUse() {
        intention("vars: {\n  color: red\n  other: 1\n}\na.style.fill: ${co<caret>lor}\nb: \"is ${color}\"\n", "Inline variable 'color'",
                "vars: {\n  other: 1\n}\na.style.fill: red\nb: \"is red\"\n");
    }

    public void testInlineVariableFromDefinitionRemovesEmptyVars() {
        intention("vars: {\n  na<caret>me: \"Big \\\"Box\\\"\"\n}\na: ${name}\nb: \"The ${name}\"\nc: 'no ${name}'\n", "Inline variable 'name'",
                "a: \"Big \\\"Box\\\"\"\nb: \"The Big \\\"Box\\\"\"\nc: 'no ${name}'\n");
    }

    public void testInlineVariableNotForMaps() {
        none("vars: {\n  a<caret>: {\n    b: 1\n  }\n}\nx: ${a.b}\n", "Inline variable");
    }

    public void testExtractThenInlineIsTheSame() {
        intention("a.style.fill: re<caret>d\n", "Extract value to a variable", "vars: {\n  fill: red\n}\na.style.fill: ${fill}\n");
        myFixture.getEditor().getCaretModel().moveToOffset(myFixture.getFile().getText().indexOf("${fill") + 3);
        myFixture.launchAction(myFixture.findSingleIntention("Inline variable 'fill'"));
        myFixture.checkResult("a.style.fill: red\n");
    }

    // ---- classes ----

    public void testExtractClass() {
        intention("a<caret>: {\n  shape: circle\n  style.fill: red\n  style: {\n    stroke: blue\n  }\n}\n", "Extract style to a class",
                "classes: {\n  a: {\n    style.fill: red\n    style: {\n      stroke: blue\n    }\n  }\n}\n"
                        + "a: {\n  shape: circle\n  class: a\n}\n");
    }

    public void testExtractClassFromStyleLineWithAFreeName() {
        intention("classes: {\n  a: {\n    shape: circle\n  }\n}\nx.a: {\n  sty<caret>le.opacity: 0.4\n}\n", "Extract style to a class",
                "classes: {\n  a: {\n    shape: circle\n  }\n  a-2: {\n    style.opacity: 0.4\n  }\n}\nx.a: {\n  class: a-2\n}\n");
    }

    public void testExtractClassNeedsStyleAndNoClass() {
        none("a<caret>: {\n  shape: circle\n}\n", "Extract style to a class");
        none("classes: {\n  c: {\n    shape: circle\n  }\n}\na<caret>: {\n  class: c\n  style.fill: red\n}\n", "Extract style to a class");
    }

    public void testInlineClassLastUseRemovesIt() {
        intention("classes: {\n  hot: {\n    shape: circle\n    style: {\n      fill: red\n    }\n  }\n}\na: {\n  cla<caret>ss: hot\n}\n",
                "Inline class 'hot'", "a: {\n  shape: circle\n  style: {\n    fill: red\n  }\n}\n");
    }

    public void testInlineClassDottedKeepsItWhileUsed() {
        intention("classes: {\n  hot: {\n    shape: circle\n    style.fill: red\n  }\n}\nx.a.class: h<caret>ot\nb.class: hot\n",
                "Inline class 'hot'",
                "classes: {\n  hot: {\n    shape: circle\n    style.fill: red\n  }\n}\nx.a.shape: circle\nx.a.style.fill: red\nb.class: hot\n");
    }

    public void testInlineClassNotForListsOrUnknown() {
        none("classes: {\n  hot: {\n    shape: circle\n  }\n}\na.class: [h<caret>ot]\n", "Inline class");
        none("a.class: h<caret>ot\n", "Inline class");
    }

    // ---- delete ----

    public void testDeleteShape() {
        intention("a<caret>: Server {\n  inner\n}\nb\nc\na -> b\nb -> c\na.inner -> c: x\na.style.fill: red\n(b -> c)[0].style.stroke: red\n",
                "Delete 'a' and its connections", "b\nc\nb -> c\n(b -> c)[0].style.stroke: red\n");
    }

    public void testDeleteNestedShapeFromAConnection() {
        intention("x: {\n  a\n  b\n  a -> b<caret>\n}\nx.b.style.fill: red\nx.a\n", "Delete 'x.b' and its connections",
                "x: {\n  a\n}\nx.a\n");
    }

    public void testDeleteShapeNotOnKeywords() {
        none("a.sty<caret>le.fill: red\n", "Delete '");
    }
}
