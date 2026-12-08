package com.hamdiwanis.d2.highlight;

import com.hamdiwanis.d2.exec.D2CheckCache;
import com.hamdiwanis.d2.exec.D2Executable;
import com.hamdiwanis.d2.exec.D2LanguageServer;
import com.hamdiwanis.d2.settings.D2Settings;
import com.hamdiwanis.d2.exec.D2Problem;
import com.hamdiwanis.d2.exec.D2Runner;
import com.hamdiwanis.d2.psi.D2File;
import com.intellij.lang.annotation.AnnotationHolder;
import com.intellij.lang.annotation.ExternalAnnotator;
import com.intellij.lang.annotation.HighlightSeverity;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.util.TextRange;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiErrorElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiWhiteSpace;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.List;

/**
 * Shows d2's own compile errors in the editor. d2 is the authority on what is valid, so this runs
 * {@code d2 validate} on the editor text in the background after the IDE's own highlighting.
 */
public final class D2ExternalAnnotator extends ExternalAnnotator<D2ExternalAnnotator.Input, List<D2Problem>> {

    /**
     * @param file the file the text is from, for d2 to find imports beside it; null when it is not on disk
     */
    public record Input(@NotNull String text, @Nullable File workDir, @Nullable File file) {
    }

    @Override
    public @Nullable Input collectInformation(@NotNull PsiFile file, @NotNull Editor editor, boolean hasErrors) {
        return collectInformation(file);
    }

    @Override
    public @Nullable Input collectInformation(@NotNull PsiFile file) {
        if (!(file instanceof D2File) || D2Executable.find() == null) {
            return null;
        }
        VirtualFile virtual = file.getOriginalFile().getVirtualFile();
        VirtualFile dir = virtual != null && virtual.isInLocalFileSystem() ? virtual.getParent() : null;
        return new Input(file.getText(), dir == null ? null : new File(dir.getPath()), dir == null ? null : new File(virtual.getPath()));
    }

    @Override
    public @Nullable List<D2Problem> doAnnotate(Input input) {
        if (input == null || input.text().isBlank()) {
            return List.of();
        }
        // The preview may have asked d2 about this very text a moment ago.
        List<D2Problem> known = D2CheckCache.get(input.text(), input.workDir());
        if (known != null) {
            return known;
        }
        List<D2Problem> problems = D2Settings.get().useLanguageServer
                ? D2LanguageServer.getInstance().check(input.text(), input.file()) : null;
        if (problems == null) {
            // No language server in this d2 (or it is switched off): one process per check.
            D2Runner.Result result = D2Runner.validate(input.text(), input.workDir());
            if (result.cancelled()) {
                return List.of();
            }
            problems = result.ok() ? List.of() : result.problems();
        }
        D2CheckCache.put(input.text(), input.workDir(), problems);
        return problems;
    }

    @Override
    public void apply(@NotNull PsiFile file, List<D2Problem> problems, @NotNull AnnotationHolder holder) {
        if (problems == null || problems.isEmpty()) {
            return;
        }
        Document document = file.getViewProvider().getDocument();
        if (document == null || document.getTextLength() == 0) {
            return;
        }
        for (D2Problem problem : problems) {
            if (problem.file() != null) {
                // The error is in an imported file: report it at the top of this one.
                holder.newAnnotation(HighlightSeverity.ERROR, problem.display()).range(lineRange(document, 0)).create();
                continue;
            }
            if (problem.line() <= 0 || problem.line() > document.getLineCount()) {
                holder.newAnnotation(HighlightSeverity.ERROR, problem.message()).fileLevel().create();
                continue;
            }
            HighlightSeverity severity = problem.warning() ? HighlightSeverity.WARNING : HighlightSeverity.ERROR;
            TextRange exact = exactRange(document, problem);
            if (exact != null) {
                // From the language server: it says where the problem ends, and it names imported files itself.
                if (problem.warning() || PsiTreeUtil.findElementOfClassAtRange(file, exact.getStartOffset(), exact.getEndOffset(),
                        PsiErrorElement.class) == null) {
                    holder.newAnnotation(severity, problem.message()).range(exact).create();
                }
                continue;
            }
            TextRange range = rangeAt(file, document, problem.line() - 1, problem.column() - 1);
            // The IDE's parser usually reports syntax errors at the same place already.
            if (PsiTreeUtil.findElementOfClassAtRange(file, range.getStartOffset(), range.getEndOffset(), PsiErrorElement.class) != null) {
                continue;
            }
            holder.newAnnotation(HighlightSeverity.ERROR, problem.message()).range(range).create();
        }
    }

    /** The range d2 gave, when it gave an end; cut to one line for a problem that runs over several. */
    private static @Nullable TextRange exactRange(Document document, D2Problem problem) {
        if (problem.endLine() <= 0 || problem.endLine() > document.getLineCount()) {
            return null;
        }
        TextRange first = lineRange(document, problem.line() - 1);
        int start = Math.min(document.getLineStartOffset(problem.line() - 1) + Math.max(problem.column() - 1, 0), first.getEndOffset());
        int end = problem.endLine() == problem.line()
                ? Math.min(document.getLineStartOffset(problem.line() - 1) + Math.max(problem.endColumn() - 1, 0), first.getEndOffset())
                : first.getEndOffset();
        return end > start ? new TextRange(start, end) : null;
    }

    /** The token at the reported position, or the rest of the line when there is none. */
    private static TextRange rangeAt(PsiFile file, Document document, int line, int column) {
        TextRange lineRange = lineRange(document, line);
        int offset = Math.min(lineRange.getStartOffset() + Math.max(column, 0), lineRange.getEndOffset());
        PsiElement element = file.findElementAt(offset);
        if (element != null && !(element instanceof PsiWhiteSpace) && element.getTextLength() > 0) {
            TextRange range = element.getTextRange().intersection(lineRange);
            if (range != null && !range.isEmpty()) {
                return range;
            }
        }
        return offset < lineRange.getEndOffset() ? new TextRange(offset, lineRange.getEndOffset()) : lineRange;
    }

    private static TextRange lineRange(Document document, int line) {
        int start = document.getLineStartOffset(line);
        int end = document.getLineEndOffset(line);
        if (start == end) {
            // Annotations need a non-empty range.
            if (end < document.getTextLength()) {
                end++;
            } else if (start > 0) {
                start--;
            }
        }
        return new TextRange(start, end);
    }
}
