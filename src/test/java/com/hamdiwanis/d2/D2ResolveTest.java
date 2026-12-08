package com.hamdiwanis.d2;

import com.hamdiwanis.d2.psi.D2Connection;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2Resolve;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiErrorElement;
import com.intellij.psi.PsiReference;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

import java.util.List;

/** Classes, variables, boards, near and edge references. */
public class D2ResolveTest extends BasePlatformTestCase {

    /** Resolves the reference at the caret and returns the offset of its target, or -1. */
    private int targetOffset(String text) {
        myFixture.configureByText("a.d2", text);
        PsiReference reference = myFixture.getFile().findReferenceAt(myFixture.getCaretOffset());
        assertNotNull("no reference at caret", reference);
        PsiElement target = reference.resolve();
        return target == null ? -1 : target.getTextOffset();
    }

    private int offsetOf(String marker) {
        int offset = myFixture.getFile().getText().indexOf(marker);
        assertTrue(marker, offset >= 0);
        return offset;
    }

    private D2Resolve.Kind kindAtCaret() {
        PsiReference reference = myFixture.getFile().findReferenceAt(myFixture.getCaretOffset());
        assertNotNull(reference);
        PsiElement target = reference.resolve();
        assertInstanceOf(target, D2KeySegment.class);
        return D2Resolve.target((D2KeySegment) target).kind();
    }

    // ---- classes ----

    public void testClassValueResolvesToItsDefinition() {
        int target = targetOffset("""
                classes: {
                  big: {width: 400}
                  warn: {style.fill: red}
                }
                a.class: wa<caret>rn
                """);
        assertEquals(offsetOf("warn:"), target);
        assertEquals(D2Resolve.Kind.CLASS, kindAtCaret());
    }

    public void testClassInArrayAndDottedDefinition() {
        int target = targetOffset("""
                classes.big.width: 400
                classes: {
                  warn: {style.fill: red}
                }
                a.class: [warn; bi<caret>g]
                """);
        assertEquals(offsetOf("big.width"), target);
    }

    public void testUndefinedClassDoesNotResolve() {
        assertEquals(-1, targetOffset("classes: {\n  big: {width: 400}\n}\na.class: no<caret>pe\n"));
    }

    public void testRenameClassFromUsage() {
        myFixture.configureByText("a.d2", """
                classes: {
                  warn: {style.fill: red}
                }
                a.class: wa<caret>rn
                b.class: [warn; "warn"]
                c: warn
                """);
        myFixture.renameElementAtCaret("danger");
        myFixture.checkResult("""
                classes: {
                  danger: {style.fill: red}
                }
                a.class: danger
                b.class: [danger; "danger"]
                c: warn
                """);
    }

    public void testFindUsagesOfClass() {
        myFixture.configureByText("a.d2", """
                classes: {
                  wa<caret>rn: {style.fill: red}
                }
                a.class: warn
                b.class: [warn]
                warn
                """);
        // The shape called "warn" is not the class.
        assertEquals(2, myFixture.findUsages(myFixture.getElementAtCaret()).size());
    }

    // ---- variables ----

    public void testVariableResolves() {
        int target = targetOffset("""
                vars: {
                  region: eu
                  nested: {
                    name: prod
                  }
                }
                a: Server in ${region} (${nested.na<caret>me})
                """);
        assertEquals(offsetOf("name: prod"), target);
        assertEquals(D2Resolve.Kind.VAR, kindAtCaret());
    }

    public void testFirstPartOfVariablePathResolvesToTheMap() {
        int target = targetOffset("vars: {\n  nested: {\n    name: prod\n  }\n}\na: ${nes<caret>ted.name}\n");
        assertEquals(offsetOf("nested:"), target);
    }

    public void testInnerVarsWin() {
        int target = targetOffset("""
                vars: {
                  x: outer
                  y: other
                }
                a: {
                  vars: {
                    x: inner
                  }
                  b: ${<caret>x}
                  c: ${y}
                }
                """);
        assertEquals(offsetOf("x: inner"), target);
    }

    public void testOuterVarsAreVisibleInside() {
        int target = targetOffset("vars: {\n  y: other\n}\na: {\n  vars: {\n    x: inner\n  }\n  c: ${<caret>y}\n}\n");
        assertEquals(offsetOf("y: other"), target);
    }

