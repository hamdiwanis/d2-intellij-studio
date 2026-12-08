package com.hamdiwanis.d2.settings;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import com.intellij.util.messages.Topic;
import com.intellij.util.xmlb.XmlSerializerUtil;
import org.jetbrains.annotations.NotNull;

/** Application-wide D2 settings (Settings | Tools | D2). */
@State(name = "D2Settings", storages = @Storage("d2.xml"))
public final class D2Settings implements PersistentStateComponent<D2Settings.State> {

    /** Fired on the application message bus after the settings were changed. */
    public static final Topic<Runnable> CHANGED = Topic.create("D2 settings changed", Runnable.class);

    public static final class State {
        /** Path to the d2 executable; empty = find it automatically. */
        public String executablePath = "";
        /** Layout engine passed as --layout; empty = d2's default (dagre). */
        public String layout = "tala";
        public int lightTheme = 0;
        public int darkTheme = 200;
        /** Use darkTheme while the IDE uses a dark theme. */
        public boolean followIdeTheme = true;
        public boolean sketch = false;
        /** Re-render while typing; when off the preview updates on save only. */
        public boolean liveRender = true;
        public int renderDelayMs = 400;
        /** On save, also write name.svg next to name.d2. */
        public boolean writeSvgNextToSource = true;
        public int timeoutSeconds = 30;
        /** Check for errors with d2's language server (one process that stays running) when this d2 has one. */
        public boolean useLanguageServer = true;
        /** Give every shape, class and variable a text colour of its own, instead of one colour per kind. */
        public boolean ownColours = false;
    }

    private State state = new State();

    public static D2Settings getInstance() {
        return ApplicationManager.getApplication().getService(D2Settings.class);
    }

    public static State get() {
        return getInstance().state;
    }

    @Override
    public @NotNull State getState() {
        return state;
    }

    @Override
    public void loadState(@NotNull State loaded) {
        XmlSerializerUtil.copyBean(loaded, state);
    }

    public static void fireChanged() {
        ApplicationManager.getApplication().getMessageBus().syncPublisher(CHANGED).run();
    }
}
