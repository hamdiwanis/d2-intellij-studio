package com.hamdiwanis.d2.psi;

import com.hamdiwanis.d2.D2FileType;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFileFactory;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.regex.Pattern;

public final class D2ElementFactory {

    /** Names that can be written without quotes: words joined by single spaces, dashes or underscores. */
    private static final Pattern PLAIN_KEY = Pattern.compile("[\\p{L}\\p{N}_]+([ \\-][\\p{L}\\p{N}_]+)*");

    private D2ElementFactory() {
    }

    public static D2File createFile(@NotNull Project project, @NotNull String text) {
        return (D2File) PsiFileFactory.getInstance(project).createFileFromText("dummy.d2", D2FileType.INSTANCE, text);
    }

    /** The token (KEY or STRING) for a key called {@code name}, quoted when it has to be. */
    public static PsiElement createKeyToken(@NotNull Project project, @NotNull String name) {
        D2KeySegment segment = PsiTreeUtil.findChildOfType(createFile(project, quoteKeyIfNeeded(name) + ": x"), D2KeySegment.class);
        return Objects.requireNonNull(segment).getFirstChild();
    }

    /** The token for a scalar value written exactly as {@code text}, e.g. {@code "\"#ff0000\""}. */
    public static PsiElement createValueToken(@NotNull Project project, @NotNull String text) {
        D2Value value = PsiTreeUtil.findChildOfType(createFile(project, "x: " + text), D2Value.class);
        return Objects.requireNonNull(value).getFirstChild();
    }

    public static String quoteKeyIfNeeded(@NotNull String name) {
        if (PLAIN_KEY.matcher(name).matches()) {
            return name;
        }
        return '"' + name.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }
}
