package com.hamdiwanis.d2.documentation;

import com.hamdiwanis.d2.D2Keywords;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What each D2 keyword does, for Quick Documentation. The allowed values come from {@link D2Keywords}. */
public final class D2Docs {

    public static final String SITE = "https://d2lang.com/tour/";

    /**
     * @param kind    what sort of key it is, e.g. "style property"
     * @param summary one or two sentences
     * @param page    the page of the D2 tour that covers it
     */
    public record Entry(@NotNull String kind, @NotNull String summary, @NotNull String page) {
        public @NotNull String url() {
            return SITE + page + "/";
        }
    }

    private static final Map<String, Entry> KEYWORDS = new HashMap<>();
    private static final Map<String, Entry> STYLE = new HashMap<>();
    private static final Map<String, Entry> CONFIG = new HashMap<>();
    private static final Entry ARROWHEAD_SHAPE = new Entry("keyword", "The shape of the arrowhead.", "connections");
    private static final Entry D2_CONFIG = new Entry("keyword",
            "Rendering settings kept in the file. Command-line flags, and so this plugin's layout engine setting, override them, "
                    + "except that the plugin leaves the layout engine alone when the file sets layout-engine.", "vars");

    private static void keyword(String name, String summary, String page) {
        KEYWORDS.put(name, new Entry("keyword", summary, page));
    }

    private static void style(String name, String summary) {
        STYLE.put(name, new Entry("style property", summary, "style"));
    }

    private static void config(String name, String summary, String page) {
        CONFIG.put(name, new Entry("configuration", summary, page));
    }

    static {
        keyword("label", "The text shown on the shape or connection. The same as writing it after the colon: a: My label.", "shapes");
        keyword("desc", "A description of the shape. D2 reserves the key; it is not drawn.", "shapes");
        keyword("shape", "The kind of shape to draw. The default is rectangle.", "shapes");
        keyword("icon", "An image shown on the shape: a URL or a local file path. With shape: image the icon is the whole shape.", "icons");
        keyword("constraint", "On a row of a sql-table: marks the column as a primary key, foreign key or unique. Takes one value or a list.", "sql-tables");
        keyword("tooltip", "Text shown when the pointer is over the shape in the exported SVG.", "interactive");
        keyword("link", "Makes the shape clickable: a URL, or another board such as layers.detail.", "interactive");
        keyword("near", "Where to place the shape: a constant such as top-center, or the full path of another shape (TALA layout engine only).", "positions");
        keyword("width", "The width of the shape in pixels.", "dimensions");
        keyword("height", "The height of the shape in pixels.", "dimensions");
        keyword("direction", "The direction the diagram, or this container, flows in.", "layouts");
        keyword("top", "Fixes the shape's distance from the top of its container, in pixels. TALA layout engine only.", "positions");
        keyword("left", "Fixes the shape's distance from the left of its container, in pixels. TALA layout engine only.", "positions");
        keyword("grid-rows", "Turns the container into a grid with this many rows.", "grid-diagrams");
        keyword("grid-columns", "Turns the container into a grid with this many columns.", "grid-diagrams");
        keyword("grid-gap", "The space between the cells of a grid, in pixels.", "grid-diagrams");
        keyword("vertical-gap", "The space between the rows of a grid, in pixels.", "grid-diagrams");
        keyword("horizontal-gap", "The space between the columns of a grid, in pixels.", "grid-diagrams");
        keyword("class", "Applies one or more entries of classes to this shape or connection. A list is applied left to right.", "classes");
        keyword("classes", "Named sets of properties that shapes and connections take with class.", "classes");
        keyword("vars", "Variables, used elsewhere as ${name}. The entry d2-config holds rendering settings.", "vars");
        keyword("style", "How the shape or connection looks: colours, strokes, fonts, shadows.", "style");
        keyword("source-arrowhead", "The arrowhead where the connection starts: a label, or a map with shape and style.filled.", "connections");
        keyword("target-arrowhead", "The arrowhead where the connection ends: a label, or a map with shape and style.filled.", "connections");
        keyword("layers", "Boards with a separate diagram of their own. Link to one with link: layers.name.", "layers");
        keyword("scenarios", "Variations of this board: each starts with everything on it and can change it.", "scenarios");
        keyword("steps", "A sequence of boards: each step starts with everything from the step before it.", "steps");

        style("opacity", "How solid the shape or connection is, from 0 (invisible) to 1 (solid).");
        style("stroke", "The colour of the outline or line: a CSS colour name, a hex code in quotes, or a gradient.");
        style("fill", "The background colour of the shape: a CSS colour name, a hex code in quotes, or a gradient.");
        style("fill-pattern", "A pattern drawn over the fill.");
        style("stroke-width", "The thickness of the outline or line, in pixels.");
        style("stroke-dash", "The dash length of the outline or line. 0 is a solid line.");
        style("border-radius", "How round the corners are, in pixels.");
        style("font", "The font family. mono is the built-in alternative to the default font.");
        style("font-size", "The size of the text.");
        style("font-color", "The colour of the text: a CSS colour name or a hex code in quotes.");
        style("bold", "Makes the text bold.");
        style("italic", "Makes the text italic.");
        style("underline", "Underlines the text.");
        style("text-transform", "Changes the case of the text.");
        style("shadow", "Draws a drop shadow behind the shape.");
        style("multiple", "Draws the shape as a stack, to show there are several of it.");
        style("double-border", "Draws a second outline. Rectangles and ovals only.");
        style("3d", "Draws the shape as a 3D box. Rectangles, squares and hexagons only.");
        style("animated", "Animates the line of a connection in the exported SVG.");
        style("filled", "On an arrowhead: whether it is filled in.");

        config("sketch", "Renders the diagram in a hand-drawn style.", "sketch");
        config("theme", "The ID of the theme to render with, e.g. 0 for the default.", "themes");
        config("dark-theme", "The ID of the theme used when the viewer's system is in dark mode.", "themes");
        config("theme-id", "The old name of theme.", "themes");
        config("dark-theme-id", "The old name of dark-theme.", "themes");
        config("pad", "The padding around the diagram, in pixels. The default is 100.", "vars");
        config("center", "Centres the SVG in the window that shows it.", "vars");
        config("layout-engine", "The engine that arranges the diagram.", "layouts");
        config("theme-overrides", "Replaces single colours of the theme, by colour code such as B1 or N7.", "themes");
        config("dark-theme-overrides", "Replaces single colours of the dark theme, by colour code such as B1 or N7.", "themes");
    }

