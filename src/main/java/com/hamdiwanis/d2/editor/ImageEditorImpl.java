package com.hamdiwanis.d2.editor;

import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.Disposer;
import com.intellij.openapi.vfs.*;
import com.intellij.openapi.vfs.newvfs.RefreshQueue;
import com.yegor256.Jaxec;
import org.intellij.images.editor.ImageDocument;
import org.intellij.images.editor.ImageEditor;
import org.intellij.images.editor.ImageZoomModel;
import org.intellij.images.fileTypes.ImageFileTypeManager;
import org.intellij.images.thumbnail.actionSystem.ThumbnailViewActions;
import org.intellij.images.vfs.IfsUtil;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;

public final class ImageEditorImpl implements ImageEditor {
    private final Project project;
    private final VirtualFile file;

    private final VirtualFile contentFile;
    private final ImageEditorUI editorUI;
    private boolean disposed;

    private boolean skipNextImageGeneration = false;


    public ImageEditorImpl(@NotNull Project project, @NotNull VirtualFile file) {
        this(project, file, false, true);
    }

    public VirtualFile createFileIfNotExists(String filePath) {
        VirtualFileManager fileManager = VirtualFileManager.getInstance();
        VirtualFile file = fileManager.findFileByUrl("file://" + filePath);

        if (file == null) {
            file = LocalFileSystem.getInstance().refreshAndFindFileByPath(filePath);

            if (file == null) {
                try {
                    file = LocalFileSystem.getInstance().findFileByPath(filePath);
                    file = file.getParent().createChildData(this, file.getName());
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }

        return file;
    }

    /**
     * @param isEmbedded if it's true the toolbar and the image info are disabled and an image is left-side aligned
     * @param isOpaque if it's false, all components of the editor are transparent
     */
    public ImageEditorImpl(@NotNull Project project, @NotNull VirtualFile file, boolean isEmbedded, boolean isOpaque) {
        this.project = project;
        this.contentFile = file;
        this.file = createFileIfNotExists(file.getPath().replace(".d2", ".svg"));

        this.refreshFile();

        editorUI = new ImageEditorUI(this, isEmbedded, isOpaque);
        Disposer.register(this, editorUI);

        VirtualFileManager.getInstance().addVirtualFileListener(new VirtualFileListener() {
            @Override
            public void propertyChanged(@NotNull VirtualFilePropertyEvent event) {
                ImageEditorImpl.this.propertyChanged(event);
            }

            @Override
            public void contentsChanged(@NotNull VirtualFileEvent event) {
               ImageEditorImpl.this.contentsChanged(event);
            }
        }, this);

        setValue(file);
    }

    void setValue(VirtualFile file) {
        try {
            editorUI.setImageProvider(IfsUtil.getImageProvider(file), IfsUtil.getFormat(file));
        }
        catch (Exception e) {
            //     Error loading image file
            editorUI.setImageProvider(null, null);
        }
    }

    @Override
    public boolean isValid() {
        ImageDocument document = editorUI.getImageComponent().getDocument();
        return document.getValue() != null;
    }

    @Override
    public ImageEditorUI getComponent() {
        return editorUI;
    }

    @Override
    public JComponent getContentComponent() {
        return editorUI.getImageComponent();
    }

    @Override
    @NotNull
    public VirtualFile getFile() {
        return file;
    }

    @Override
    @NotNull
    public Project getProject() {
        return project;
    }

    @Override
    public ImageDocument getDocument() {
        return editorUI.getImageComponent().getDocument();
    }

    @Override
    public void setTransparencyChessboardVisible(boolean visible) {
        editorUI.getImageComponent().setTransparencyChessboardVisible(visible);
        editorUI.repaint();
    }

    @Override
    public boolean isTransparencyChessboardVisible() {
        return editorUI.getImageComponent().isTransparencyChessboardVisible();
    }

    @Override
    public boolean isEnabledForActionPlace(String place) {
        // Disable for thumbnails action
        return !ThumbnailViewActions.ACTION_PLACE.equals(place);
    }

    @Override
    public void setGridVisible(boolean visible) {
        editorUI.getImageComponent().setGridVisible(visible);
        editorUI.repaint();
    }

    @Override
    public void setEditorBackground(Color color) {
        editorUI.getImageComponent().getParent().setBackground(color);
    }

    @Override
    public void setBorderVisible(boolean visible) {
        editorUI.getImageComponent().setBorderVisible(visible);
    }

    @Override
    public boolean isGridVisible() {
        return editorUI.getImageComponent().isGridVisible();
    }

    @Override
    public boolean isDisposed() {
        return disposed;
    }

    @Override
    public ImageZoomModel getZoomModel() {
        return editorUI.getZoomModel();
    }

    @Override
    public void dispose() {
        disposed = true;
    }

    void propertyChanged(@NotNull VirtualFilePropertyEvent event) {
        if (file.equals(event.getFile())) {
            // Change document
            file.refresh(true, false, () -> {
                if (ImageFileTypeManager.getInstance().isImage(file)) {
                    setValue(file);
                }
                else {
                    setValue(null);
                    // Close editor
                    FileEditorManager editorManager = FileEditorManager.getInstance(project);
                    editorManager.closeFile(file);
                }
            });
        }
    }

    void contentsChanged(@NotNull VirtualFileEvent event) {
        if (contentFile.getPath().equals(event.getFile().getPath())) {
            // Change document
            refreshFile();
        }
    }

    public void refreshFile() {
        // this.compileFile();
        Runnable postRunnable = () -> {
            setValue(file);
            // this.contentFile.refresh(true, false);
        };
        RefreshQueue.getInstance().refresh(true, false, postRunnable, ModalityState.current(), file);
    }

    private void compileFile() {
        if(this.skipNextImageGeneration) {
            this.skipNextImageGeneration = false;
            return;
        }

        var filePath = this.contentFile.getPath();
        var generateOut = new Jaxec("d2", "--scale", "1.5", filePath, this.file.getPath()).withCheck(false).exec();
        System.out.println(generateOut);
        var formatOut = new Jaxec("d2", "fmt",filePath).withCheck(false).exec();
        this.skipNextImageGeneration = true;
        System.out.println(formatOut);
    }
}

