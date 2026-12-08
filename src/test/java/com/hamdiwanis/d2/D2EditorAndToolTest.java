package com.hamdiwanis.d2;

import com.hamdiwanis.d2.exec.D2Executable;
import com.hamdiwanis.d2.exec.D2Runner;
import com.hamdiwanis.d2.settings.D2Settings;
import com.intellij.openapi.fileEditor.FileEditor;
import com.intellij.openapi.fileEditor.FileEditorProvider;
import com.intellij.openapi.fileEditor.TextEditorWithPreview;
import com.intellij.openapi.fileEditor.ex.FileEditorProviderManager;
import com.intellij.openapi.util.Disposer;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

import java.util.List;

/** The split editor is registered and can be created; the d2 calls work when d2 is installed. */
public class D2EditorAndToolTest extends BasePlatformTestCase {

    public void testSplitEditorIsCreatedForD2Files() {
        VirtualFile file = myFixture.configureByText("a.d2", "a -> b").getVirtualFile();
        List<FileEditorProvider> providers = FileEditorProviderManager.getInstance().getProviderList(getProject(), file);
        FileEditorProvider provider = providers.stream()
                .filter(p -> p.getEditorTypeId().equals("D2FileEditor")).findFirst().orElse(null);
        assertNotNull(providers.toString(), provider);

        FileEditor editor = provider.createEditor(getProject(), file);
        try {
            assertInstanceOf(editor, TextEditorWithPreview.class);
            assertEquals("D2 Preview", ((TextEditorWithPreview) editor).getPreviewEditor().getName());
            assertNotNull(editor.getComponent());
        } finally {
            Disposer.dispose(editor);
        }
    }

    public void testSplitEditorIsNotOfferedForOtherFiles() {
        VirtualFile file = myFixture.configureByText("a.txt", "a -> b").getVirtualFile();
        assertTrue(FileEditorProviderManager.getInstance().getProviderList(getProject(), file).stream()
                .noneMatch(p -> p.getEditorTypeId().equals("D2FileEditor")));
    }

    public void testAPictureThatCannotBeDownloadedDoesNotFailTheDiagram() {
        assertTrue(D2Runner.isBundleFailure("err: failed to bundle image: imageasset: load \"https://x/y.svg\": HTTP request failed\n"
                + "err: failed to fully compile (partial render written) -: failed to bundle images: imageasset: load \"https://x/y.svg\": HTTP request failed\n"));
        assertFalse(D2Runner.isBundleFailure("err: failed to compile -: -:2:1: connection missing destination\n"));
        assertFalse(D2Runner.isBundleFailure("success: done\n"));
        if (D2Executable.find() == null) {
            return;
        }
        String text = "a: {\n  icon: https://no-such-host.invalid/picture.svg\n}\na -> b\n";
        D2Runner.Result preview = D2Runner.renderSvg(text, null, null, false, "");
        assertTrue(preview.errorText(), preview.ok());
        assertTrue(preview.stdout().contains("https://no-such-host.invalid/picture.svg"));
        // A saved file would carry the picture; when it cannot be had, the file is still written, with a link.
        D2Runner.Result saved = D2Runner.renderSvg(text, null, null, true, "");
        assertTrue(saved.errorText(), saved.ok());
    }

    public void testLayoutDefaultsToTalaUnlessTheDiagramChoosesItsOwn() {
        assertEquals("tala", D2Settings.get().layout);
        // The preview leaves the pictures to the browser; a saved file carries them.
        assertEquals(List.of("--layout=tala", "--theme=0", "--bundle=false"), D2Runner.renderOptions("a -> b", false));
        // A shared file may choose the engine with a dotted key.
        assertEquals(List.of("--theme=0"), D2Runner.renderOptions("a -> b\nvars: {\n  d2-config.layout-engine: elk\n}", true));
        assertEquals(List.of("--layout=tala", "--theme=0"), D2Runner.renderOptions("a -> b", true));
        assertEquals(List.of("--theme=0"),
                D2Runner.renderOptions("vars: {\n  d2-config: {\n    layout-engine: elk\n  }\n}\na -> b", true));
    }

    public void testRenderValidateAndFormat() {
        if (D2Executable.find() == null) {
            return; // d2 is not installed on this machine
        }
        D2Runner.Result svg = D2Runner.renderSvg("a -> b: مرحبا", null, null, true);
        assertTrue(svg.errorText(), svg.ok());
        assertTrue(svg.stdout().contains("<svg"));
        assertTrue(svg.stdout().contains("مرحبا"));

        D2Runner.Result bad = D2Runner.renderSvg("a -> b\nc -> \n", null, null, true);
        assertFalse(bad.ok());
        assertEquals(1, bad.problems().size());
        assertEquals(2, bad.problems().get(0).line());

        D2Runner.Result invalid = D2Runner.validate("x.shape: nonsense\n", null);
        assertFalse(invalid.ok());
        assertEquals(1, invalid.problems().get(0).line());
        assertTrue(D2Runner.validate("x.shape: circle\n", null).ok());

        // An engine this d2 does not have must not break rendering: it falls back to d2's default.
        String previous = D2Settings.get().layout;
        D2Settings.get().layout = "no-such-engine";
        try {
            assertEquals(List.of("--layout=no-such-engine", "--theme=0"), D2Runner.renderOptions("a -> b", true));
            assertTrue(D2Runner.renderSvg("a -> b", null, null, true).ok());
            assertEquals(List.of("--theme=0"), D2Runner.renderOptions("a -> b", true));
        } finally {
            D2Settings.get().layout = previous;
        }

        D2Runner.Result formatted = D2Runner.format("a   ->   b:hi\n", null, null);
        assertTrue(formatted.ok());
        assertEquals("a -> b: hi\n", formatted.stdout());
    }
}