    private D2Docs() {
    }

    /**
     * @param key   the keyword
     * @param owner the key before it or around it, e.g. {@code style} for {@code style.fill}; may be null
     */
    public static @Nullable Entry find(@NotNull String key, @Nullable String owner) {
        key = key.toLowerCase();
        owner = owner == null ? "" : owner.toLowerCase();
        if (key.equals("d2-config")) {
            return owner.equals("vars") ? D2_CONFIG : null;
        }
        if (owner.equals("d2-config")) {
            return CONFIG.get(key);
        }
        if (owner.equals("style")) {
            return STYLE.get(key);
        }
        if (key.equals("shape") && owner.endsWith("-arrowhead")) {
            return ARROWHEAD_SHAPE;
        }
        return KEYWORDS.get(key);
    }

    /** The values the key accepts, in words; null when anything goes. */
    public static @Nullable String values(@NotNull String key, @Nullable String owner) {
        key = key.toLowerCase();
        double[] range = "style".equals(owner) ? D2Keywords.RANGES.get(key) : null;
        if (range != null) {
            return number(range[0]) + " to " + number(range[1]);
        }
        if (D2Keywords.isBooleanKey(key) && ("style".equals(owner) || "d2-config".equals(owner))) {
            return "true or false";
        }
        List<String> options = D2Keywords.valuesFor(key, owner);
        if (!options.isEmpty() && !D2Keywords.isBooleanKey(key)) {
            return String.join(", ", options.stream().filter(o -> !D2Keywords.DEPRECATED_VALUES.containsKey(o)).toList());
        }
        return null;
    }

    public static @NotNull String number(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }
}
