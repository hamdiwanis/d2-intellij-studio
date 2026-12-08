package com.hamdiwanis.d2.intention;

import com.hamdiwanis.d2.editing.D2Statements;
import com.hamdiwanis.d2.psi.D2Block;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2KeyPath;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.hamdiwanis.d2.psi.D2Types;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Text edits shared by the D2 intentions. They work on the document, so they also run in the intention preview. */
final class D2Edit {

    /** Replace {@code [start, end)} with {@code text}. */
    record Change(int start, int end, @NotNull String text) {
    }

    private D2Edit() {
    }

    /** Applies the changes from the end of the file backwards, so earlier offsets stay valid, then commits. */
    static void apply(@NotNull Project project, @NotNull Document document, @NotNull List<Change> changes) {
        List<Change> sorted = new ArrayList<>(changes);
        sorted.sort(Comparator.comparingInt(Change::start).thenComparingInt(Change::end).reversed());
        int limit = Integer.MAX_VALUE;
        for (Change change : sorted) {
            if (change.end() > limit) {
                continue; // overlaps a change already made further down
            }
            document.replaceString(change.start(), change.end(), change.text());
            limit = change.start();
        }
        PsiDocumentManager.getInstance(project).commitDocument(document);
    }

    /** The range to delete to remove a statement: its whole lines when nothing else is on them. */
    static @NotNull TextRange removal(@NotNull Document document, @NotNull PsiElement statement) {
        TextRange range = statement.getTextRange();
        int firstLine = document.getLineNumber(range.getStartOffset());
        int lastLine = document.getLineNumber(range.getEndOffset());
        int lineStart = document.getLineStartOffset(firstLine);
        int lineEnd = document.getLineEndOffset(lastLine);
        CharSequence text = document.getCharsSequence();
        if (!text.subSequence(lineStart, range.getStartOffset()).toString().isBlank()
                || !text.subSequence(range.getEndOffset(), lineEnd).toString().isBlank()) {
            return range;
        }
        int end = lastLine + 1 < document.getLineCount() ? document.getLineStartOffset(lastLine + 1) : lineEnd;
        return new TextRange(lineStart, end);
    }

    /** Removes the indentation the lines have in common (the first line is taken as written). */
    static @NotNull String dedent(@NotNull String text) {
        String[] lines = text.split("\n", -1);
        int common = Integer.MAX_VALUE;
        for (int i = 1; i < lines.length; i++) {
            if (!lines[i].isBlank()) {
                common = Math.min(common, lines[i].length() - lines[i].stripLeading().length());
            }
        }
        StringBuilder result = new StringBuilder(lines[0].stripLeading());
        for (int i = 1; i < lines.length; i++) {
            result.append('\n').append(lines[i].isBlank() ? "" : lines[i].substring(Math.min(common, lines[i].length())));
        }
        return result.toString();
    }

    /** Puts {@code indent} before every non-empty line. */
    static @NotNull String indent(@NotNull String text, @NotNull String indent) {
        StringBuilder result = new StringBuilder();
        for (String line : text.split("\n", -1)) {
            if (!result.isEmpty()) {
                result.append('\n');
            }
            result.append(line.isBlank() ? "" : indent + line);
        }
        return result.toString();
    }

    /** What is written between the braces of a map, without the blank space around it and without its indentation. */
    static @NotNull String inner(@NotNull D2Block block) {
        String text = block.getText();
        int end = text.endsWith("}") ? text.length() - 1 : text.length();
        String body = text.substring(1, Math.max(1, end));
        // Keep the first line's indentation until dedent has measured the others against it.
        String trimmed = body.replaceAll("^\\s*\\n", "").stripTrailing();
        String[] lines = trimmed.split("\n", -1);
        if (lines.length == 1) {
            return trimmed.strip();
        }
        int first = lines[0].length() - lines[0].stripLeading().length();
        int common = first;
        for (int i = 1; i < lines.length; i++) {
            if (!lines[i].isBlank()) {
                common = Math.min(common, lines[i].length() - lines[i].stripLeading().length());
            }
        }
        StringBuilder result = new StringBuilder();
        for (String line : lines) {
            if (!result.isEmpty()) {
                result.append('\n');
            }
            result.append(line.isBlank() ? "" : line.substring(Math.min(common, line.length())));
        }
        return result.toString();
    }

    /** The top-level {@code vars: { }} or {@code classes: { }} of the file, or null. */
    static @Nullable D2Declaration section(@NotNull PsiFile file, @NotNull String name) {
        for (D2Declaration declaration : PsiTreeUtil.getChildrenOfTypeAsList(file, D2Declaration.class)) {
            D2KeyPath path = declaration.getKeyPath();
            if (path != null && declaration.getBlock() != null && path.getKeySegmentList().size() == 1) {
                D2KeySegment key = path.getKeySegmentList().get(0);
                if (!D2PsiUtil.isQuoted(key) && D2PsiUtil.name(key).equals(name)) {
                    return declaration;
                }
            }
        }
        return null;
    }

    /**
     * The change that adds {@code entry} (written without indentation, possibly several lines) to the file's
     * {@code vars} or {@code classes}: at the end of the existing map, or in a new one at the top of the file.
     */
    static @NotNull Change addToSection(@NotNull PsiFile file, @NotNull Document document, @NotNull String name, @NotNull String entry) {
        String unit = D2Statements.indentUnit(file);
        String lines = indent(entry, unit);
        D2Declaration section = section(file, name);
        D2Block block = section == null ? null : section.getBlock();
        PsiElement brace = block == null ? null : block.getLastChild();
        if (brace == null || brace.getNode().getElementType() != D2Types.RBRACE) {
            return new Change(0, 0, name + ": {\n" + lines + "\n}\n");
        }
        int braceOffset = brace.getTextRange().getStartOffset();
        int lineStart = document.getLineStartOffset(document.getLineNumber(braceOffset));
        if (block.getText().contains("\n") && document.getCharsSequence().subSequence(lineStart, braceOffset).toString().isBlank()) {
            return new Change(lineStart, lineStart, lines + "\n");
        }
        // A map written on one line: open it up.
        String existing = inner(block);
        String body = existing.isEmpty() ? lines : indent(existing, unit) + "\n" + lines;
        return new Change(block.getTextRange().getStartOffset(), block.getTextRange().getEndOffset(), "{\n" + body + "\n}");
    }

    /** {@code base}, or {@code base-2}, {@code base-3}... : the first that is not in {@code taken}. */
    static @NotNull String uniqueName(@NotNull String base, @NotNull java.util.Collection<String> taken) {
        String clean = base.replaceAll("[^A-Za-z0-9_-]+", "-").replaceAll("^-+|-+$", "");
        if (clean.isEmpty()) {
            clean = "value";
        }
        String name = clean;
        for (int i = 2; taken.contains(name); i++) {
            name = clean + "-" + i;
        }
        return name;
    }
}
