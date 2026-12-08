package com.hamdiwanis.d2.settings;

import com.intellij.codeInsight.daemon.DaemonCodeAnalyzer;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectManager;
import com.hamdiwanis.d2.exec.D2Executable;
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory;
import com.intellij.openapi.options.Configurable;
import com.intellij.openapi.ui.ComboBox;
import com.intellij.openapi.ui.TextBrowseFolderListener;
import com.intellij.openapi.ui.TextFieldWithBrowseButton;
import com.intellij.ui.components.JBCheckBox;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBTextField;
import com.intellij.util.ui.FormBuilder;
import com.intellij.util.ui.UIUtil;
import org.jetbrains.annotations.Nls;
import org.jetbrains.annotations.Nullable;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class D2Configurable implements Configurable {

    /** Theme ids as listed by {@code d2 themes}. */
    private static final Map<Integer, String> THEMES = new LinkedHashMap<>();

    static {
        THEMES.put(0, "Neutral Default");
        THEMES.put(1, "Neutral Grey");
        THEMES.put(3, "Flagship Terrastruct");
        THEMES.put(4, "Cool Classics");
        THEMES.put(5, "Mixed Berry Blue");
        THEMES.put(6, "Grape Soda");
        THEMES.put(7, "Aubergine");
        THEMES.put(8, "Colorblind Clear");
        THEMES.put(100, "Vanilla Nitro Cola");
        THEMES.put(101, "Orange Creamsicle");
        THEMES.put(102, "Shirley Temple");
        THEMES.put(103, "Earth Tones");
        THEMES.put(104, "Everglade Green");
        THEMES.put(105, "Buttered Toast");
        THEMES.put(200, "Dark Mauve");
        THEMES.put(201, "Dark Flagship Terrastruct");
        THEMES.put(300, "Terminal");
        THEMES.put(301, "Terminal Grayscale");
        THEMES.put(302, "Origami");
        THEMES.put(303, "C4");
    }

    private record Theme(int id, String name) {
        @Override
        public String toString() {
            return name + " (" + id + ")";
        }
    }

    private static final String DEFAULT_LAYOUT = "d2 default (dagre)";

    private JPanel panel;
    private TextFieldWithBrowseButton executable;
    private JBLabel detected;
    private ComboBox<String> layout;
    private ComboBox<Theme> lightTheme;
    private ComboBox<Theme> darkTheme;
    private JBCheckBox followIdeTheme;
    private JBCheckBox sketch;
    private JBCheckBox liveRender;
    private JBCheckBox useLanguageServer;
    private JBCheckBox ownColours;
    private JSpinner renderDelay;
    private JBCheckBox writeSvg;
    private JSpinner timeout;

    @Override
    public @Nls String getDisplayName() {
        return "D2";
    }

    @Override
    public @Nullable JComponent createComponent() {
        executable = new TextFieldWithBrowseButton();
        executable.addBrowseFolderListener(new TextBrowseFolderListener(
                FileChooserDescriptorFactory.createSingleFileOrExecutableAppDescriptor().withTitle("Select the d2 Executable")));
        if (executable.getTextField() instanceof JBTextField field) {
            field.getEmptyText().setText("Detect automatically");
        }
        detected = new JBLabel();
        detected.setFontColor(UIUtil.FontColor.BRIGHTER);
        detected.setFont(UIUtil.getLabelFont(UIUtil.FontSize.SMALL));

        layout = new ComboBox<>(new String[]{"tala", "elk", "dagre", DEFAULT_LAYOUT});
        layout.setEditable(true);
        lightTheme = new ComboBox<>(themes());
        darkTheme = new ComboBox<>(themes());
        followIdeTheme = new JBCheckBox("Use the dark theme while the IDE is dark");
        sketch = new JBCheckBox("Sketch mode (hand-drawn look)");
        liveRender = new JBCheckBox("Update the preview while typing");
        useLanguageServer = new JBCheckBox("Check for errors with d2's language server (d2 lsp) when available");
        ownColours = new JBCheckBox("Give every shape, class and variable its own colour in the editor");
        renderDelay = new JSpinner(new SpinnerNumberModel(400, 100, 5000, 100));
        writeSvg = new JBCheckBox("On save, write <name>.svg next to the .d2 file");
        timeout = new JSpinner(new SpinnerNumberModel(30, 1, 600, 1));
        liveRender.addActionListener(e -> renderDelay.setEnabled(liveRender.isSelected()));
        followIdeTheme.addActionListener(e -> darkTheme.setEnabled(followIdeTheme.isSelected()));

        panel = FormBuilder.createFormBuilder()
                .addLabeledComponent("d2 executable:", executable)
                .addComponentToRightColumn(detected)
                .addSeparator()
                .addLabeledComponent("Layout engine:", layout)
                .addTooltip("A diagram that sets layout-engine in vars.d2-config keeps its own engine. "
                        + "If this d2 version does not have the engine, d2's default is used.")
                .addLabeledComponent("Theme:", lightTheme)
                .addComponent(followIdeTheme)
                .addLabeledComponent("Dark theme:", darkTheme)
                .addComponent(sketch)
                .addSeparator()
                .addComponent(liveRender)
                .addLabeledComponent("Delay after typing (ms):", renderDelay)
                .addComponent(writeSvg)
                .addTooltip("An existing file with that name is overwritten. Only diagrams that render without errors are written.")
                .addComponent(useLanguageServer)
                .addComponent(ownColours)
                .addTooltip("One d2 process stays running and answers each check. Off, or with a d2 that has none: d2 validate runs for every check.")
                .addLabeledComponent("Give up rendering after (seconds):", timeout)
                .addComponentFillVertically(new JPanel(), 0)
                .getPanel();
        return panel;
    }

    private static Theme[] themes() {
        return THEMES.entrySet().stream().map(e -> new Theme(e.getKey(), e.getValue())).toArray(Theme[]::new);
    }

    private static void select(ComboBox<Theme> box, int id) {
        for (int i = 0; i < box.getItemCount(); i++) {
            if (box.getItemAt(i).id() == id) {
                box.setSelectedIndex(i);
                return;
            }
        }
        Theme custom = new Theme(id, "Custom");
        box.addItem(custom);
        box.setSelectedItem(custom);
    }

    private static int selected(ComboBox<Theme> box) {
        return box.getSelectedItem() instanceof Theme theme ? theme.id() : 0;
    }

    private String layoutValue() {
        Object item = layout.getEditor().getItem();
        String text = item == null ? "" : item.toString().trim();
        return text.equals(DEFAULT_LAYOUT) ? "" : text;
    }

    @Override
    public boolean isModified() {
        D2Settings.State s = D2Settings.get();
        return !Objects.equals(executable.getText().trim(), s.executablePath)
                || !Objects.equals(layoutValue(), s.layout)
                || selected(lightTheme) != s.lightTheme
                || selected(darkTheme) != s.darkTheme
                || followIdeTheme.isSelected() != s.followIdeTheme
                || sketch.isSelected() != s.sketch
                || liveRender.isSelected() != s.liveRender
                || useLanguageServer.isSelected() != s.useLanguageServer
                || ownColours.isSelected() != s.ownColours
                || (Integer) renderDelay.getValue() != s.renderDelayMs
                || writeSvg.isSelected() != s.writeSvgNextToSource
                || (Integer) timeout.getValue() != s.timeoutSeconds;
    }

    @Override
    public void apply() {
        D2Settings.State s = D2Settings.get();
        s.executablePath = executable.getText().trim();
        s.layout = layoutValue();
        s.lightTheme = selected(lightTheme);
        s.darkTheme = selected(darkTheme);
        s.followIdeTheme = followIdeTheme.isSelected();
        s.sketch = sketch.isSelected();
        s.liveRender = liveRender.isSelected();
        s.useLanguageServer = useLanguageServer.isSelected();
        boolean recolour = s.ownColours != ownColours.isSelected();
        s.ownColours = ownColours.isSelected();
        if (recolour) {
            for (Project project : ProjectManager.getInstance().getOpenProjects()) {
                DaemonCodeAnalyzer.getInstance(project).restart("D2 colours changed");
            }
        }
        s.renderDelayMs = (Integer) renderDelay.getValue();
        s.writeSvgNextToSource = writeSvg.isSelected();
        s.timeoutSeconds = (Integer) timeout.getValue();
        D2Executable.invalidate();
        D2Settings.fireChanged();
        updateDetected();
    }

    @Override
    public void reset() {
        D2Settings.State s = D2Settings.get();
        executable.setText(s.executablePath);
        layout.getEditor().setItem(s.layout.isEmpty() ? DEFAULT_LAYOUT : s.layout);
        select(lightTheme, s.lightTheme);
        select(darkTheme, s.darkTheme);
        followIdeTheme.setSelected(s.followIdeTheme);
        darkTheme.setEnabled(s.followIdeTheme);
        sketch.setSelected(s.sketch);
        liveRender.setSelected(s.liveRender);
        useLanguageServer.setSelected(s.useLanguageServer);
        ownColours.setSelected(s.ownColours);
        renderDelay.setValue(s.renderDelayMs);
        renderDelay.setEnabled(s.liveRender);
        writeSvg.setSelected(s.writeSvgNextToSource);
        timeout.setValue(s.timeoutSeconds);
        updateDetected();
    }

    private void updateDetected() {
        String found = D2Executable.find();
        detected.setText(found == null
                ? "d2 was not found. Install it from d2lang.com or choose the executable above."
                : "Using " + found);
    }

    @Override
    public void disposeUIResources() {
        panel = null;
    }
}
