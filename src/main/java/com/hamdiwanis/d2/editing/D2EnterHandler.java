package com.hamdiwanis.d2.editing;

import com.hamdiwanis.d2.psi.D2File;
import com.hamdiwanis.d2.psi.D2Types;
import com.intellij.codeInsight.editorActions.enter.EnterHandlerDelegate;
import com.intellij.injected.editor.EditorWindow;
import com.intellij.lang.injection.InjectedLanguageManager;
import com.intellij.psi.impl.source.tree.injected.InjectedLanguageEditorUtil;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.EditorModificationUtil;
import com.intellij.openapi.editor.actionSystem.EditorActionHandler;
import com.intellij.openapi.util.Ref;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;

import java.util.regex.Pattern;

/**
 * Enter inside a {@code |md ...|} text block or a {@code """} comment. The indent model sees these as one
 * token and would put the new line at the level of the statement, so this keeps the indent of the text:
 * <ul>
 *   <li>after the opening {@code |md}: one level in, and the closing {@code |} is added if it is missing;</li>
 *   <li>after the opening {@code """}: the closing {@code """} is added if it is missing;</li>
 *   <li>anywhere else inside: the indent of the current line.</li>
 * </ul>
 */
public final class D2EnterHandler implements EnterHandlerDelegate {

    private static final Pattern BLOCK_OPENER = Pattern.compile("(\\|{1,3}|\\|`)[A-Za-z0-9_+#-]*[ \\t]*");
    private static final Pattern COMMENT_OPENER = Pattern.compile("\"\"\"[ \\t]*");

    @Override
    public Result preprocessEnter(@NotNull PsiFile file, @NotNull Editor editor, @NotNull Ref<Integer> caretOffset,
                                  @NotNull Ref<Integer> caretAdvance, @NotNull DataContext dataContext,
                                  EditorActionHandler originalHandler) {
        if (!(file instanceof D2File) && editor instanceof EditorWindow) {
            // The caret is in Markdown or code injected into a block string. A line break typed there would
            // start at the margin; the new line has to get the indent the block has in the diagram.
            PsiFile host = InjectedLanguageManager.getInstance(file.getProject()).getTopLevelFile(file);
            editor = InjectedLanguageEditorUtil.getTopLevelEditor(editor);
            if (host instanceof D2File) {
                file = host;
                caretOffset = Ref.create(editor.getCaretModel().getOffset());
            }
        }
        int offset = caretOffset.get();
        if (!(file instanceof D2File) || offset <= 0 || editor.getSelectionModel().hasSelection()) {
            return Result.Continue;
        }
        Document document = editor.getDocument();
        PsiDocumentManager.getInstance(file.getProject()).commitDocument(document);
        PsiElement token = file.findElementAt(offset - 1);
        IElementType type = token == null ? null : token.getNode().getElementType();
        boolean comment = type == D2Types.BLOCK_COMMENT;
        if (type != D2Types.BLOCK_STRING && !comment) {
            return Result.Continue;
        }
        TextRange range = token.getTextRange();
        String text = token.getText();
        String closer = closer(text, comment);
        boolean closed = text.length() >= 2 * closer.length() && text.endsWith(closer);
        if (closed && offset == range.getEndOffset()) {
            return Result.Continue; // after the closing delimiter: an ordinary new line
        }

        String lineIndent = D2Statements.lineIndent(document, offset);
        int line = document.getLineNumber(offset);
        boolean afterOpener = document.getLineNumber(range.getStartOffset()) == line
                && (comment ? COMMENT_OPENER : BLOCK_OPENER).matcher(text.substring(0, offset - range.getStartOffset())).matches();
        boolean restOfLineEmpty = document.getText(new TextRange(offset, document.getLineEndOffset(line))).isBlank();
        String indent = afterOpener && !comment ? lineIndent + D2Statements.indentUnit(file) : lineIndent;

        String inserted = "\n" + indent;
        if (afterOpener && !closed && restOfLineEmpty) {
            inserted += "\n" + lineIndent + closer;
        }
        document.insertString(offset, inserted);
        editor.getCaretModel().moveToOffset(offset + 1 + indent.length());
        EditorModificationUtil.scrollToCaret(editor);
        return Result.Stop;
    }

    /** What ends the token that starts like {@code text}. */
    private static String closer(String text, boolean comment) {
        if (comment) {
            return "\"\"\"";
        }
        if (text.startsWith("|||")) {
            return "|||";
        }
        if (text.startsWith("||")) {
            return "||";
        }
        return text.startsWith("|`") ? "`|" : "|";
    }
}
