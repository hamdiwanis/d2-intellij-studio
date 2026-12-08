package com.hamdiwanis.d2.completion;

import com.hamdiwanis.d2.D2FileType;
import com.hamdiwanis.d2.D2Icons;
import com.hamdiwanis.d2.D2Keywords;
import com.hamdiwanis.d2.documentation.D2Describe;
import com.hamdiwanis.d2.documentation.D2Docs;
import com.hamdiwanis.d2.D2Language;
import com.hamdiwanis.d2.psi.D2Connection;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2ElementFactory;
import com.hamdiwanis.d2.psi.D2ImportPath;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.hamdiwanis.d2.psi.D2Resolve;
import com.hamdiwanis.d2.psi.D2SpreadExpr;
import com.hamdiwanis.d2.psi.D2Types;
import com.hamdiwanis.d2.psi.D2Value;
import com.intellij.codeInsight.AutoPopupController;
import com.intellij.codeInsight.completion.CompletionContributor;
import com.intellij.codeInsight.completion.CompletionParameters;
import com.intellij.codeInsight.completion.CompletionProvider;
import com.intellij.codeInsight.completion.CompletionResultSet;
import com.intellij.codeInsight.completion.CompletionType;
import com.intellij.codeInsight.completion.InsertHandler;
import com.intellij.codeInsight.lookup.LookupElement;
import com.intellij.codeInsight.lookup.LookupElementBuilder;
import com.intellij.icons.AllIcons;
import com.intellij.openapi.editor.Document;
import com.intellij.patterns.PlatformPatterns;
import com.intellij.psi.PsiElement;
import com.intellij.openapi.project.DumbService;
import com.intellij.openapi.vfs.VfsUtilCore;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiFile;
import com.intellij.psi.search.FileTypeIndex;
import com.intellij.psi.search.GlobalSearchScope;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.util.ProcessingContext;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Completes the closed sets of the language (keywords, style properties, shape names, enum values)
 * and the shapes, classes and variables already declared in the file.
 */
public final class D2CompletionContributor extends CompletionContributor {

    /** Keywords that are followed by a map or a dotted path more often than by a plain value. */
    private static final Set<String> NO_COLON = Set.of("style", "source-arrowhead", "target-arrowhead");

    private static final InsertHandler<LookupElement> ADD_COLON = (context, item) -> {
        Document document = context.getDocument();
        int offset = context.getTailOffset();
        CharSequence text = document.getCharsSequence();
        if (offset < text.length() && (text.charAt(offset) == ':' || text.charAt(offset) == '.')) {
            return;
        }
        document.insertString(offset, ": ");
        context.getEditor().getCaretModel().moveToOffset(offset + 2);
        AutoPopupController.getInstance(context.getProject()).scheduleAutoPopup(context.getEditor());
    };

    public D2CompletionContributor() {
        extend(CompletionType.BASIC, PlatformPatterns.psiElement().withLanguage(D2Language.INSTANCE), new CompletionProvider<>() {
            @Override
            protected void addCompletions(@NotNull CompletionParameters parameters, @NotNull ProcessingContext context,
                                          @NotNull CompletionResultSet result) {
                PsiElement position = parameters.getPosition();
                // Keys and values may contain dashes and spaces, so the prefix is everything from the start of the token.
                int length = Math.max(0, Math.min(parameters.getOffset() - position.getTextRange().getStartOffset(), position.getTextLength()));
                String typed = position.getText().substring(0, length);
                String prefix = typed;
                if (prefix.startsWith("\"") || prefix.startsWith("'")) {
                    prefix = prefix.substring(1);
                }
                CompletionResultSet set = result.withPrefixMatcher(prefix);

                PsiElement parent = position.getParent();
                if (completeVariable(position, typed, result)) {
                    return;
                }
                if (parent instanceof D2ImportPath) {
                    completeImport(parameters.getOriginalFile(), typed, result);
                } else if (parent instanceof D2KeySegment segment) {
                    completeKey(segment, parameters.getOriginalFile(), parameters.getOffset(), set);
                } else if (parent instanceof D2Value value) {
                    completeValue(value, parameters.getOriginalFile(), set);
                }
            }
        });
    }

