package com.hamdiwanis.d2;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The closed sets of names the D2 language reserves. Used for highlighting, completion and name resolution. */
public final class D2Keywords {

    public static final List<String> RESERVED = List.of(
            "label", "desc", "shape", "icon", "constraint", "tooltip", "link", "near", "width", "height",
            "direction", "top", "left", "grid-rows", "grid-columns", "grid-gap", "vertical-gap",
            "horizontal-gap", "class", "vars", "classes", "style", "source-arrowhead", "target-arrowhead",
            "layers", "scenarios", "steps");

    public static final List<String> STYLE = List.of(
            "opacity", "stroke", "fill", "fill-pattern", "stroke-width", "stroke-dash", "border-radius",
            "font", "font-size", "font-color", "bold", "italic", "underline", "text-transform", "shadow",
            "multiple", "double-border", "3d", "animated", "filled");

    public static final List<String> CONFIG = List.of(
            "sketch", "theme", "dark-theme", "theme-id", "dark-theme-id", "pad", "center", "layout-engine",
            "theme-overrides",
            "dark-theme-overrides");

    public static final List<String> SHAPES = List.of(
            "rectangle", "square", "page", "parallelogram", "document", "cylinder", "queue", "package",
            "step", "callout", "stored_data", "person", "diamond", "oval", "circle", "hexagon", "cloud",
            "text", "code", "class", "sql-table", "sql_table", "image", "sequence_diagram", "hierarchy",
            "c4-person");

    public static final List<String> ARROWHEADS = List.of(
            "triangle", "arrow", "diamond", "circle", "box", "cf-one", "cf-one-required", "cf-many",
            "cf-many-required", "cross");

    public static final List<String> BOOLEANS = List.of("true", "false");

    public static final Set<String> COLOR_KEYS = Set.of("fill", "stroke", "font-color");

    private static final Set<String> BOOLEAN_KEYS = Set.of(
            "bold", "italic", "underline", "shadow", "multiple", "double-border", "3d", "animated", "filled",
            "sketch", "center");

    private static final Map<String, List<String>> VALUES = Map.of(
            "direction", List.of("up", "down", "right", "left"),
            "near", List.of("top-left", "top-center", "top-right", "center-left", "center-right",
                    "bottom-left", "bottom-center", "bottom-right"),
            "fill-pattern", List.of("dots", "lines", "grain", "paper", "none"),
            "text-transform", List.of("uppercase", "lowercase", "capitalize", "none"),
            "font", List.of("mono"),
            "layout-engine", List.of("dagre", "elk", "tala"),
            "constraint", List.of("primary-key", "foreign-key", "unique", "primary_key", "foreign_key"));

    private static final Set<String> ALL_KEYWORDS = new LinkedHashSet<>();

    static {
        ALL_KEYWORDS.addAll(RESERVED);
        ALL_KEYWORDS.addAll(STYLE);
    }

    /** Names D2 0.8 warns about, with their replacements. */
    public static final Map<String, String> DEPRECATED_VALUES = Map.of(
            "sql_table", "sql-table",
            "primary_key", "primary-key",
            "foreign_key", "foreign-key");

    public static final Map<String, String> DEPRECATED_CONFIG_KEYS = Map.of(
            "theme-id", "theme",
            "dark-theme-id", "dark-theme");

    /** Style properties with a fixed numeric range: name -> {min, max}. */
    public static final Map<String, double[]> RANGES = Map.of(
            "opacity", new double[]{0, 1},
            "stroke-width", new double[]{0, 15},
            "stroke-dash", new double[]{0, 10},
            "font-size", new double[]{8, 100});

    /** Keys whose value must be one of a fixed list (checked by the unknown-value inspection). */
    public static final Set<String> STRICT_KEYS = Set.of("shape", "direction", "fill-pattern", "text-transform");

    private D2Keywords() {
    }

    public static boolean isBooleanKey(String key) {
        return BOOLEAN_KEYS.contains(key.toLowerCase());
    }

    public static boolean isReserved(String name) {
        return RESERVED.contains(name.toLowerCase());
    }

    public static boolean isStyle(String name) {
        return STYLE.contains(name.toLowerCase());
    }

    /**
     * The fixed values a key accepts, or an empty list when the value is free-form.
     *
     * @param key        the last segment of the key, e.g. {@code shape}
     * @param parentKey  the key that contains it, e.g. {@code source-arrowhead}; may be null
     */
    public static List<String> valuesFor(String key, String parentKey) {
        key = key.toLowerCase();
        if (key.equals("shape")) {
            boolean arrowhead = parentKey != null && parentKey.toLowerCase().endsWith("-arrowhead");
            return arrowhead ? ARROWHEADS : SHAPES;
        }
        if (BOOLEAN_KEYS.contains(key)) {
            return BOOLEANS;
        }
        return VALUES.getOrDefault(key, List.of());
    }
}
