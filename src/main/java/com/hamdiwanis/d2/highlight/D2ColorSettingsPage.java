package com.hamdiwanis.d2.highlight;

import com.hamdiwanis.d2.D2Icons;
import com.intellij.openapi.editor.colors.TextAttributesKey;
import com.intellij.openapi.fileTypes.SyntaxHighlighter;
import com.intellij.openapi.options.colors.AttributesDescriptor;
import com.intellij.openapi.options.colors.ColorDescriptor;
import com.intellij.openapi.options.colors.ColorSettingsPage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.Icon;
import java.util.Map;

public final class D2ColorSettingsPage implements ColorSettingsPage {

    private static final AttributesDescriptor[] DESCRIPTORS = {
            new AttributesDescriptor("Names//Shape", D2SyntaxHighlighter.SHAPE),
            new AttributesDescriptor("Names//Class", D2SyntaxHighlighter.CLASS),
            new AttributesDescriptor("Names//Variable", D2SyntaxHighlighter.VARIABLE),
            new AttributesDescriptor("Names//Board (layer, scenario, step)", D2SyntaxHighlighter.BOARD),
            new AttributesDescriptor("Names//Other key", D2SyntaxHighlighter.KEY),
            new AttributesDescriptor("Keyword", D2SyntaxHighlighter.KEYWORD),
            new AttributesDescriptor("Values//Quoted string", D2SyntaxHighlighter.STRING),
            new AttributesDescriptor("Values//Block string", D2SyntaxHighlighter.BLOCK_STRING),
            new AttributesDescriptor("Values//Unquoted value", D2SyntaxHighlighter.VALUE),
            new AttributesDescriptor("Values//Number", D2SyntaxHighlighter.NUMBER),
            new AttributesDescriptor("Values//true, false, null", D2SyntaxHighlighter.CONSTANT),
            new AttributesDescriptor("Values//Substitution", D2SyntaxHighlighter.SUBSTITUTION),
            new AttributesDescriptor("Import", D2SyntaxHighlighter.IMPORT),
            new AttributesDescriptor("Comments//Line comment", D2SyntaxHighlighter.COMMENT),
            new AttributesDescriptor("Comments//Block comment", D2SyntaxHighlighter.BLOCK_COMMENT),
            new AttributesDescriptor("Punctuation//Connection arrow", D2SyntaxHighlighter.ARROW),
            new AttributesDescriptor("Punctuation//Braces", D2SyntaxHighlighter.BRACES),
            new AttributesDescriptor("Punctuation//Brackets", D2SyntaxHighlighter.BRACKETS),
            new AttributesDescriptor("Punctuation//Parentheses", D2SyntaxHighlighter.PARENTHESES),
            new AttributesDescriptor("Punctuation//Dot", D2SyntaxHighlighter.DOT),
            new AttributesDescriptor("Punctuation//Colon", D2SyntaxHighlighter.COLON),
            new AttributesDescriptor("Punctuation//Semicolon", D2SyntaxHighlighter.SEMICOLON),
            new AttributesDescriptor("Bad character", D2SyntaxHighlighter.BAD_CHARACTER),
    };

    @Override
    public @Nullable Icon getIcon() {
        return D2Icons.FILE;
    }

    @Override
    public @NotNull SyntaxHighlighter getHighlighter() {
        return new D2SyntaxHighlighter();
    }

    @Override
    public @NotNull String getDemoText() {
        return """
                # Line comment
                \"\"\"
                Block comment
                \"\"\"
                <imp>...@shared/styles</imp>
                <kw>vars</kw>: {
                  <var>region</var>: eu-west-1
                }
                <kw>classes</kw>: {
                  <cls>service</cls>: {<kw>style</kw>.<kw>fill</kw>: "#e3f2fd"}
                }
                <kw>direction</kw>: right

                <shp>users</shp>: Users {
                  <kw>shape</kw>: person
                }
                <shp>API Gateway</shp>: "Gateway (${region})" {
                  <kw>class</kw>: <cls>service</cls>
                  <kw>style</kw>.<kw>opacity</kw>: 0.9
                  <kw>style</kw>.<kw>shadow</kw>: true
                }
                <shp>notes</shp>: |md
                  # Notes
                  Traffic enters through the gateway.
                |

                <shp>users</shp> -> <shp>API Gateway</shp>: HTTPS request
                <shp>API Gateway</shp> <-> <shp>db</shp>; <shp>db</shp> -- <shp>cache</shp>
                (<shp>users</shp> -> <shp>API Gateway</shp>)[0].<kw>style</kw>.<kw>stroke</kw>: red
                <kw>layers</kw>: {
                  <brd>detail</brd>: {
                    <shp>queue</shp>
                  }
                }
                """;
    }

    @Override
    public @Nullable Map<String, TextAttributesKey> getAdditionalHighlightingTagToDescriptorMap() {
        return Map.of("kw", D2SyntaxHighlighter.KEYWORD, "imp", D2SyntaxHighlighter.IMPORT,
                "shp", D2SyntaxHighlighter.SHAPE, "cls", D2SyntaxHighlighter.CLASS,
                "var", D2SyntaxHighlighter.VARIABLE, "brd", D2SyntaxHighlighter.BOARD);
    }

    @Override
    public AttributesDescriptor @NotNull [] getAttributeDescriptors() {
        return DESCRIPTORS;
    }

    @Override
    public ColorDescriptor @NotNull [] getColorDescriptors() {
        return ColorDescriptor.EMPTY_ARRAY;
    }

    @Override
    public @NotNull String getDisplayName() {
        return "D2";
    }
}
