package com.hamdiwanis.d2.highlight;

import com.hamdiwanis.d2.D2Keywords;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2ElementFactory;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.hamdiwanis.d2.psi.D2Types;
import com.hamdiwanis.d2.psi.D2Value;
import com.intellij.openapi.editor.ElementColorProvider;
import com.intellij.psi.PsiElement;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.Color;
import java.util.Map;

/** Colour swatches in the gutter for {@code fill}, {@code stroke} and {@code font-color}; click one to pick a colour. */
public final class D2ColorProvider implements ElementColorProvider {

    private static final Map<String, Integer> NAMED = Map.ofEntries(
            Map.entry("black", 0x000000), Map.entry("white", 0xffffff), Map.entry("red", 0xff0000),
            Map.entry("green", 0x008000), Map.entry("blue", 0x0000ff), Map.entry("yellow", 0xffff00),
            Map.entry("orange", 0xffa500), Map.entry("purple", 0x800080), Map.entry("pink", 0xffc0cb),
            Map.entry("brown", 0xa52a2a), Map.entry("gray", 0x808080), Map.entry("grey", 0x808080),
            Map.entry("cyan", 0x00ffff), Map.entry("magenta", 0xff00ff), Map.entry("lime", 0x00ff00),
            Map.entry("navy", 0x000080), Map.entry("teal", 0x008080), Map.entry("maroon", 0x800000),
            Map.entry("olive", 0x808000), Map.entry("silver", 0xc0c0c0), Map.entry("gold", 0xffd700),
            Map.entry("lightgray", 0xd3d3d3), Map.entry("lightgrey", 0xd3d3d3), Map.entry("lightblue", 0xadd8e6),
            Map.entry("lightgreen", 0x90ee90), Map.entry("darkgray", 0xa9a9a9), Map.entry("darkgrey", 0xa9a9a9),
            Map.entry("darkblue", 0x00008b), Map.entry("darkgreen", 0x006400), Map.entry("darkred", 0x8b0000));

    @Override
    public @Nullable Color getColorFrom(@NotNull PsiElement element) {
        if (!isColorToken(element)) {
            return null;
        }
        return parse(D2PsiUtil.unquote(element.getText()).trim());
    }

    @Override
    public void setColorTo(@NotNull PsiElement element, @NotNull Color color) {
        if (!isColorToken(element)) {
            return;
        }
        String hex = color.getAlpha() == 255
                ? String.format("#%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue())
                : String.format("#%02x%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha());
        // A '#' outside quotes would start a comment, so the value is always written quoted.
        element.replace(D2ElementFactory.createValueToken(element.getProject(), '"' + hex + '"'));
    }

    private static boolean isColorToken(PsiElement element) {
        IElementType type = element.getNode() == null ? null : element.getNode().getElementType();
        if (type != D2Types.STRING && type != D2Types.SINGLE_STRING && type != D2Types.UNQUOTED_VALUE) {
            return false;
        }
        if (!(element.getParent() instanceof D2Value value) || !(value.getParent() instanceof D2Declaration declaration)) {
            return false;
        }
        String key = D2PsiUtil.lastKey(declaration);
        return key != null && D2Keywords.COLOR_KEYS.contains(key);
    }

    private static @Nullable Color parse(String text) {
        Integer named = NAMED.get(text.toLowerCase());
        if (named != null) {
            return new Color(named);
        }
        if (!text.startsWith("#")) {
            return null;
        }
        String hex = text.substring(1);
        try {
            switch (hex.length()) {
                case 3 -> {
                    int r = Character.digit(hex.charAt(0), 16), g = Character.digit(hex.charAt(1), 16), b = Character.digit(hex.charAt(2), 16);
                    return r < 0 || g < 0 || b < 0 ? null : new Color(r * 17, g * 17, b * 17);
                }
                case 6 -> {
                    return new Color(Integer.parseInt(hex, 16));
                }
                case 8 -> {
                    long value = Long.parseLong(hex, 16);
                    return new Color((int) (value >> 24) & 0xff, (int) (value >> 16) & 0xff, (int) (value >> 8) & 0xff, (int) value & 0xff);
                }
                default -> {
                    return null;
                }
            }
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