    public void testInnerVarsAreNotVisibleOutside() {
        assertEquals(-1, targetOffset("a: {\n  vars: {\n    x: inner\n  }\n}\nb: ${<caret>x}\n"));
    }

    public void testVariableInStringsBlocksAndSpreads() {
        String vars = "vars: {\n  x: 1\n  m: {\n    k: 2\n  }\n}\n";
        assertEquals(vars.indexOf("x: 1"), targetOffset(vars + "a: \"double ${<caret>x}\"\n"));
        assertEquals(vars.indexOf("x: 1"), targetOffset(vars + "a: |md hello ${<caret>x} |\n"));
        assertEquals(vars.indexOf("m:"), targetOffset(vars + "a: {\n  ...${<caret>m}\n}\n"));
        assertEquals(vars.indexOf("x: 1"), targetOffset(vars + "a.class: [${<caret>x}]\n"));
    }

    public void testNoVariableInSingleQuotes() {
        myFixture.configureByText("a.d2", "vars: {\n  x: 1\n}\na: 'single ${<caret>x}'\n");
        assertNull(myFixture.getFile().findReferenceAt(myFixture.getCaretOffset()));
    }

    public void testRenameVariableUsedTwiceInOneValue() {
        myFixture.configureByText("a.d2", """
                vars: {
                  region: eu
                  nested: {
                    region: x
                  }
                }
                a: ${region} and ${reg<caret>ion} or ${nested.region}
                b: "in ${region}"
                ...${region}
                """);
        myFixture.renameElementAtCaret("zone");
        myFixture.checkResult("""
                vars: {
                  zone: eu
                  nested: {
                    region: x
                  }
                }
                a: ${zone} and ${zone} or ${nested.region}
                b: "in ${zone}"
                ...${zone}
                """);
    }

    public void testRenameVariableFromDefinition() {
        myFixture.configureByText("a.d2", "vars: {\n  nested: {\n    na<caret>me: prod\n  }\n}\na: ${nested.name}\nname\n");
        myFixture.renameElementAtCaret("env");
        myFixture.checkResult("vars: {\n  nested: {\n    env: prod\n  }\n}\na: ${nested.env}\nname\n");
    }

    public void testCompleteVariables() {
        myFixture.configureByText("a.d2", """
                vars: {
                  d2-config: {
                    sketch: true
                  }
                  region: eu
                  nested: {
                    name: prod
                  }
                }
                a: {
                  vars: {
                    local: 1
                  }
                  b: hi ${<caret>}
                }
                """);
        myFixture.completeBasic();
        List<String> items = myFixture.getLookupElementStrings();
        assertNotNull(items);
        assertSameElements(items, "region", "nested", "local");
    }

    public void testCompleteVariableEntriesAfterDot() {
        myFixture.configureByText("a.d2", "vars: {\n  nested: {\n    name: prod\n    kind: x\n  }\n}\na: ${nested.na<caret>}\n");
        myFixture.completeBasic();
        myFixture.checkResult("vars: {\n  nested: {\n    name: prod\n    kind: x\n  }\n}\na: ${nested.name}\n");
    }

    // ---- boards ----

    public void testLayerHasItsOwnShapes() {
        int target = targetOffset("""
                db
                layers: {
                  detail: {
                    db
                    api -> d<caret>b
                  }
                }
                """);
        assertEquals(myFixture.getFile().getText().indexOf("db", 5), target);
    }

    public void testScenarioSeesTheBaseBoard() {
        int target = targetOffset("""
                db
                scenarios: {
                  outage: {
                    d<caret>b.style.fill: red
                    extra
                  }
                }
                """);
        assertEquals(0, target);
    }

    public void testStepSeesEarlierSteps() {
        int target = targetOffset("""
                steps: {
                  one: {
                    cache
                  }
                  two: {
                    cac<caret>he.style.fill: red
                  }
                }
                """);
        assertEquals(offsetOf("cache"), target);
    }

    public void testRenameBaseShapeRenamesItInScenarios() {
        myFixture.configureByText("a.d2", """
                d<caret>b
                scenarios: {
                  outage: {
                    db.style.fill: red
                  }
                }
                layers: {
                  detail: {
                    db
                  }
                }
                """);
        myFixture.renameElementAtCaret("store");
        myFixture.checkResult("""
                store
                scenarios: {
                  outage: {
                    store.style.fill: red
                  }
                }
                layers: {
                  detail: {
                    db
                  }
                }
                """);
    }

