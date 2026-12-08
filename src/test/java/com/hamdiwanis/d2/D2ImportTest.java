package com.hamdiwanis.d2;

import com.hamdiwanis.d2.inspection.D2UnknownValueInspection;
import com.hamdiwanis.d2.inspection.D2UnresolvedImportInspection;
import com.hamdiwanis.d2.inspection.D2UnusedDefinitionInspection;
import com.hamdiwanis.d2.psi.D2Imports;
import com.hamdiwanis.d2.reference.D2SymbolContributor;
import com.intellij.codeInsight.daemon.impl.HighlightInfo;
import com.intellij.codeInsight.intention.IntentionAction;
import com.intellij.codeInspection.LocalInspectionTool;
import com.intellij.navigation.NavigationItem;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiReference;
import com.intellij.psi.search.GlobalSearchScope;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import com.intellij.usageView.UsageInfo;
import com.intellij.util.indexing.FindSymbolParameters;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.TreeSet;

/** Names that cross file boundaries through {@code @imports}. */
public class D2ImportTest extends BasePlatformTestCase {

    private static final String LIB = """
            classes: {
              warn: {style.fill: red}
            }
            vars: {
              region: eu
            }
            server: {
              api
            }
            group: {
              inner: {
                leaf
              }
            }
            """;

    /** Resolves the reference at the caret of main.d2 and describes its target as {@code file:offset}. */
    private String target(String text) {
        myFixture.configureByText("main.d2", text);
        PsiReference reference = myFixture.getFile().findReferenceAt(myFixture.getCaretOffset());
        assertNotNull("no reference at caret", reference);
        PsiElement target = reference.resolve();
        return target == null ? null : target.getContainingFile().getName() + ":" + target.getTextOffset();
    }

    private static String at(String file, String content, String marker) {
        return file + ":" + content.indexOf(marker);
    }

    private String text(String path) {
        PsiFile file = myFixture.getPsiManager().findFile(myFixture.findFileInTempDir(path));
        assertNotNull(path, file);
        return file.getText();
    }

    // ---- resolving through imports ----

    public void testSpreadImportBringsShapesClassesAndVars() {
        myFixture.addFileToProject("lib.d2", LIB);
        assertEquals(at("lib.d2", LIB, "api"), target("...@lib\nserver.a<caret>pi -> db\n"));
        assertEquals(at("lib.d2", LIB, "warn"), target("...@lib\ndb.class: wa<caret>rn\n"));
        assertEquals(at("lib.d2", LIB, "region"), target("...@lib\nt: ${reg<caret>ion}\n"));
    }

    public void testKeyImportNestsTheFile() {
        myFixture.addFileToProject("lib.d2", LIB);
        assertEquals(at("lib.d2", LIB, "api"), target("x: @lib\nx.server.a<caret>pi -> db\n"));
        // Without the x. prefix it is a new shape of this file.
        myFixture.configureByText("main.d2", "x: @lib\nser<caret>ver -> db\n");
        assertNull(myFixture.getFile().findReferenceAt(myFixture.getCaretOffset()));
    }

    public void testPartialImport() {
        myFixture.addFileToProject("lib.d2", LIB);
        assertEquals(at("lib.d2", LIB, "leaf"), target("x: @lib.group\nx.inner.le<caret>af -> y\n"));
        assertEquals(at("lib.d2", LIB, "leaf"), target("...@lib.group.inner\nle<caret>af -> z\n"));
        // The file part of the path is the reference; the keys after it are not.
        assertEquals("lib.d2:0", target("x: @l<caret>ib.group\n"));
    }

    public void testImportIntoClassesVarsAndLayers() {
        String cls = "warn: {style.fill: red}\n";
        String vars = "k: 1\n";
        myFixture.addFileToProject("cls.d2", cls);
        myFixture.addFileToProject("vv.d2", vars);
        myFixture.addFileToProject("lib.d2", LIB);
        assertEquals("cls.d2:0", target("classes: @cls\na.class: wa<caret>rn\n"));
        assertEquals("vv.d2:0", target("vars: @vv\nb: ${<caret>k}\n"));
        assertEquals("vv.d2:0", target("vars: {\n  ...@vv\n}\nb: ${<caret>k}\n"));
        // A layer made from a file has that file's shapes, and they are not the root's.
        assertEquals(at("lib.d2", LIB, "server"), target("server\nlayers: {\n  one: @lib\n}\nlayers.one.ser<caret>ver.style.fill: red\n"));
    }

    public void testNestedImportsAreRelativeToTheirOwnFile() {
        myFixture.addFileToProject("lib2.d2", "two\n");
        myFixture.addFileToProject("sub/deep.d2", "deep\n...@../lib2\n");
        assertEquals("lib2.d2:0", target("...@sub/deep\ndeep -> t<caret>wo\n"));
    }

    public void testImportCycleDoesNotHang() {
        myFixture.addFileToProject("a.d2", "...@main\nfromA\n");
        assertEquals("a.d2:" + "...@main\n".length(), target("...@a\nfro<caret>mA -> x\n"));
    }

