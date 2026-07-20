package com.hamdiwanis.d2.editor;

import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.fileEditor.impl.text.TextEditorProvider;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.*;
import com.intellij.openapi.vfs.newvfs.RefreshQueue;
import org.intellij.images.editor.impl.jcef.JCefImageViewer;
import org.jetbrains.annotations.NotNull;
import com.hamdiwanis.d2.D2FileType;
import com.intellij.openapi.fileEditor.FileEditorPolicy;
import com.intellij.openapi.fileEditor.TextEditorWithPreview;
import com.intellij.openapi.fileEditor.TextEditor;
import com.intellij.openapi.fileEditor.FileEditor;
import com.intellij.openapi.fileEditor.FileEditorProvider;


import com.yegor256.Jaxec;

import java.io.File;
import java.io.IOException;

public final class D2FileEditorProvider implements FileEditorProvider, DumbAware, Disposable {

    /**
     * Absolute path to the resolved {@code d2} executable, or {@code null} if it
     * could not be found. Resolved lazily and cached for the lifetime of the plugin.
     */
    private static volatile String d2Path;

    public boolean accept(@NotNull final Project project, @NotNull final VirtualFile file) {
        var extension = file.getExtension();
        if (extension == null || !extension.equals(D2FileType.INSTANCE.getDefaultExtension())) {
            return false;
        }

        var d2 = resolveD2();
        if (d2 == null) {
            return false;
        }

        try {
            String version = new Jaxec(d2, "--version").withRedirect(false).withCheck(false).exec();
            return version.split("\\.").length == 3;
        } catch (RuntimeException e) {
            // d2 could not be launched (e.g. disappeared, not executable). Don't
            // let it bubble up as a PluginException and break the editor.
            return false;
        }
    }

    /**
     * Locates the {@code d2} executable. GUI-launched IDEs do not inherit the
     * shell {@code PATH}, so we probe the common install locations first and fall
     * back to whatever {@code PATH} the process was given.
     *
     * @return an absolute path to a runnable {@code d2}, or {@code null} if none was found
     */
    private static String resolveD2() {
        var cached = d2Path;
        if (cached != null) {
            return cached;
        }

        String[] candidates = {
                "/opt/homebrew/bin/d2",       // Homebrew on Apple Silicon
                "/usr/local/bin/d2",          // Homebrew on Intel / manual install
                "/usr/bin/d2",
                System.getProperty("user.home") + "/.local/bin/d2",
                System.getProperty("user.home") + "/go/bin/d2",
        };
        for (String candidate : candidates) {
            var f = new File(candidate);
            if (f.canExecute()) {
                d2Path = candidate;
                return candidate;
            }
        }

        // Fall back to whatever is on PATH for this process.
        String path = System.getenv("PATH");
        if (path != null) {
            for (String dir : path.split(File.pathSeparator)) {
                var f = new File(dir, "d2");
                if (f.canExecute()) {
                    d2Path = f.getAbsolutePath();
                    return d2Path;
                }
            }
        }

        return null;
    }

    public VirtualFile createFileIfNotExists(VirtualFile parent, String fileName) {
        var filePath = parent.getPath() + '/' + fileName;

        VirtualFileManager fileManager = VirtualFileManager.getInstance();
        VirtualFile file = fileManager.findFileByUrl("file://" + filePath);

        if (file == null) {
            file = LocalFileSystem.getInstance().refreshAndFindFileByPath(filePath);
        }

        if (file != null) return file;

        var app = ApplicationManager.getApplication();
        app.invokeAndWait(() -> {
            app.runWriteAction(() -> {
                try {
                    parent.createChildData(this, fileName);
                } catch (IOException e) {
                }
            });
        });

        return fileManager.findFileByUrl("file://" + filePath);
    }

    @Override
    @NotNull
    public FileEditor createEditor(@NotNull Project project, @NotNull VirtualFile file) {
        TextEditor editor = (TextEditor) TextEditorProvider.getInstance().createEditor(project, file);
        var svgFile = createFileIfNotExists(file.getParent(), file.getNameWithoutExtension() + ".svg");

        final String d2 = resolveD2();

        final Runnable refreshFile = () -> {
            if (d2 == null) {
                return;
            }
            var filePath = file.getPath();
            try {
                var generateOut = new Jaxec(d2, filePath, svgFile.getPath()).withCheck(false).exec();
                System.out.println(generateOut);
                var formatOut = new Jaxec(d2, "fmt", filePath).withCheck(false).exec();
                System.out.println(formatOut);
            } catch (RuntimeException e) {
                System.out.println("d2 execution failed: " + e.getMessage());
                return;
            }

            Runnable fileRunnable = () -> file.refresh(true, false);
            RefreshQueue.getInstance().refresh(true, false, fileRunnable, ModalityState.current(), file);

            Runnable svgFileRunnable = () -> svgFile.refresh(true, false);
            RefreshQueue.getInstance().refresh(true, false, svgFileRunnable, ModalityState.current(), svgFile);
        };

        refreshFile.run();

        VirtualFileManager.getInstance().addVirtualFileListener(new VirtualFileListener() {
            private boolean skipNextRender = false;

            @Override
            public void contentsChanged(@NotNull VirtualFileEvent event) {
                if (skipNextRender) {
                    skipNextRender = false;
                    return;
                }

                if (file.getPath().equals(event.getFile().getPath())) {
                    refreshFile.run();
                    skipNextRender = true;
                }
            }
        }, this);

        return new TextEditorWithPreview(editor, new JCefImageViewer(svgFile, "image/svg+xml"), "D2FileEditor", TextEditorWithPreview.Layout.SHOW_EDITOR_AND_PREVIEW);
    }

    @NotNull
    public String getEditorTypeId() {
        return "D2FileEditor";
    }

    @NotNull
    public FileEditorPolicy getPolicy() {
        return FileEditorPolicy.HIDE_DEFAULT_EDITOR;
    }

    @Override
    public void dispose() {
    }
}