    public void testLinkResolvesToBoard() {
        String text = """
                a.link: layers.det<caret>ail
                layers: {
                  detail: {
                    back.link: _
                    deeper.link: layers.inner
                    up.link: _.layers.other
                    top.link: root.layers.other
                    layers: {
                      inner: {
                        x
                      }
                    }
                  }
                  other: {
                    y
                  }
                }
                """;
        assertEquals(text.replace("<caret>", "").indexOf("detail:"), targetOffset(text));
        assertEquals(D2Resolve.Kind.BOARD, kindAtCaret());
        String plain = text.replace("<caret>", "");
        assertEquals(plain.indexOf("inner:"), targetOffset(plain.replace("layers.inner", "layers.in<caret>ner")));
        assertEquals(plain.indexOf("other:"), targetOffset(plain.replace("_.layers.other", "_.layers.oth<caret>er")));
        assertEquals(plain.indexOf("other:"), targetOffset(plain.replace("root.layers.other", "root.layers.oth<caret>er")));
    }

    public void testLinkToMissingBoardOrUrlDoesNotResolve() {
        assertEquals(-1, targetOffset("a.link: layers.no<caret>pe\nlayers: {\n  x: {\n    y\n  }\n}\n"));
        myFixture.configureByText("a.d2", "a.link: https://example.com/lay<caret>ers.x\n");
        assertNull(myFixture.getFile().findReferenceAt(myFixture.getCaretOffset()));
    }

    public void testRenameBoardUpdatesLinks() {
        myFixture.configureByText("a.d2", "a.link: layers.detail\nlayers: {\n  det<caret>ail: {\n    x\n  }\n}\n");
        myFixture.renameElementAtCaret("zoom");
        myFixture.checkResult("a.link: layers.zoom\nlayers: {\n  zoom: {\n    x\n  }\n}\n");
    }

    public void testShapeCompletionStaysInsideTheBoard() {
        myFixture.configureByText("a.d2", """
                rootshape
                layers: {
                  detail: {
                    inner
                    x -> <caret>
                  }
                }
                scenarios: {
                  s: {
                    own
                  }
                }
                """);
        myFixture.completeBasic();
        List<String> items = myFixture.getLookupElementStrings();
        assertNotNull(items);
        assertTrue(items.toString(), items.contains("inner"));
        assertFalse(items.toString(), items.contains("rootshape"));
        assertFalse(items.toString(), items.contains("own"));
    }

    // ---- near ----

    public void testNearResolvesToShape() {
        int target = targetOffset("a: {\n  b\n}\nc: {\n  near: a.<caret>b\n}\n");
        assertEquals(offsetOf("b\n"), target);
        myFixture.configureByText("a.d2", "a.near: top-c<caret>enter\n");
        assertNull(myFixture.getFile().findReferenceAt(myFixture.getCaretOffset()));
    }

    // ---- edge references ----

    public void testEdgeReferencePointsAtTheConnection() {
        int target = targetOffset("""
                a -> b
                b -> a
                a -> b: second
                x -> a -> b
                (a -> b)[<caret>2].style.stroke: red
                """);
        assertEquals(offsetOf("x -> a -> b"), target);
        PsiReference reference = myFixture.getFile().findReferenceAt(myFixture.getCaretOffset());
        assertInstanceOf(reference.resolve(), D2Connection.class);
    }

    public void testEdgeReferenceDistinguishesArrows() {
        assertEquals(-1, targetOffset("a -> b\n(a <- b)[<caret>0].style.stroke: red\n"));
        assertEquals(-1, targetOffset("a -> b\n(a -> b)[<caret>1].style.stroke: red\n"));
    }

    public void testScopedEdgeReference() {
        int target = targetOffset("""
                in -> out
                box: {
                  in -> out
                }
                box.(in -> out)[<caret>0].style.stroke: blue
                """);
        assertEquals(myFixture.getFile().getText().lastIndexOf("in -> out\n}"), target);
        assertEmpty(PsiTreeUtil.findChildrenOfType(myFixture.getFile(), PsiErrorElement.class));
    }

    public void testEdgeReferenceInsideContainer() {
        int target = targetOffset("x.a -> x.b\nx: {\n  (a -> b)[<caret>0].style.stroke: red\n}\n");
        assertEquals(0, target);
    }
}
