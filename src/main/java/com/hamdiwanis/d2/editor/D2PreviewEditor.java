package com.hamdiwanis.d2.editor;

import com.hamdiwanis.d2.exec.D2CheckCache;
import com.hamdiwanis.d2.exec.D2Executable;
import com.hamdiwanis.d2.exec.D2Problem;
import com.hamdiwanis.d2.exec.D2Runner;
import com.hamdiwanis.d2.psi.D2Imports;
import com.hamdiwanis.d2.settings.D2Configurable;
import com.hamdiwanis.d2.settings.D2Settings;
import com.intellij.icons.AllIcons;
import com.intellij.ide.BrowserUtil;
import com.intellij.ide.ui.LafManagerListener;
import com.intellij.notification.NotificationGroupManager;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.ActionToolbar;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.DefaultActionGroup;
import com.intellij.openapi.actionSystem.Presentation;
import com.intellij.openapi.actionSystem.ex.CustomComponentAction;
import com.intellij.openapi.actionSystem.impl.ActionButtonWithText;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.editor.EditorFactory;
import com.intellij.openapi.editor.event.CaretEvent;
import com.intellij.openapi.editor.event.CaretListener;
import com.intellij.openapi.fileEditor.OpenFileDescriptor;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.util.concurrency.AppExecutorUtil;
import com.intellij.openapi.application.WriteAction;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.colors.EditorColorsManager;
import com.intellij.openapi.editor.event.DocumentEvent;
import com.intellij.openapi.editor.event.DocumentListener;
import com.intellij.openapi.fileChooser.FileChooserFactory;
import com.intellij.openapi.fileChooser.FileSaverDescriptor;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.fileEditor.FileDocumentManagerListener;
import com.intellij.openapi.fileEditor.FileEditor;
import com.intellij.openapi.fileEditor.FileEditorState;
import com.intellij.openapi.options.ShowSettingsUtil;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.Task;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.popup.JBPopupFactory;
import com.intellij.openapi.util.UserDataHolderBase;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.vfs.VirtualFileWrapper;
import com.intellij.ui.SimpleTextAttributes;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBPanelWithEmptyText;
import com.intellij.ui.jcef.JBCefApp;
import com.intellij.util.Alarm;
import com.intellij.util.messages.MessageBusConnection;
import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.UIUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.event.HierarchyEvent;
import java.beans.PropertyChangeListener;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The preview half of the D2 editor. Renders the editor's text (saved or not) with d2 on a background
 * thread and shows the result. A diagram that does not compile is skipped: the last valid render stays.
 */
final class D2PreviewEditor extends UserDataHolderBase implements FileEditor {

    private static final Logger LOG = Logger.getInstance(D2PreviewEditor.class);
    private static final String CARD_DIAGRAM = "diagram";
    private static final String CARD_MESSAGE = "message";

    private final Project project;
    private final VirtualFile file;
    private final @Nullable Document document;

    private final JPanel root = new JPanel(new BorderLayout());
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JBPanelWithEmptyText message = new JBPanelWithEmptyText();
    private final JBLabel status = new JBLabel();
    private final @Nullable D2SvgView view;

    private final Alarm alarm = new Alarm(Alarm.ThreadToUse.POOLED_THREAD, this);
    private final AtomicReference<D2Runner.Handle> running = new AtomicReference<>();
    /** The text changed while the preview was hidden; render when it is shown again. */
    private boolean stale = true;
    private volatile boolean disposed;
    private @Nullable String lastSvg;
    private final Alarm caretAlarm = new Alarm(Alarm.ThreadToUse.POOLED_THREAD, this);
    /** The board on screen, as {@code [kind, name, ...]}; empty is the root board. */
    private volatile List<String> board = List.of();
    /** The boards the file had when it was last looked at; the switcher is shown when there are any. */
    private volatile List<List<String>> boards = List.of();
    /** The board the caret was in last; the preview follows the caret when it moves to another one. */
    private List<String> caretBoard = List.of();

