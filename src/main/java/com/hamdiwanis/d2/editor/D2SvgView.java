package com.hamdiwanis.d2.editor;

import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.util.Disposer;
import com.intellij.openapi.util.SystemInfo;
import com.intellij.ui.jcef.JBCefBrowser;
import com.intellij.ui.jcef.JBCefBrowserBase;
import com.intellij.ui.jcef.JBCefJSQuery;
import org.cef.browser.CefBrowser;
import org.cef.browser.CefFrame;
import org.cef.handler.CefLoadHandlerAdapter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.event.MouseWheelEvent;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Objects;
import java.util.function.Consumer;

/** Shows an SVG in an embedded browser with zooming and panning. Use from the EDT. */
final class D2SvgView implements Disposable {

    private static final Logger LOG = Logger.getInstance(D2SvgView.class);

    private static final String PAGE = page();

    private final JBCefBrowser browser = new JBCefBrowser();
    /** Carries the ID of a clicked shape from the page to the IDE. Has to exist before the page loads. */
    private final JBCefJSQuery opened = JBCefJSQuery.create((JBCefBrowserBase) browser);
    private @Nullable Consumer<String> onOpen;
    private @Nullable String highlighted;
    private boolean loaded;
    private String pendingSvg;
    private String background = "#ffffff";

    D2SvgView(@NotNull Disposable parent) {
        Disposer.register(parent, this);
        Disposer.register(this, browser);
        Disposer.register(browser, opened);
        opened.addHandler(id -> {
            ApplicationManager.getApplication().invokeLater(() -> {
                if (onOpen != null && !browser.isDisposed()) {
                    onOpen.accept(id);
                }
            });
            return null;
        });
        browser.getJBCefClient().addLoadHandler(new CefLoadHandlerAdapter() {
            @Override
            public void onLoadEnd(CefBrowser cefBrowser, CefFrame frame, int httpStatusCode) {
                if (frame.isMain()) {
                    ApplicationManager.getApplication().invokeLater(D2SvgView.this::onLoaded);
                }
            }
        }, browser.getCefBrowser());
        browser.loadHTML(PAGE);
        if (SystemInfo.isMac) {
            listenForPinch();
        }
        browser.getCefBrowser().getUIComponent().addMouseWheelListener(this::wheel);
    }

    /**
     * Scrolling pans, with Ctrl or Cmd it zooms. Done here because the IDE rounds what a trackpad reports to
     * whole steps of ten pixels before the page sees it, which makes a slow pan jump; here the diagram moves
     * by exactly what was scrolled. Only reached while the browser is drawn off screen (the IDE's default);
     * otherwise the page gets the wheel itself.
     */
    private void wheel(MouseWheelEvent event) {
        if (!loaded || event.isConsumed()) {
            return;
        }
        double turned = event.getPreciseWheelRotation();
        // macOS reports a tenth of the pixels scrolled; elsewhere one notch of the wheel is one unit.
        double pixels = SystemInfo.isMac ? turned * 10
                : turned * 16 * (event.getScrollType() == MouseWheelEvent.WHEEL_UNIT_SCROLL ? Math.max(1, event.getScrollAmount()) : 3);
        event.consume();
        if (pixels == 0 || !Double.isFinite(pixels)) {
            return;
        }
        if (event.isControlDown() || event.isMetaDown()) {
            js("wheelZoom(" + pixels + "," + event.getX() + "," + event.getY() + ")");
        } else if (event.isShiftDown()) { // a sideways scroll arrives with Shift set
            js("panBy(" + -pixels + ",0)");
        } else {
            js("panBy(0," + -pixels + ")");
        }
    }

    private static String page() {
        try (InputStream in = D2SvgView.class.getResourceAsStream("/d2/preview.html")) {
            return new String(Objects.requireNonNull(in).readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * A pinch on a Mac trackpad zooms. The embedded browser is drawn off screen and is only given wheel
     * events, so the gesture is taken from the JDK's macOS classes. They exist on macOS only and are opened
     * to plugins by the IDE's launcher, hence by name; without them the wheel with Cmd still zooms.
     */
    private void listenForPinch() {
        try {
            Class<?> listener = Class.forName("com.apple.eawt.event.MagnificationListener");
            Class<?> any = Class.forName("com.apple.eawt.event.GestureListener");
            Object proxy = Proxy.newProxyInstance(listener.getClassLoader(), new Class<?>[]{listener}, (self, method, args) -> {
                switch (method.getName()) {
                    case "magnify" -> {
                        Object event = args[0];
                        double by = (Double) event.getClass().getMethod("getMagnification").invoke(event);
                        if (Double.isFinite(by) && by > -0.9) {
                            js("pinch(" + (1 + by) + ")");
                        }
                        return null;
                    }
                    case "equals" -> {
                        return self == args[0];
                    }
                    case "hashCode" -> {
                        return System.identityHashCode(self);
                    }
                    case "toString" -> {
                        return "D2 preview pinch listener";
                    }
                    default -> {
                        return null;
                    }
                }
            });
            Class.forName("com.apple.eawt.event.GestureUtilities")
                    .getMethod("addGestureListenerTo", JComponent.class, any)
                    .invoke(null, browser.getComponent(), proxy);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOG.info("No trackpad pinch in the D2 preview: " + e);
        }
    }

    private void onLoaded() {
        loaded = true;
        js("window.d2Open = function (id) {" + opened.inject("id") + "};");
        js("setBackground('" + background + "')");
        highlight(highlighted);
        if (pendingSvg != null) {
            String svg = pendingSvg;
            pendingSvg = null;
            setSvg(svg);
        }
    }

    JComponent getComponent() {
        return browser.getComponent();
    }

    void setSvg(@NotNull String svg) {
        if (!loaded) {
            pendingSvg = svg;
            return;
        }
        // Base64 keeps quotes, newlines and non-ASCII text in the SVG out of the script source.
        js("setSvg('" + Base64.getEncoder().encodeToString(svg.getBytes(StandardCharsets.UTF_8)) + "')");
    }

    /** Called on the EDT with the ID of the shape or connection the user clicked. */
    void onOpen(@NotNull Consumer<String> handler) {
        onOpen = handler;
    }

    /** Marks the shape with this ID (as d2 writes it, e.g. {@code x.a}); null marks nothing. Kept across renders. */
    void highlight(@Nullable String id) {
        highlighted = id;
        js(id == null ? "highlight(null)"
                : "highlight(new TextDecoder('utf-8').decode(Uint8Array.from(atob('"
                + Base64.getEncoder().encodeToString(id.getBytes(StandardCharsets.UTF_8)) + "'), function (c) { return c.charCodeAt(0); })))");
    }

    void setBackground(@NotNull Color color) {
        background = String.format("#%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue());
        if (loaded) {
            js("setBackground('" + background + "')");
        }
    }

    void zoomBy(double factor) {
        js("zoomBy(" + factor + ")");
    }

    void actualSize() {
        js("actualSize()");
    }

    void fit() {
        js("fit()");
    }

    private void js(String code) {
        if (loaded && !browser.isDisposed()) {
            CefBrowser cef = browser.getCefBrowser();
            cef.executeJavaScript(code, cef.getURL(), 0);
        }
    }

    @Override
    public void dispose() {
    }
}
