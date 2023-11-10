package com.hamdiwanis.d2.editor;

import com.hamdiwanis.d2.D2FileType;
import com.intellij.openapi.fileEditor.FileEditorPolicy;
import com.intellij.openapi.fileEditor.TextEditorWithPreview;
import com.intellij.openapi.fileEditor.TextEditor;
import com.intellij.openapi.fileEditor.impl.text.TextEditorProvider;
import com.intellij.openapi.fileEditor.FileEditor;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.fileEditor.FileEditorProvider;
import com.yegor256.Jaxec;

public final class D2FileEditorProvider implements FileEditorProvider, DumbAware {

    public boolean accept(@NotNull final Project project, @NotNull final VirtualFile file) {
        var extension = file.getExtension();
        if (extension == null || !extension.equals(D2FileType.INSTANCE.getDefaultExtension())) {
            return false;
        }

        String version = new Jaxec("d2", "--version").withRedirect(false).withCheck(false).exec();

        return version.startsWith("v");
    }

    @NotNull
    public FileEditor createEditor(@NotNull final Project project, @NotNull final VirtualFile file) {
        final var editor = TextEditorProvider.getInstance().createEditor(project, file);

        final var view = new ImageFileEditorImpl(project, file);

        return new TextEditorWithPreview((TextEditor) editor, view, "D2FileEditor", TextEditorWithPreview.Layout.SHOW_EDITOR_AND_PREVIEW);
    }

    @NotNull
    public String getEditorTypeId() {
        return "D2FileEditor";
    }

    @NotNull
    public FileEditorPolicy getPolicy() {
        return FileEditorPolicy.HIDE_DEFAULT_EDITOR;
    }
}

