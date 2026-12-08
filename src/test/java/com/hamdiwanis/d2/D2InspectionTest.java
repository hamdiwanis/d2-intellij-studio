package com.hamdiwanis.d2;

import com.hamdiwanis.d2.inspection.D2DeprecatedNameInspection;
import com.hamdiwanis.d2.inspection.D2OverriddenPropertyInspection;
import com.hamdiwanis.d2.inspection.D2UnknownValueInspection;
import com.hamdiwanis.d2.inspection.D2UnquotedColorInspection;
import com.hamdiwanis.d2.inspection.D2UnusedDefinitionInspection;
import com.hamdiwanis.d2.inspection.D2ValueRangeInspection;
import com.intellij.codeInsight.daemon.impl.HighlightInfo;
import com.intellij.codeInsight.intention.IntentionAction;
import com.intellij.codeInspection.LocalInspectionTool;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

import java.util.List;

public class D2InspectionTest extends BasePlatformTestCase {

    /** The descriptions the given inspection reports for {@code text}, in document order. */
    private List<String> problems(LocalInspectionTool inspection, String text) {
        myFixture.enableInspections(inspection);
        myFixture.configureByText("test.d2", text);
        String toolId = inspection.getShortName();
        return myFixture.doHighlighting().stream()
                .filter(info -> toolId.equals(info.getInspectionToolId()))
                .sorted((a, b) -> Integer.compare(a.getStartOffset(), b.getStartOffset()))
                .map(HighlightInfo::getDescription)
                .toList();
    }

    private void applyFix(String name) {
        List<IntentionAction> fixes = myFixture.getAllQuickFixes().stream().filter(f -> f.getText().equals(name)).toList();
        assertEquals("Fixes named '" + name + "' among "
                + myFixture.getAllQuickFixes().stream().map(IntentionAction::getText).toList(), 1, fixes.size());
        myFixture.launchAction(fixes.get(0));
    }

    // ---- unknown values ----

    public void testUnknownValues() {
        assertEquals(List.of(
                        "Unknown shape 'cylindr'",
                        "Unknown direction 'sideways'",
                        "'shadow' takes true or false",
                        "Unknown fill pattern 'zigzag'",
                        "Unknown arrowhead shape 'cylinder'"),
                problems(new D2UnknownValueInspection(), """
                        db.shape: cylindr
                        direction: sideways
                        db.style.shadow: yes
                        db.style.fill-pattern: zigzag
                        a -> b: {
                          target-arrowhead.shape: cylinder
                        }
                        """));
    }

    public void testKnownValuesAreAccepted() {
        assertEquals(List.of(), problems(new D2UnknownValueInspection(), """
                vars: {
                  shape: whatever
                  direction: anything
                }
                a.shape: Circle
                b.shape: "sql-table"
                c.shape: sql_table
                c.shape: ${kind}
                direction: right
                a.style.shadow: true
                a.style.text-transform: capitalize
                "shape": my label
                x -> y: {
                  source-arrowhead.shape: cf-many
                }
                *: {
                  &shape: anything-goes-in-a-filter
                }
                """));
    }

    public void testUnknownShapeFix() {
        problems(new D2UnknownValueInspection(), "db.shape: cylindr<caret>\n");
        applyFix("Change to 'cylinder'");
        myFixture.checkResult("db.shape: cylinder\n");
    }

    public void testUndefinedClass() {
        assertEquals(List.of("Class 'warm' is not defined in 'classes'", "Class 'nope' is not defined in 'classes'"),
                problems(new D2UnknownValueInspection(), """
                        classes: {
                          warn: {style.fill: red}
                          big: {width: 300}
                        }
                        a.class: warm
                        b.class: [big; nope]
                        c.class: warn
                        """));
        myFixture.getEditor().getCaretModel().moveToOffset(myFixture.getFile().getText().indexOf("warm"));
        applyFix("Change to 'warn'");
        assertTrue(myFixture.getFile().getText().contains("a.class: warn\n"));
    }

    public void testClassesAreNotCheckedWhenTheFileImports() {
        assertEquals(List.of(), problems(new D2UnknownValueInspection(), "...@styles\na.class: from-the-import\n"));
    }

    // ---- ranges ----

    public void testValueRanges() {
        assertEquals(List.of(
                        "'opacity' must be between 0 and 1",
                        "'stroke-width' must be between 0 and 15",
                        "'font-size' must be between 8 and 100",
                        "'stroke-dash' takes a number from 0 to 10"),
                problems(new D2ValueRangeInspection(), """
                        a.style.opacity: 40
                        a.style.stroke-width: 16
                        a.style.font-size: 7
                        a.style.stroke-dash: thick
                        b.style.opacity: 0.4
                        b.style.stroke-width: 15
                        b.style.border-radius: 999
                        b.style.font-size: ${size}
                        opacity: 40
                        """));
    }

    public void testRangeFix() {
        problems(new D2ValueRangeInspection(), "a.style.opacity: 4<caret>0\n");
        applyFix("Set to 1");
        myFixture.checkResult("a.style.opacity: 1\n");
    }

    // ---- unquoted colours ----