    public void testDeclarationBeforeTheImportWins() {
        myFixture.addFileToProject("extra.d2", "db.style.fill: red\n");
        myFixture.configureByText("main.d2", "db\n...@extra\nd<caret>b -> x\n");
        PsiElement target = myFixture.getFile().findReferenceAt(myFixture.getCaretOffset()).resolve();
        assertEquals("main.d2", target.getContainingFile().getName());
        assertEquals(0, target.getTextOffset());
    }

    // ---- find usages and rename across files ----

    public void testFindUsagesInImporters() {
        myFixture.addFileToProject("main.d2", "...@lib\nserver -> db\nserver.shape: cylinder\n");
        myFixture.addFileToProject("other.d2", "x: @lib\nx.server -> y\nserver\n");
        myFixture.addFileToProject("unrelated.d2", "server\n");
        myFixture.configureByText("lib.d2", "ser<caret>ver: {\n  api\n}\nserver.api -> out\n");
        Collection<UsageInfo> usages = myFixture.findUsages(myFixture.getElementAtCaret());
        TreeSet<String> where = new TreeSet<>();
        for (UsageInfo usage : usages) {
            where.add(usage.getFile().getName() + ":" + usage.getNavigationOffset());
        }
        // lib itself once, main twice, other once (its bare "server" is another shape).
        assertEquals(new TreeSet<>(List.of("lib.d2:" + "server: {\n  api\n}\n".length(), "main.d2:8", "main.d2:21", "other.d2:10")), where);
    }

    public void testRenameShapeFromImporter() {
        myFixture.addFileToProject("lib.d2", "server: {\n  api\n}\n");
        myFixture.addFileToProject("second.d2", "...@lib\nserver.style.fill: red\n");
        myFixture.configureByText("main.d2", "...@lib\nser<caret>ver -> db\n");
        myFixture.renameElementAtCaret("backend");
        myFixture.checkResult("...@lib\nbackend -> db\n");
        assertEquals("backend: {\n  api\n}\n", text("lib.d2"));
        assertEquals("...@lib\nbackend.style.fill: red\n", text("second.d2"));
    }

    public void testRenameClassAndVariableFromTheirFile() {
        myFixture.addFileToProject("main.d2", "...@lib\na.class: warn\nb.class: [warn]\nt: in ${region}\n");
        myFixture.configureByText("lib.d2", "classes: {\n  wa<caret>rn: {style.fill: red}\n}\nvars: {\n  region: eu\n}\n");
        myFixture.renameElementAtCaret("danger");
        assertEquals("...@lib\na.class: danger\nb.class: [danger]\nt: in ${region}\n", text("main.d2"));
        myFixture.getEditor().getCaretModel().moveToOffset(myFixture.getFile().getText().indexOf("region"));
        myFixture.renameElementAtCaret("zone");
        assertEquals("...@lib\na.class: danger\nb.class: [danger]\nt: in ${zone}\n", text("main.d2"));
    }

    public void testImportersAreTransitive() {
        myFixture.addFileToProject("mid.d2", "...@lib\n");
        myFixture.addFileToProject("top.d2", "x: @mid\n");
        PsiFile lib = myFixture.addFileToProject("lib.d2", "a\n");
        List<String> names = new ArrayList<>();
        for (PsiFile importer : D2Imports.importers(lib)) {
            names.add(importer.getName());
        }
        assertSameElements(names, "mid.d2", "top.d2");
    }

    // ---- the imported file itself ----

    public void testRenameFileUpdatesImports() {
        PsiFile lib = myFixture.addFileToProject("shared/lib.d2", LIB);
        myFixture.configureByText("main.d2", "...@shared/lib\nx: @shared/lib.group\ny: @\"shared/lib.d2\"\n");
        myFixture.renameElement(lib, "common.d2");
        myFixture.checkResult("...@shared/common\nx: @shared/common.group\ny: @\"shared/common.d2\"\n");
    }

    public void testMoveFileUpdatesImports() {
        myFixture.addFileToProject("shared/lib.d2", LIB);
        myFixture.addFileToProject("models/keep.d2", "k\n");
        myFixture.configureByText("main.d2", "...@shared/lib\nx: @shared/lib.group\n");
        myFixture.moveFile("shared/lib.d2", "models");
        assertEquals("...@models/lib\nx: @models/lib.group\n", text("main.d2"));
    }

    public void testCompleteImportPath() {
        myFixture.addFileToProject("shared/classes.d2", "a\n");
        myFixture.addFileToProject("lib.d2", "b\n");
        myFixture.addFileToProject("notes.txt", "c\n");
        myFixture.configureByText("main.d2", "...@<caret>\n");
        myFixture.completeBasic();
        List<String> items = myFixture.getLookupElementStrings();
        assertNotNull(items);
        assertSameElements(items, "lib", "shared/classes");
    }

    public void testCompleteImportPathInSubfolder() {
        myFixture.addFileToProject("shared/classes.d2", "a\n");
        myFixture.addFileToProject("shared/colours.d2", "a\n");
        myFixture.configureByText("main.d2", "x: @shared/cl<caret>\n");
        myFixture.completeBasic();
        myFixture.checkResult("x: @shared/classes\n");
    }

