package com.hamdiwanis.d2.editor;

import com.hamdiwanis.d2.D2FileType;
import com.hamdiwanis.d2.exec.D2Executable;
import com.hamdiwanis.d2.settings.D2Configurable;
import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.fileEditor.FileEditor;
import com.intellij.openapi.fileTypes.FileTypeRegistry;
import com.intellij.openapi.options.ShowSettingsUtil;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.ui.EditorNotificationPanel;
import com.intellij.ui.EditorNotificationProvider;
import com.intellij.ui.EditorNotifications;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.JComponent;
import java.util.function.Function;

/** Tells the user why there is no preview or error checking when d2 is not installed. */
public final class D2MissingExecutableNotificationProvider implements EditorNotificationProvider, DumbAware {

    @Override
    public @Nullable Function<? super @NotNull FileEditor, ? extends @Nullable JComponent> collectNotificationData(
            @NotNull Project project, @NotNull VirtualFile file) {
        if (!FileTypeRegistry.getInstance().isFileOfType(file, D2FileType.INSTANCE) || D2Executable.find() != null) {
            return null;
        }
        return editor -> {
            EditorNotificationPanel panel = new EditorNotificationPanel(editor, EditorNotificationPanel.Status.Warning);
            panel.setText("d2 was not found, so the preview, error checking and formatting are off.");
            panel.createActionLabel("Install D2", () -> BrowserUtil.browse("https://d2lang.com/tour/install"));
            panel.createActionLabel("Set path...", () -> {
                ShowSettingsUtil.getInstance().showSettingsDialog(project, D2Configurable.class);
                EditorNotifications.getInstance(project).updateAllNotifications();
            });
            panel.createActionLabel("Check again", () -> {
                D2Executable.invalidate();
                EditorNotifications.getInstance(project).updateAllNotifications();
            });
            return panel;
        };
    }
}
