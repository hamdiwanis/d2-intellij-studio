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

import java.io.IOException;

public final class D2FileEditorProvider implements FileEditorProvider, DumbAware, Disposable {

    public boolean accept(@NotNull final Project project, @NotNull final VirtualFile file) {
        var extension = file.getExtension();
        if (extension == null || !extension.equals(D2FileType.INSTANCE.getDefaultExtension())) {
            return false;
        }

        String version = new Jaxec("/opt/homebrew/bin/d2", "--version").withRedirect(false).withCheck(false).exec();
        return version.split("\\.").length == 3;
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

        final Runnable refreshFile = () -> {
            var filePath = file.getPath();
            var generateOut = new Jaxec("/opt/homebrew/bin/d2", filePath, svgFile.getPath()).withCheck(false).exec();
            System.out.println(generateOut);
            var formatOut = new Jaxec("/opt/homebrew/bin/d2", "fmt", filePath).withCheck(false).exec();
            System.out.println(formatOut);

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

