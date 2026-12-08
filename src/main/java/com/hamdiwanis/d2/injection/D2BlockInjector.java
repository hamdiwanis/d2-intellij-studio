package com.hamdiwanis.d2.injection;

import com.hamdiwanis.d2.psi.D2Value;
import com.hamdiwanis.d2.psi.impl.D2ValueImpl;
import com.intellij.lang.Language;
import com.intellij.lang.injection.MultiHostInjector;
import com.intellij.lang.injection.MultiHostRegistrar;
import com.intellij.openapi.fileTypes.FileType;
import com.intellij.openapi.fileTypes.FileTypeManager;
import com.intellij.openapi.fileTypes.LanguageFileType;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiLanguageInjectionHost;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Block strings carry text in another language: {@code |md ... |} Markdown, {@code |latex ... |} LaTeX,
 * {@code |go ... |} code. The language named by the tag is injected, so the text gets that language's
 * highlighting, completion and inspections, when the IDE has a plugin for it.
 */
public final class D2BlockInjector implements MultiHostInjector {

    /** Tags that are neither a language ID nor a file extension, with the language IDs to try. */
    private static final Map<String, List<String>> IDS = Map.ofEntries(
            Map.entry("", List.of("Markdown")),
            Map.entry("md", List.of("Markdown")),
            Map.entry("markdown", List.of("Markdown")),
            Map.entry("tex", List.of("Latex", "LaTeX")),
            Map.entry("latex", List.of("Latex", "LaTeX")),
            Map.entry("js", List.of("JavaScript")),
            Map.entry("javascript", List.of("JavaScript")),
            Map.entry("ts", List.of("TypeScript")),
            Map.entry("typescript", List.of("TypeScript")),
            Map.entry("py", List.of("Python")),
            Map.entry("python", List.of("Python")),
            Map.entry("golang", List.of("go")),
            Map.entry("sh", List.of("Shell Script")),
            Map.entry("bash", List.of("Shell Script")),
            Map.entry("shell", List.of("Shell Script")),
            Map.entry("yml", List.of("yaml")),
            Map.entry("kotlin", List.of("kotlin")),
            Map.entry("c++", List.of("ObjectiveC", "C++")),
            Map.entry("cpp", List.of("ObjectiveC", "C++")),
            Map.entry("c#", List.of("C#")),
            Map.entry("csharp", List.of("C#")),
            Map.entry("rust", List.of("Rust")),
            Map.entry("ruby", List.of("ruby")));

    /** The language a block tag names, or null when this IDE has none for it. */
    public static @Nullable Language language(@NotNull String tag) {
        String key = tag.toLowerCase(Locale.ROOT);
        for (String id : IDS.getOrDefault(key, List.of())) {
            Language language = Language.findLanguageByID(id);
            if (language != null) {
                return language;
            }
        }
        if (key.isEmpty()) {
            return null;
        }
        for (Language language : Language.getRegisteredLanguages()) {
            if (language.getID().equalsIgnoreCase(key)) {
                return language;
            }
        }
        FileType type = FileTypeManager.getInstance().getFileTypeByExtension(key);
        return type instanceof LanguageFileType languageType ? languageType.getLanguage() : null;
    }

    @Override
    public void getLanguagesToInject(@NotNull MultiHostRegistrar registrar, @NotNull PsiElement context) {
        if (!(context instanceof D2Value value) || value.getBlockString() == null
                || !(context instanceof PsiLanguageInjectionHost host)) {
            return;
        }
        D2BlockText block = D2BlockText.parse(value.getText());
        if (block == null || block.pieces().isEmpty()) {
            return;
        }
        Language language = language(block.tag());
        if (language == null) {
            return;
        }
        registrar.startInjecting(language);
        for (D2BlockText.Piece piece : block.pieces()) {
            registrar.addPlace(piece.prefix().isEmpty() ? null : piece.prefix(), piece.suffix().isEmpty() ? null : piece.suffix(),
                    host, piece.range());
        }
        registrar.doneInjecting();
    }

    @Override
    public @NotNull List<? extends Class<? extends PsiElement>> elementsToInjectIn() {
        return List.of(D2ValueImpl.class);
    }
}