    private static void completeKey(D2KeySegment segment, PsiFile originalFile, int caret, CompletionResultSet result) {
        boolean inConnection = segment.getParent() != null && segment.getParent().getParent() instanceof D2Connection;
        String owner = D2PsiUtil.ownerKey(segment);

        if (!inConnection) {
            if ("style".equals(owner)) {
                addKeywords(D2Keywords.STYLE, "style", result);
                return;
            }
            if ("d2-config".equals(owner)) {
                addKeywords(D2Keywords.CONFIG, "config", result);
                return;
            }
            if ("vars".equals(owner)) {
                addKeywords(List.of("d2-config"), "config", result);
                return;
            }
            addKeywords(D2Keywords.RESERVED, "keyword", result);
        }

        // Shapes declared directly below the place this key is written in, in this board or one it builds on.
        D2Resolve.Scope scope = D2Resolve.keyScope(segment);
        if (scope == null) {
            return;
        }
        D2Resolve.Index index = D2Resolve.index(originalFile);
        List<List<String>> boards = index.chain(scope.board());
        int depth = scope.path().size();
        Set<String> names = new LinkedHashSet<>();
        index.mentions().forEach((target, mentions) -> {
            List<String> path = target.path();
            if (target.kind() != D2Resolve.Kind.SHAPE || !boards.contains(target.board())
                    || path.size() != depth + 1 || !path.subList(0, depth).equals(scope.path())) {
                return;
            }
            // The key being typed is itself a mention; a shape only counts if it is named somewhere else too.
            for (D2KeySegment mention : mentions) {
                if (mention.getContainingFile() != originalFile || !mention.getTextRange().containsOffset(caret)) {
                    names.add(path.get(depth));
                    return;
                }
            }
        });
        for (String name : names) {
            result.addElement(LookupElementBuilder.create(D2ElementFactory.quoteKeyIfNeeded(name))
                    .withPresentableText(name)
                    .withLookupString(name)
                    .withIcon(AllIcons.Nodes.Class)
                    .withTypeText("shape"));
        }
    }

    /** After {@code @}: the other D2 files of the project, as paths relative to this file, without the extension. */
    private static void completeImport(PsiFile originalFile, String typed, CompletionResultSet result) {
        VirtualFile self = originalFile.getVirtualFile();
        VirtualFile dir = self == null ? null : self.getParent();
        if (dir == null || DumbService.isDumb(originalFile.getProject())) {
            return;
        }
        boolean quoted = typed.startsWith("\"") || typed.startsWith("'");
        CompletionResultSet set = result.withPrefixMatcher(quoted ? typed.substring(1) : typed);
        for (VirtualFile file : FileTypeIndex.getFiles(D2FileType.INSTANCE, GlobalSearchScope.projectScope(originalFile.getProject()))) {
            String path = file.equals(self) ? null : VfsUtilCore.findRelativePath(dir, file, '/');
            if (path == null) {
                continue;
            }
            if (path.endsWith(".d2")) {
                path = path.substring(0, path.length() - ".d2".length());
            }
            set.addElement(LookupElementBuilder.create(path).withIcon(D2Icons.FILE).withTypeText(file.getName()));
        }
    }

    /** Inside {@code ${...}}: the variables visible here, or the entries of the variable before the last dot. */
    private static boolean completeVariable(PsiElement position, String typed, CompletionResultSet result) {
        PsiElement parent = position.getParent();
        IElementType type = position.getNode().getElementType();
        int open = typed.lastIndexOf("${");
        if (open < 0 || typed.indexOf('}', open) >= 0 || type == D2Types.SINGLE_STRING
                || !(parent instanceof D2Value || parent instanceof D2SpreadExpr)) {
            return false;
        }
        String inside = typed.substring(open + 2);
        int dot = inside.lastIndexOf('.');
        List<String> path = new ArrayList<>();
        if (dot >= 0) {
            for (String piece : inside.substring(0, dot).split("\\.")) {
                path.add(piece.trim());
            }
        }
        // The copy being completed has the same vars as the real file, and its maps are the ones around the caret.
        D2Resolve.Index index = D2Resolve.index(position.getContainingFile());
        CompletionResultSet set = result.withPrefixMatcher(inside.substring(dot + 1).stripLeading());
        for (String name : index.varNames(parent, path)) {
            set.addElement(LookupElementBuilder.create(name).withIcon(AllIcons.Nodes.Variable).withTypeText("variable"));
        }
        return true;
    }

    private static void addKeywords(List<String> keywords, String type, CompletionResultSet result) {
        for (String keyword : keywords) {
            LookupElementBuilder element = LookupElementBuilder.create(keyword).bold().withTypeText(type);
            result.addElement(NO_COLON.contains(keyword) ? element : element.withInsertHandler(ADD_COLON));
        }
    }

    private static void completeValue(D2Value value, PsiFile originalFile, CompletionResultSet result) {
        D2Declaration declaration = PsiTreeUtil.getParentOfType(value, D2Declaration.class);
        if (declaration == null) {
            return;
        }
        String key = D2PsiUtil.lastKey(declaration);
        if (key == null) {
            return;
        }
        if (key.equals("class")) {
            for (String name : D2Resolve.index(originalFile).classNames()) {
                result.addElement(LookupElementBuilder.create(name).withIcon(AllIcons.Nodes.Tag).withTypeText("class"));
            }
            return;
        }
        double[] range = D2Describe.range(declaration);
        if (range != null) {
            String allowed = "allowed " + D2Docs.number(range[0]) + " to " + D2Docs.number(range[1]);
            result.addElement(LookupElementBuilder.create(D2Docs.number(range[0])).withTypeText("lowest, " + allowed));
            result.addElement(LookupElementBuilder.create(D2Docs.number(range[1])).withTypeText("highest, " + allowed));
            return;
        }
        for (String option : D2Keywords.valuesFor(key, D2PsiUtil.parentKey(declaration))) {
            result.addElement(LookupElementBuilder.create(option).withTypeText(key));
        }
    }
}
