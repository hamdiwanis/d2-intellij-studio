package com.hamdiwanis.d2.gutter;

import com.intellij.codeInsight.daemon.DaemonCodeAnalyzer;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.IconLoader;
import com.intellij.openapi.util.io.FileUtil;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.ui.scale.JBUIScale;
import com.intellij.util.ImageLoader;
import com.intellij.util.IconUtil;
import com.intellij.util.io.HttpRequests;
import com.intellij.util.ui.ImageUtil;
import com.intellij.util.ui.JBImageIcon;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.Icon;
import java.awt.Image;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The pictures behind {@code icon:} values, scaled for the gutter. A picture is fetched once, in the background;
 * the gutter shows it from the next highlighting pass on.
 */
public final class D2IconCache {

    private static final Logger LOG = Logger.getInstance(D2IconCache.class);
    private static final int MAX_ENTRIES = 200;
    private static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final int SIZE = 16;

    /** Empty = tried and could not be shown. The oldest entries go first. */
    private static final Map<String, Optional<Icon>> ICONS = Collections.synchronizedMap(new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Optional<Icon>> eldest) {
            return size() > MAX_ENTRIES;
        }
    });
    private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();

    private D2IconCache() {
    }

    /** True for what can be fetched: a web address, or a path to a picture next to the diagram. */
    public static boolean isLoadable(@NotNull String value) {
        return !value.isBlank() && !value.contains("${") && !value.contains("\n");
    }

    /**
     * The picture, or null when it is not there (yet). The first call for an address starts fetching it.
     *
     * @param source the diagram, for paths relative to it and to refresh its gutter when the picture arrives
     */
    public static @Nullable Icon get(@NotNull String value, @NotNull Project project, @Nullable VirtualFile source) {
        boolean remote = value.startsWith("http://") || value.startsWith("https://");
        VirtualFile local = remote || source == null || source.getParent() == null ? null
                : source.getParent().findFileByRelativePath(value);
        if (!remote && (local == null || local.isDirectory())) {
            return null;
        }
        if (remote && ApplicationManager.getApplication().isUnitTestMode()) {
            return null; // tests stay off the network
        }
        String key = remote ? value : local.getPath() + "@" + local.getModificationStamp();
        Optional<Icon> known = ICONS.get(key);
        if (known != null) {
            return known.orElse(null);
        }
        if (LOADING.add(key)) {
            ApplicationManager.getApplication().executeOnPooledThread(() -> {
                Icon icon = null;
                try {
                    byte[] bytes = remote
                            ? HttpRequests.request(value).connectTimeout(4000).readTimeout(8000).readBytes(null)
                            : local.contentsToByteArray();
                    icon = bytes.length > MAX_BYTES ? null : icon(bytes);
                } catch (IOException | RuntimeException e) {
                    LOG.debug("Could not load the icon " + value, e);
                }
                ICONS.put(key, Optional.ofNullable(icon));
                LOADING.remove(key);
                // Tests highlight again themselves, and the test framework forbids a restart while they do.
                if (icon != null && !ApplicationManager.getApplication().isUnitTestMode()) {
                    ApplicationManager.getApplication().invokeLater(() -> {
                        if (!project.isDisposed()) {
                            DaemonCodeAnalyzer.getInstance(project).restart("D2 icon loaded");
                        }
                    });
                }
            });
        }
        return null;
    }

    private static @Nullable Icon icon(byte[] bytes) throws IOException {
        int size = JBUIScale.scale(SIZE);
        // Most D2 icons are SVG; the start of the file tells.
        String head = new String(bytes, 0, Math.min(bytes.length, 1024), StandardCharsets.UTF_8);
        if (head.contains("<svg") || head.contains("<?xml")) {
            // The platform draws SVG icons from a file; the copy lives until the IDE closes.
            File copy = FileUtil.createTempFile("d2-icon", ".svg", true);
            FileUtil.writeToFile(copy, bytes);
            Icon icon = IconLoader.findIcon(copy.toURI().toURL());
            int larger = icon == null ? 0 : Math.max(icon.getIconWidth(), icon.getIconHeight());
            return larger <= 1 ? null : IconUtil.scale(icon, null, (float) size / larger);
        }
        Image image = ImageLoader.loadFromBytes(bytes);
        if (image == null || image.getWidth(null) <= 0 || image.getHeight(null) <= 0) {
            return null;
        }
        double ratio = Math.min((double) size / image.getWidth(null), (double) size / image.getHeight(null));
        int width = Math.max(1, (int) Math.round(image.getWidth(null) * ratio));
        int height = Math.max(1, (int) Math.round(image.getHeight(null) * ratio));
        return new JBImageIcon(ImageUtil.scaleImage(image, width, height));
    }
}
