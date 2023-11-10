package com.hamdiwanis.d2.editor;

import com.intellij.ide.structureView.StructureViewBuilder;
import com.intellij.openapi.fileEditor.FileEditorState;
import com.intellij.openapi.fileEditor.FileEditorStateLevel;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.Disposer;
import com.intellij.openapi.util.UserDataHolderBase;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.util.EventDispatcher;
import org.intellij.images.editor.ImageEditor;
import org.intellij.images.editor.ImageFileEditor;
import org.intellij.images.editor.ImageZoomModel;
import org.intellij.images.options.*;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;


final class ImageFileEditorImpl extends UserDataHolderBase implements ImageFileEditor, PropertyChangeListener {
    private static final String NAME = "ImageFileEditor";

    private final ImageEditor imageEditor;
    private final EventDispatcher<PropertyChangeListener> myDispatcher = EventDispatcher.create(PropertyChangeListener.class);

    ImageFileEditorImpl(@NotNull Project project, @NotNull VirtualFile file) {
        imageEditor = new ImageEditorImpl(project, file);
        Disposer.register(this, imageEditor);

        // Set background and grid default options
        Options options = OptionsManager.getInstance().getOptions();
        EditorOptions editorOptions = options.getEditorOptions();
        GridOptions gridOptions = editorOptions.getGridOptions();
        TransparencyChessboardOptions transparencyChessboardOptions = editorOptions.getTransparencyChessboardOptions();
        imageEditor.setGridVisible(gridOptions.isShowDefault());
        imageEditor.setTransparencyChessboardVisible(transparencyChessboardOptions.isShowDefault());

        ((ImageEditorImpl)imageEditor).getComponent().getImageComponent().addPropertyChangeListener(this);
    }

    @Override
    @NotNull
    public JComponent getComponent() {
        return imageEditor.getComponent();
    }

    @Override
    public JComponent getPreferredFocusedComponent() {
        return imageEditor.getContentComponent();
    }

    @Override
    @NotNull
    public String getName() {
        return NAME;
    }

    @Override
    @NotNull
    public FileEditorState getState(@NotNull FileEditorStateLevel level) {
        ImageZoomModel zoomModel = imageEditor.getZoomModel();
        return new ImageFileEditorState(
                imageEditor.isTransparencyChessboardVisible(),
                imageEditor.isGridVisible(),
                zoomModel.getZoomFactor(),
                zoomModel.isZoomLevelChanged());
    }

    @Override
    public void setState(@NotNull FileEditorState state) {
        if (state instanceof ImageFileEditorState) {
            Options options = OptionsManager.getInstance().getOptions();
            ZoomOptions zoomOptions = options.getEditorOptions().getZoomOptions();

            ImageFileEditorState editorState = (ImageFileEditorState)state;
            ImageZoomModel zoomModel = imageEditor.getZoomModel();
            imageEditor.setTransparencyChessboardVisible(editorState.isBackgroundVisible());
            imageEditor.setGridVisible(editorState.isGridVisible());
            if (editorState.isZoomFactorChanged() || !zoomOptions.isSmartZooming()) {
                zoomModel.setZoomFactor(editorState.getZoomFactor());
            }
            zoomModel.setZoomLevelChanged(editorState.isZoomFactorChanged());
        }
    }

    @Override
    public boolean isModified() {
        return false;
    }

    @Override
    public boolean isValid() {
        return true;
    }

    @Override
    public void addPropertyChangeListener(@NotNull PropertyChangeListener listener) {
        myDispatcher.addListener(listener);
    }

    @Override
    public void removePropertyChangeListener(@NotNull PropertyChangeListener listener) {
        myDispatcher.removeListener(listener);
    }

    @Override
    public void propertyChange(@NotNull PropertyChangeEvent event) {
        PropertyChangeEvent editorEvent = new PropertyChangeEvent(this, event.getPropertyName(), event.getOldValue(), event.getNewValue());
        myDispatcher.getMulticaster().propertyChange(editorEvent);
    }

    @Override
    public StructureViewBuilder getStructureViewBuilder() {
        return null;
    }

    @Override
    public void dispose() {
    }

    @Override
    @NotNull
    public ImageEditor getImageEditor() {
        return imageEditor;
    }

    @NotNull
    @Override
    public VirtualFile getFile() {
        return imageEditor.getFile();
    }
}