    public void testUnquotedColor() {
        List<String> found = problems(new D2UnquotedColorInspection(), """
                a.style.fill: #ff0000
                a.style.stroke: #abc # the border
                a.style.font-color: "#00ff00"
                # ffffff is a plain comment
                b: label #123456 is a trailing comment
                c: #notacolour
                """);
        assertEquals(2, found.size());
        assertTrue(found.get(0).startsWith("'#ff0000' is read as a comment"));
        assertTrue(found.get(1).startsWith("'#abc' is read as a comment"));
    }

    public void testUnquotedColorFix() {
        problems(new D2UnquotedColorInspection(), "a.style.stroke: #a<caret>bc # the border\n");
        applyFix("Wrap in quotes: \"#abc\"");
        myFixture.checkResult("a.style.stroke: \"#abc\" # the border\n");
    }

    // ---- deprecated names ----

    public void testDeprecatedNames() {
        assertEquals(List.of(
                        "'theme-id' is deprecated since D2 0.8, use 'theme'",
                        "'sql_table' is deprecated since D2 0.8, use 'sql-table'",
                        "'primary_key' is deprecated since D2 0.8, use 'primary-key'",
                        "'foreign_key' is deprecated since D2 0.8, use 'foreign-key'"),
                problems(new D2DeprecatedNameInspection(), """
                        vars: {
                          d2-config: {
                            theme-id: 4
                            theme: 4
                          }
                        }
                        users: {
                          shape: sql_table
                          id: int {constraint: primary_key}
                          org: int {constraint: [foreign_key; unique]}
                          theme-id: int
                        }
                        """));
    }

    public void testDeprecatedNameFixes() {
        problems(new D2DeprecatedNameInspection(), "vars: {\n  d2-config: {\n    theme<caret>-id: 4\n  }\n}\nt.shape: sql_table\n");
        applyFix("Replace with 'theme'");
        myFixture.getEditor().getCaretModel().moveToOffset(myFixture.getFile().getText().indexOf("sql_table"));
        myFixture.doHighlighting();
        applyFix("Replace with 'sql-table'");
        myFixture.checkResult("vars: {\n  d2-config: {\n    theme: 4\n  }\n}\nt.shape: sql-table\n");
    }

    // ---- overridden properties ----

    public void testOverriddenProperty() {
        assertEquals(List.of(
                        "'shape' is set again below, so this value is ignored",
                        "'style.fill' is set again below, so this value is ignored"),
                problems(new D2OverriddenPropertyInspection(), """
                        db: {
                          shape: cylinder
                          style.fill: red
                          shape: circle
                          style.fill: blue
                          style.stroke: blue
                          child
                          child
                        }
                        other: {
                          shape: circle
                        }
                        db: again
                        db: and again
                        *: {
                          &shape: circle
                          &shape: square
                        }
                        """));
    }

    public void testOverriddenPropertyFix() {
        problems(new D2OverriddenPropertyInspection(), "db: {\n  sha<caret>pe: cylinder\n  shape: circle\n}\n");
        applyFix("Remove this assignment");
        myFixture.checkResult("db: {\n  shape: circle\n}\n");
    }

    // ---- unused definitions ----

    public void testUnusedDefinitions() {
        assertEquals(List.of("Variable 'unused-var' is never used in this file", "Class 'unused-class' is never used in this file"),
                problems(new D2UnusedDefinitionInspection(), """
                        vars: {
                          d2-config: {
                            sketch: true
                          }
                          region: eu
                          colors: {
                            main: red
                          }
                          unused-var: 1
                        }
                        classes: {
                          big: {width: 300}
                          warn: {style.fill: ${colors.main}}
                          unused-class: {width: 1}
                        }
                        a: Server in ${region}
                        a.class: [big; warn]
                        """));
    }

    public void testDefinitionOnlyFilesAreNotReported() {
        assertEquals(List.of(), problems(new D2UnusedDefinitionInspection(),
                "vars: {\n  region: eu\n}\nclasses: {\n  big: {width: 300}\n}\n"));
    }

    public void testRemoveUnusedClass() {
        problems(new D2UnusedDefinitionInspection(), "classes: {\n  big: {width: 300}\n  unu<caret>sed: {width: 1}\n}\na.class: big\n");
        applyFix("Remove unused class 'unused'");
        myFixture.checkResult("classes: {\n  big: {width: 300}\n}\na.class: big\n");
    }

    // ---- the valid samples must stay clean ----

    public void testNoFalsePositivesOnValidSamples() throws Exception {
        myFixture.enableInspections(new D2UnknownValueInspection(), new D2ValueRangeInspection(),
                new D2UnquotedColorInspection(), new D2OverriddenPropertyInspection());
        java.io.File[] files = new java.io.File("src/test/testData/valid").listFiles((dir, name) -> name.endsWith(".d2"));
        assertNotNull(files);
        for (java.io.File sample : files) {
            myFixture.configureByText(sample.getName(), java.nio.file.Files.readString(sample.toPath()));
            List<String> found = myFixture.doHighlighting().stream()
                    .filter(info -> info.getInspectionToolId() != null && info.getInspectionToolId().startsWith("D2"))
                    .map(info -> info.getInspectionToolId() + ": " + info.getDescription())
                    .toList();
            assertEquals("In " + sample.getName(), List.of(), found);
        }
    }
}
