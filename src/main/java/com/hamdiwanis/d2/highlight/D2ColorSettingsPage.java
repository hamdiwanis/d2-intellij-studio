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
            new AttributesDescriptor("Key", D2SyntaxHighlighter.KEY),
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
                  region: eu-west-1
                }
                <kw>direction</kw>: right

                users: Users {
                  <kw>shape</kw>: person
                }
                API Gateway: "Gateway (${region})" {
                  <kw>style</kw>.<kw>fill</kw>: "#e3f2fd"
                  <kw>style</kw>.<kw>opacity</kw>: 0.9
                  <kw>style</kw>.<kw>shadow</kw>: true
                }
                notes: |md
                  # Notes
                  Traffic enters through the gateway.
                |

                users -> API Gateway: HTTPS request
                API Gateway <-> db; db -- cache
                (users -> API Gateway)[0].<kw>style</kw>.<kw>stroke</kw>: red
                <kw>classes</kw>: [a; b]
                """;
    }

    @Override
    public @Nullable Map<String, TextAttributesKey> getAdditionalHighlightingTagToDescriptorMap() {
        return Map.of("kw", D2SyntaxHighlighter.KEYWORD, "imp", D2SyntaxHighlighter.IMPORT);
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
