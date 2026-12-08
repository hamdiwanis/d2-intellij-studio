package com.hamdiwanis.d2.editing;

import com.hamdiwanis.d2.psi.D2Block;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2File;
import com.hamdiwanis.d2.psi.D2ImportExpr;
import com.hamdiwanis.d2.psi.D2SpreadExpr;
import com.intellij.application.options.CodeStyle;
import com.intellij.openapi.editor.Document;
import com.intellij.psi.PsiComment;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiWhiteSpace;
import com.intellij.psi.codeStyle.CommonCodeStyleSettings;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Statements: the things written one per line in a file or a map. Shared by the editing actions. */
public final class D2Statements {

    private D2Statements() {
    }

    public static boolean isStatement(@Nullable PsiElement element) {
        if (element == null || !(element.getParent() instanceof D2File || element.getParent() instanceof D2Block)) {
            return false;
        }
        return element instanceof D2Declaration || element instanceof D2SpreadExpr || element instanceof D2ImportExpr
                || element instanceof PsiComment;
    }

    /** The innermost statement that contains {@code offset}. */
    public static @Nullable PsiElement at(@NotNull PsiFile file, int offset) {
        for (PsiElement element = file.findElementAt(offset); element != null && !(element instanceof PsiFile); element = element.getParent()) {
            if (isStatement(element)) {
                return element;
            }
        }
        return null;
    }

    /** The ancestor of {@code element} (or itself) that is a statement directly inside {@code container}. */
    private static @Nullable PsiElement liftTo(@Nullable PsiElement element, PsiElement container) {
        while (element != null && element.getParent() != container) {
            element = element.getParent();
            if (element instanceof PsiFile) {
                return null;
            }
        }
        return isStatement(element) ? element : null;
    }

    /**
     * The statements that make up the text between the two offsets: all in the same map, whole statements only.
     * Empty when the range cuts through a statement.
     */
    public static @NotNull List<PsiElement> between(@NotNull PsiFile file, int start, int end) {
        CharSequence text = file.getViewProvider().getContents();
        while (start < end && Character.isWhitespace(text.charAt(start))) {
            start++;
        }
        while (end > start && Character.isWhitespace(text.charAt(end - 1))) {
            end--;
        }
        if (start >= end) {
            return List.of();
        }
        PsiElement first = at(file, start);
        PsiElement last = at(file, end - 1);
        if (first == null || last == null) {
            return List.of();
        }
        // Widen the deeper one until both sit in the same map.
        PsiElement container = commonContainer(first, last);
        first = liftTo(first, container);
        last = liftTo(last, container);
        if (first == null || last == null || first.getTextRange().getStartOffset() != start || last.getTextRange().getEndOffset() != end) {
            return List.of();
        }
        List<PsiElement> result = new ArrayList<>();
        for (PsiElement element = first; element != null; element = element.getNextSibling()) {
            if (isStatement(element)) {
                result.add(element);
            }
            if (element == last) {
                return result;
            }
        }
        return List.of();
    }

    private static PsiElement commonContainer(PsiElement a, PsiElement b) {
        List<PsiElement> containers = new ArrayList<>();
        for (PsiElement p = a.getParent(); p != null; p = p.getParent()) {
            containers.add(p);
            if (p instanceof PsiFile) {
                break;
            }
        }
        for (PsiElement p = b.getParent(); p != null; p = p.getParent()) {
            if (containers.contains(p)) {
                return p;
            }
        }
        return a.getContainingFile();
    }

    /** The next (or previous) statement in the same map, skipping blank space and semicolons. */
    public static @Nullable PsiElement sibling(@NotNull PsiElement statement, boolean forward) {
        for (PsiElement element = forward ? statement.getNextSibling() : statement.getPrevSibling(); element != null;
             element = forward ? element.getNextSibling() : element.getPrevSibling()) {
            if (isStatement(element)) {
                return element;
            }
            if (!(element instanceof PsiWhiteSpace) && !element.getText().equals(";")) {
                return null; // a brace: the end of the map
            }
        }
        return null;
    }

    /** One level of indentation as this file writes it. */
    public static @NotNull String indentUnit(@NotNull PsiFile file) {
        CommonCodeStyleSettings.IndentOptions options = CodeStyle.getIndentOptions(file);
        return options.USE_TAB_CHARACTER ? "\t" : " ".repeat(Math.max(1, options.INDENT_SIZE));
    }

    /** The whitespace the line containing {@code offset} starts with. */
    public static @NotNull String lineIndent(@NotNull Document document, int offset) {
        int line = document.getLineNumber(offset);
        int start = document.getLineStartOffset(line);
        int end = document.getLineEndOffset(line);
        CharSequence text = document.getCharsSequence();
        int i = start;
        while (i < end && (text.charAt(i) == ' ' || text.charAt(i) == '\t')) {
            i++;
        }
        return text.subSequence(start, i).toString();
    }
}
