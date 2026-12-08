package com.hamdiwanis.d2.editor;

import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.util.Disposer;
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
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.function.Consumer;

/** Shows an SVG in an embedded browser with zooming and panning. Use from the EDT. */
final class D2SvgView implements Disposable {

    private static final String PAGE = """
            <!DOCTYPE html>
            <html>
            <head>
            <meta charset="utf-8">
            <style>
              html, body { margin: 0; height: 100%; overflow: hidden; background: var(--bg, #ffffff); }
              body { cursor: grab; user-select: none; }
              body.dragging { cursor: grabbing; }
              #stage { position: absolute; left: 0; top: 0; transform-origin: 0 0; }
              g.d2-at-caret { filter: drop-shadow(0 0 3px #3574f0) drop-shadow(0 0 6px #3574f0); }
            </style>
            </head>
            <body>
            <div id="stage"></div>
            <script>
              var stage = document.getElementById('stage');
              var scale = 1, tx = 0, ty = 0, fitMode = true, w = 0, h = 0, marked = null;

              function apply() {
                stage.style.transform = 'translate(' + tx + 'px,' + ty + 'px) scale(' + scale + ')';
              }
              function fit() {
                fitMode = true;
                if (!w || !h) return;
                var pad = 16;
                var s = Math.min((innerWidth - 2 * pad) / w, (innerHeight - 2 * pad) / h, 1);
                scale = s > 0 ? s : 1;
                tx = (innerWidth - w * scale) / 2;
                ty = (innerHeight - h * scale) / 2;
                apply();
              }
              function zoomTo(s, cx, cy) {
                fitMode = false;
                s = Math.max(0.05, Math.min(20, s));
                tx = cx - (cx - tx) * s / scale;
                ty = cy - (cy - ty) * s / scale;
                scale = s;
                apply();
              }
              function zoomBy(f) { zoomTo(scale * f, innerWidth / 2, innerHeight / 2); }
              function actualSize() { zoomTo(1, innerWidth / 2, innerHeight / 2); }
              function setBackground(color) { document.documentElement.style.setProperty('--bg', color); }
              function setSvg(b64) {
                var bytes = Uint8Array.from(atob(b64), function (c) { return c.charCodeAt(0); });
                var text = new TextDecoder('utf-8').decode(bytes);
                var svg = new DOMParser().parseFromString(text, 'image/svg+xml').documentElement;
                if (!svg || svg.nodeName !== 'svg') return;
                var box = svg.viewBox && svg.viewBox.baseVal;
                var nw = box && box.width ? box.width : (parseFloat(svg.getAttribute('width')) || 800);
                var nh = box && box.height ? box.height : (parseFloat(svg.getAttribute('height')) || 600);
                svg.setAttribute('width', nw);
                svg.setAttribute('height', nh);
                svg.style.display = 'block';
                stage.replaceChildren(document.importNode(svg, true));
                var first = !w;
                w = nw; h = nh;
                if (fitMode || first) fit(); else apply();
                highlight(marked);
              }

              // d2 gives the group of every shape and connection its ID as a class: base64 of the escaped text.
              var entities = document.createElement('textarea');
              function decode(name) {
                try {
                  var bytes = Uint8Array.from(atob(name), function (c) { return c.charCodeAt(0); });
                  entities.innerHTML = new TextDecoder('utf-8', {fatal: true}).decode(bytes);
                  return entities.value;
                } catch (e) {
                  return null;
                }
              }
              function idOf(group) {
                var name = group.classList && group.classList.length ? group.classList[0] : null;
                return name && name !== 'shape' && name !== 'connection' ? decode(name) : null;
              }
              function idAt(element) {
                for (var e = element; e && e !== stage && e !== document; e = e.parentNode) {
                  var id = e.nodeName === 'g' ? idOf(e) : null;
                  if (id) return id;
                }
                return null;
              }
              function highlight(id) {
                marked = id;
                var old = stage.querySelectorAll('g.d2-at-caret');
                for (var i = 0; i < old.length; i++) old[i].classList.remove('d2-at-caret');
                if (!id) return;
                var wanted = id.toLowerCase();
                var groups = stage.querySelectorAll('g[class]');
                for (var j = 0; j < groups.length; j++) {
                  var found = idOf(groups[j]);
                  if (found && found.toLowerCase() === wanted) { groups[j].classList.add('d2-at-caret'); return; }
                }
              }

              addEventListener('resize', function () { if (fitMode) fit(); });
              addEventListener('wheel', function (e) {
                e.preventDefault();
                if (e.ctrlKey || e.metaKey) {
                  zoomTo(scale * Math.exp(-e.deltaY * 0.01), e.clientX, e.clientY);
                } else {
                  fitMode = false;
                  tx -= e.deltaX; ty -= e.deltaY;
                  apply();
                }
              }, {passive: false});

              var drag = null, press = null;
              addEventListener('mousedown', function (e) {
                if (e.button !== 0) return;
                drag = {x: e.clientX, y: e.clientY};
                press = {x: e.clientX, y: e.clientY, target: e.target};
                document.body.classList.add('dragging');
              });
              addEventListener('mousemove', function (e) {
                if (!drag) return;
                fitMode = false;
                tx += e.clientX - drag.x; ty += e.clientY - drag.y;
                drag = {x: e.clientX, y: e.clientY};
                apply();
              });
              addEventListener('mouseup', function (e) {
                drag = null;
                document.body.classList.remove('dragging');
                // A press and release in one place is a click on a shape; anything longer was a pan.
                if (press && Math.abs(e.clientX - press.x) < 4 && Math.abs(e.clientY - press.y) < 4 && window.d2Open) {
                  var id = idAt(press.target);
                  if (id) window.d2Open(id);
                }
                press = null;
              });
              addEventListener('dblclick', fit);
              // Links inside a diagram must not navigate the preview away.
              addEventListener('click', function (e) {
                if (e.target.closest && e.target.closest('a')) e.preventDefault();
              }, true);
              addEventListener('contextmenu', function (e) { e.preventDefault(); });
            </script>
            </body>
            </html>
            """;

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