    public void testCompletionOffersImportedNames() {
        myFixture.addFileToProject("lib.d2", LIB);
        myFixture.configureByText("main.d2", "...@lib\nown\nx -> <caret>\n");
        myFixture.completeBasic();
        List<String> items = myFixture.getLookupElementStrings();
        assertNotNull(items);
        assertTrue(items.toString(), items.containsAll(List.of("server", "group", "own")));
        myFixture.configureByText("main.d2", "...@lib\na.class: <caret>\n");
        myFixture.completeBasic();
        assertEquals(List.of("warn"), myFixture.getLookupElementStrings());
        myFixture.configureByText("main.d2", "...@lib\na: ${<caret>}\n");
        myFixture.completeBasic();
        assertEquals(List.of("region"), myFixture.getLookupElementStrings());
    }

    // ---- inspections ----

    private List<String> problems(LocalInspectionTool inspection, String text) {
        myFixture.enableInspections(inspection);
        myFixture.configureByText("main.d2", text);
        String toolId = inspection.getShortName();
        return myFixture.doHighlighting().stream()
                .filter(info -> toolId.equals(info.getInspectionToolId()))
                .map(HighlightInfo::getDescription)
                .toList();
    }

    public void testMissingImportIsReportedAndCanBeCreated() {
        myFixture.addFileToProject("lib.d2", LIB);
        assertEquals(List.of("Cannot find 'shared/nope.d2'"),
                problems(new D2UnresolvedImportInspection(), "...@lib\nx: @lib.group\n...@shared/nope\n"));
        List<IntentionAction> fixes = myFixture.getAllQuickFixes().stream()
                .filter(f -> f.getText().equals("Create file 'shared/nope.d2'")).toList();
        assertEquals(1, fixes.size());
        myFixture.launchAction(fixes.get(0));
        assertNotNull(myFixture.findFileInTempDir("shared/nope.d2"));
        assertEquals(List.of(), problems(new D2UnresolvedImportInspection(), "...@shared/nope\n"));
    }

    public void testImportedClassIsKnownAndUnknownOneIsReported() {
        myFixture.addFileToProject("lib.d2", LIB);
        assertEquals(List.of("Class 'nope' is not defined in 'classes'"),
                problems(new D2UnknownValueInspection(), "...@lib\na.class: warn\nb.class: nope\n"));
    }

    public void testImportedFileMayUseItsImportersClasses() {
        myFixture.addFileToProject("top.d2", "classes: {\n  fromTop: {style.fill: red}\n}\n...@main\n");
        assertEquals(List.of(), problems(new D2UnknownValueInspection(), "a.class: fromTop\n"));
    }

    public void testMissingImportSilencesUnknownClass() {
        assertEquals(List.of(), problems(new D2UnknownValueInspection(), "...@gone\na.class: maybe\n"));
    }

    public void testDefinitionUsedOnlyByImportedFileIsNotUnused() {
        myFixture.addFileToProject("user.d2", "a.class: fromMain\nb: ${fromMainVar}\n");
        assertEquals(List.of("Class 'spare' is never used in this file"), problems(new D2UnusedDefinitionInspection(), """
                classes: {
                  fromMain: {style.fill: red}
                  spare: {style.fill: blue}
                }
                vars: {
                  fromMainVar: 3
                }
                ...@user
                box
                """));
    }

    public void testDefinitionsOfImportedFileAreNotUnused() {
        myFixture.addFileToProject("top.d2", "...@main\nx.class: mine\n");
        assertEquals(List.of(), problems(new D2UnusedDefinitionInspection(), "classes: {\n  mine: {style.fill: red}\n  other: {}\n}\nshape\n"));
    }

    // ---- go to symbol ----

    public void testGoToSymbol() {
        myFixture.addFileToProject("lib.d2", LIB);
        myFixture.addFileToProject("main.d2", "...@lib\nserver -> db\nserver.style.fill: red\n");
        D2SymbolContributor contributor = new D2SymbolContributor();
        GlobalSearchScope scope = GlobalSearchScope.projectScope(getProject());
        List<String> names = new ArrayList<>();
        contributor.processNames(names::add, scope, null);
        assertTrue(names.toString(), names.containsAll(List.of("server", "leaf", "warn", "region", "db")));

        List<String> found = new ArrayList<>();
        contributor.processElementsWithName("server", item -> {
            found.add(((PsiElement) item).getContainingFile().getName() + ":" + ((PsiElement) item).getTextOffset());
            return true;
        }, FindSymbolParameters.simple(getProject(), false));
        // Declared once, in lib; main only mentions it.
        assertEquals(List.of(at("lib.d2", LIB, "server")), found);

        List<NavigationItem> classes = new ArrayList<>();
        contributor.processElementsWithName("warn", classes::add, FindSymbolParameters.simple(getProject(), false));
        assertEquals(1, classes.size());
        assertEquals("warn", classes.get(0).getName());
    }
}