    D2PreviewEditor(@NotNull Project project, @NotNull VirtualFile file) {
        this.project = project;
        this.file = file;
        this.document = FileDocumentManager.getInstance().getDocument(file);
        this.view = JBCefApp.isSupported() ? new D2SvgView(this) : null;

        content.add(message, CARD_MESSAGE);
        if (view != null) {
            content.add(view.getComponent(), CARD_DIAGRAM);
        }
        root.add(createToolbar(), BorderLayout.NORTH);
        root.add(content, BorderLayout.CENTER);
        showMessage(view == null
                ? "The preview needs the embedded browser (JCEF), which this IDE runtime does not provide."
                : "Rendering...");
        applyColors();

        if (document != null) {
            document.addDocumentListener(new DocumentListener() {
                @Override
                public void documentChanged(@NotNull DocumentEvent event) {
                    if (D2Settings.get().liveRender) {
                        schedule(D2Settings.get().renderDelayMs, false);
                    }
                }
            }, this);
        }

        if (document != null && view != null) {
            view.onOpen(this::open);
            EditorFactory.getInstance().getEventMulticaster().addCaretListener(new CaretListener() {
                @Override
                public void caretPositionChanged(@NotNull CaretEvent event) {
                    if (event.getEditor().getDocument() == document && event.getCaret() == event.getEditor().getCaretModel().getPrimaryCaret()) {
                        followCaret(event.getEditor().getCaretModel().getOffset());
                    }
                }
            }, this);
        }

        MessageBusConnection bus = ApplicationManager.getApplication().getMessageBus().connect(this);
        bus.subscribe(FileDocumentManagerListener.TOPIC, new FileDocumentManagerListener() {
            @Override
            public void beforeDocumentSaving(@NotNull Document saved) {
                if (saved == document) {
                    schedule(50, true);
                }
            }
        });
        bus.subscribe(LafManagerListener.TOPIC, source -> {
            applyColors();
            schedule(0, false);
        });
        bus.subscribe(D2Settings.CHANGED, () -> schedule(0, false));

        root.addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && root.isShowing() && stale) {
                schedule(0, false);
            }
        });
    }

    // ---- rendering ----

    /**
     * @param save  the document is being saved: render even when hidden, and write the .svg file if enabled
     */
    private void schedule(int delayMs, boolean save) {
        if (disposed || document == null) {
            return;
        }
        boolean writeFile = save && D2Settings.get().writeSvgNextToSource;
        if (!root.isShowing() && !writeFile) {
            stale = true;
            return;
        }
        stale = false;
        D2Runner.Handle previous = running.getAndSet(null);
        if (previous != null) {
            previous.cancel();
        }
        alarm.cancelAllRequests();
        alarm.addRequest(() -> render(writeFile), delayMs);
    }

    private void render(boolean writeFile) {
        if (disposed || document == null) {
            return;
        }
        if (D2Executable.find() == null) {
            onUiThread(this::showMissingExecutable);
            return;
        }
        // An immutable snapshot, safe to take from a background thread without a read action.
        String text = document.getImmutableCharSequence().toString();
        File workDir = file.isInLocalFileSystem() && file.getParent() != null ? new File(file.getParent().getPath()) : null;

        // The board on screen may have been renamed or removed since it was chosen.
        List<List<String>> known = ReadAction.computeBlocking(() -> {
            PsiFile psi = disposed || project.isDisposed() ? null : PsiDocumentManager.getInstance(project).getPsiFile(document);
            return psi == null ? List.<List<String>>of() : D2PreviewLink.boards(psi);
        });
        boards = known;
        String imported = importedText();
        List<String> shown = board;
        if (!shown.isEmpty() && !known.contains(shown)) {
            shown = List.of();
            board = shown;
        }
        String target = D2PreviewLink.target(shown);

        D2Runner.Handle handle = new D2Runner.Handle();
        running.set(handle);
        // The error check may just have found that this text does not compile: then there is nothing to render.
        List<D2Problem> checked = writeFile ? null : D2CheckCache.get(text, workDir);
        if (checked != null && D2CheckCache.hasErrors(checked)) {
            D2Runner.Result failed = D2Runner.Result.failed(checked);
            onUiThread(() -> {
                if (!handle.isCancelled()) {
                    showFailure(failed);
                }
            });
            return;
        }
        D2Runner.Result result = D2Runner.renderSvg(text, workDir, handle, false, target, imported);
        if (handle.isCancelled() || result.cancelled()) {
            return;
        }
        // And the other way round: what this run found out saves the error check a run of its own.
        if (result.ok()) {
            if (checked == null) {
                D2CheckCache.put(text, workDir, List.of());
            }
        } else if (result.problems().stream().anyMatch(problem -> problem.line() > 0)) {
            D2CheckCache.put(text, workDir, result.problems());
        }
        // The saved file is always the root board in the light theme; render again if the preview shows something else.
        String svgForFile = null;
        if (writeFile && result.ok()) {
            if (D2Runner.usesDarkTheme() || !target.isEmpty()) {
                D2Runner.Result light = D2Runner.renderSvg(text, workDir, handle, true, "", imported);
                svgForFile = light.ok() ? light.stdout() : null;
            } else {
                svgForFile = result.stdout();
            }
        }
        String toWrite = svgForFile;
        onUiThread(() -> {
            if (handle.isCancelled()) {
                return;
            }
            if (result.ok()) {
                showSvg(result.stdout());
                if (toWrite != null) {
                    writeSvgNextToSource(toWrite);
                }
            } else {
                showFailure(result);
            }
        });
    }

    /** The text of every file the diagram imports, directly or through another import. */
    private String importedText() {
        return ReadAction.computeBlocking(() -> {
            PsiFile psi = disposed || project.isDisposed() || document == null ? null : PsiDocumentManager.getInstance(project).getPsiFile(document);
            StringBuilder all = new StringBuilder();
            if (psi != null) {
                for (PsiFile other : D2Imports.imported(psi)) {
                    all.append(other.getText()).append('\n');
                }
            }
            return all.toString();
        });
    }

    // ---- text and diagram together ----

    /** A shape or connection was clicked in the diagram: put the caret where it is written. */
    private void open(String id) {
        if (document == null || project.isDisposed()) {
            return;
        }
        List<String> shown = board;
        ReadAction.nonBlocking(() -> {
            PsiFile psi = PsiDocumentManager.getInstance(project).getPsiFile(document);
            PsiElement element = psi == null ? null : D2PreviewLink.find(psi, shown, id);
            return element == null ? -1 : element.getTextOffset();
        }).expireWith(this).finishOnUiThread(ModalityState.any(), offset -> {
            if (offset >= 0 && file.isValid()) {
                new OpenFileDescriptor(project, file, offset).navigate(true);
            }
        }).submit(AppExecutorUtil.getAppExecutorService());
    }

    /** The caret moved: mark its shape in the diagram, and show its board if it is in another one. */
    private void followCaret(int offset) {
        if (disposed || document == null || view == null) {
            return;
        }
        caretAlarm.cancelAllRequests();
        caretAlarm.addRequest(() -> {
            D2PreviewLink.Place place = ReadAction.computeBlocking(() -> {
                PsiFile psi = disposed || project.isDisposed() ? null : PsiDocumentManager.getInstance(project).getPsiFile(document);
                return psi == null || offset > psi.getTextLength() ? null : D2PreviewLink.at(psi, offset);
            });
            if (place == null) {
                return;
            }
            onUiThread(() -> {
                view.highlight(place.id());
                if (!place.board().equals(caretBoard)) {
                    caretBoard = place.board();
                    showBoard(place.board());
                }
            });
        }, 150);
    }

    private void showBoard(List<String> wanted) {
        if (!wanted.equals(board)) {
            board = wanted;
            stale = true;
            schedule(0, false);
        }
    }

    private static String boardName(List<String> board) {
        return board.isEmpty() ? "Root board" : D2PreviewLink.target(board);
    }

    private void onUiThread(Runnable action) {
        ApplicationManager.getApplication().invokeLater(() -> {
            if (!disposed) {
                action.run();
            }
        });
    }

    private void showSvg(String svg) {
        lastSvg = svg;
        status.setText("");
        status.setIcon(null);
        status.setToolTipText(null);
        if (view != null) {
            view.setSvg(svg);
            cards.show(content, CARD_DIAGRAM);
        }
    }

    /** The diagram does not compile: keep what is shown and only say so in the toolbar. */
    private void showFailure(D2Runner.Result result) {
        String error = result.errorText();
        if (lastSvg != null) {
            status.setIcon(AllIcons.General.Warning);
            status.setText("Has errors. Showing the last valid render");
            status.setToolTipText("<html><pre>" + escapeHtml(error) + "</pre></html>");
        } else if (view != null) {
            showMessage("The diagram has errors, so there is nothing to show yet.");
            message.getEmptyText().appendLine(firstLine(error), SimpleTextAttributes.GRAYED_ATTRIBUTES, null);
        }
    }

    private void showMissingExecutable() {
        if (view == null) {
            return;
        }
        lastSvg = null;
        showMessage("d2 was not found.");
        message.getEmptyText()
                .appendLine("Install D2", SimpleTextAttributes.LINK_PLAIN_ATTRIBUTES,
                        e -> BrowserUtil.browse("https://d2lang.com/tour/install"))
                .appendLine("Set the path in Settings", SimpleTextAttributes.LINK_PLAIN_ATTRIBUTES,
                        e -> ShowSettingsUtil.getInstance().showSettingsDialog(project, D2Configurable.class));
    }

    private void showMessage(String text) {
        message.getEmptyText().clear();
        message.getEmptyText().setText(text);
        cards.show(content, CARD_MESSAGE);
        status.setText("");
        status.setIcon(null);
    }

    private void applyColors() {
        var background = EditorColorsManager.getInstance().getGlobalScheme().getDefaultBackground();
        message.setBackground(background);
        if (view != null) {
            view.setBackground(background);
        }
    }

    private static String firstLine(String text) {
        int end = text.indexOf('\n');
        return end < 0 ? text : text.substring(0, end);
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    // ---- files ----

    private void writeSvgNextToSource(String svg) {
        VirtualFile parent = file.getParent();
        if (parent == null || !file.isValid() || !file.isInLocalFileSystem() || !parent.isWritable()) {
            return;
        }
        String name = file.getNameWithoutExtension() + ".svg";
        byte[] bytes = svg.getBytes(StandardCharsets.UTF_8);
        try {
            WriteAction.run(() -> {
                VirtualFile target = parent.findChild(name);
                if (target == null) {
                    target = parent.createChildData(this, name);
                } else if (target.isDirectory() || Arrays.equals(target.contentsToByteArray(), bytes)) {
                    return;
                }
                target.setBinaryContent(bytes);
            });
        } catch (IOException e) {
            LOG.warn("Could not write " + name, e);
            notify("Could not write " + name + ": " + e.getMessage(), NotificationType.WARNING);
        }
    }

    private void export(String extension) {
        if (document == null) {
            return;
        }
        FileSaverDescriptor descriptor = new FileSaverDescriptor("Export Diagram", "Save the diagram as " + extension.toUpperCase(), extension);
        VirtualFileWrapper target = FileChooserFactory.getInstance().createSaveFileDialog(descriptor, project)
                .save(file.getParent(), file.getNameWithoutExtension() + "." + extension);
        if (target == null) {
            return;
        }
        File output = target.getFile();
        String text = document.getText();
        File workDir = file.isInLocalFileSystem() && file.getParent() != null ? new File(file.getParent().getPath()) : null;
        new Task.Backgroundable(project, "Exporting diagram to " + output.getName()) {
            @Override
            public void run(@NotNull ProgressIndicator indicator) {
                D2Runner.Result result = D2Runner.renderToFile(text, workDir, output, importedText());
                if (result.ok()) {
                    LocalFileSystem.getInstance().refreshAndFindFileByIoFile(output);
                    D2PreviewEditor.this.notify("Exported " + output.getName(), NotificationType.INFORMATION);
                } else {
                    D2PreviewEditor.this.notify("Export failed: " + result.errorText(), NotificationType.ERROR);
                }
            }
        }.queue();
    }

    private void notify(String content, NotificationType type) {
        NotificationGroupManager.getInstance().getNotificationGroup("D2")
                .createNotification("D2", content, type).notify(project);
    }

    // ---- toolbar ----

    private JComponent createToolbar() {
        DefaultActionGroup group = new DefaultActionGroup();
        group.add(new ViewAction("Zoom In", AllIcons.General.ZoomIn, () -> view.zoomBy(1.25)));
        group.add(new ViewAction("Zoom Out", AllIcons.General.ZoomOut, () -> view.zoomBy(0.8)));
        group.add(new ViewAction("Actual Size", AllIcons.General.ActualZoom, () -> view.actualSize()));
        group.add(new ViewAction("Fit to Window", AllIcons.General.FitContent, () -> view.fit()));
        group.addSeparator();
        group.add(new BoardAction());
        group.add(new DumbAwareAction("Render Now", "Render the diagram again", AllIcons.Actions.Refresh) {
            @Override
            public void actionPerformed(@NotNull AnActionEvent e) {
                D2Executable.invalidate();
                stale = true;
                schedule(0, false);
            }
        });
        group.add(new DumbAwareAction("Export...", "Save the diagram as SVG, PNG or PDF", AllIcons.ToolbarDecorator.Export) {
            @Override
            public void actionPerformed(@NotNull AnActionEvent e) {
                JBPopupFactory.getInstance()
                        .createPopupChooserBuilder(List.of("svg", "png", "pdf"))
                        .setTitle("Export As")
                        .setRenderer(new com.intellij.ui.SimpleListCellRenderer<String>() {
                            @Override
                            public void customize(@NotNull javax.swing.JList<? extends String> list, String value, int index,
                                                  boolean selected, boolean hasFocus) {
                                setText(value.toUpperCase());
                            }
                        })
                        .setItemChosenCallback(D2PreviewEditor.this::export)
                        .createPopup()
                        .showInBestPositionFor(e.getDataContext());
            }
        });
        group.add(new DumbAwareAction("D2 Settings", "Layout engine, theme and preview options", AllIcons.General.Settings) {
            @Override
            public void actionPerformed(@NotNull AnActionEvent e) {
                ShowSettingsUtil.getInstance().showSettingsDialog(project, D2Configurable.class);
            }
        });

        ActionToolbar toolbar = ActionManager.getInstance().createActionToolbar("D2Preview", group, true);
        toolbar.setTargetComponent(root);

        status.setBorder(JBUI.Borders.empty(0, 8));
        status.setFont(UIUtil.getLabelFont(UIUtil.FontSize.SMALL));
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(toolbar.getComponent(), BorderLayout.WEST);
        panel.add(status, BorderLayout.CENTER);
        panel.setBorder(JBUI.Borders.customLineBottom(JBUI.CurrentTheme.CustomFrameDecorations.separatorForeground()));
        return panel;
    }

    /** Chooses which board to show; only there when the diagram has layers, scenarios or steps. */
    private final class BoardAction extends DumbAwareAction implements CustomComponentAction {
        BoardAction() {
            super("Board", "Show another board of the diagram: a layer, scenario or step", AllIcons.Actions.GroupBy);
        }

        @Override
        public @NotNull JComponent createCustomComponent(@NotNull Presentation presentation, @NotNull String place) {
            return new ActionButtonWithText(this, presentation, place, ActionToolbar.DEFAULT_MINIMUM_BUTTON_SIZE);
        }

        @Override
        public void actionPerformed(@NotNull AnActionEvent e) {
            List<List<String>> choices = new java.util.ArrayList<>();
            choices.add(List.of());
            choices.addAll(boards);
            JBPopupFactory.getInstance()
                    .createPopupChooserBuilder(choices)
                    .setTitle("Show Board")
                    .setRenderer(new com.intellij.ui.SimpleListCellRenderer<List<String>>() {
                        @Override
                        public void customize(@NotNull javax.swing.JList<? extends List<String>> list, List<String> value, int index,
                                              boolean selected, boolean hasFocus) {
                            setText(boardName(value));
                        }
                    })
                    .setSelectedValue(board, true)
                    .setItemChosenCallback(D2PreviewEditor.this::showBoard)
                    .createPopup()
                    .showInBestPositionFor(e.getDataContext());
        }

        @Override
        public void update(@NotNull AnActionEvent e) {
            e.getPresentation().setVisible(!boards.isEmpty());
            e.getPresentation().setText(boardName(board));
        }

        @Override
        public @NotNull ActionUpdateThread getActionUpdateThread() {
            return ActionUpdateThread.EDT;
        }
    }

    /** A zoom action; enabled once there is a diagram to look at. */
    private final class ViewAction extends DumbAwareAction {
        private final Runnable action;

        ViewAction(String text, Icon icon, Runnable action) {
            super(text, null, icon);
            this.action = action;
        }

        @Override
        public void actionPerformed(@NotNull AnActionEvent e) {
            action.run();
        }

        @Override
        public void update(@NotNull AnActionEvent e) {
            e.getPresentation().setEnabled(view != null && lastSvg != null);
        }

        @Override
        public @NotNull ActionUpdateThread getActionUpdateThread() {
            return ActionUpdateThread.EDT;
        }
    }

    // ---- FileEditor ----

    @Override
    public @NotNull JComponent getComponent() {
        return root;
    }

    @Override
    public @Nullable JComponent getPreferredFocusedComponent() {
        return view == null ? root : view.getComponent();
    }

    @Override
    public @NotNull String getName() {
        return "D2 Preview";
    }

    @Override
    public @NotNull VirtualFile getFile() {
        return file;
    }

    @Override
    public void setState(@NotNull FileEditorState state) {
    }

    @Override
    public boolean isModified() {
        return false;
    }

    @Override
    public boolean isValid() {
        return file.isValid();
    }

    @Override
    public void addPropertyChangeListener(@NotNull PropertyChangeListener listener) {
    }

    @Override
    public void removePropertyChangeListener(@NotNull PropertyChangeListener listener) {
    }

    @Override
    public void dispose() {
        disposed = true;
        D2Runner.Handle handle = running.getAndSet(null);
        if (handle != null) {
            handle.cancel();
        }
    }
}
