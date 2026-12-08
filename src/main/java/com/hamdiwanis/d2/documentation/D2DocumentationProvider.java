package com.hamdiwanis.d2.documentation;

import com.hamdiwanis.d2.psi.D2Array;
import com.hamdiwanis.d2.psi.D2Declaration;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.hamdiwanis.d2.psi.D2Resolve;
import com.hamdiwanis.d2.psi.D2Value;
import com.intellij.lang.documentation.AbstractDocumentationProvider;
import com.intellij.lang.documentation.DocumentationMarkup;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiManager;
import com.intellij.psi.impl.FakePsiElement;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Quick Documentation: what a keyword does and which values it takes, and for a shape, class, variable or
 * board what the diagram says about it.
 */
public final class D2DocumentationProvider extends AbstractDocumentationProvider {

    /** Stands for a keyword where there is no key to point at: an item of the completion list. */
    private static final class KeywordElement extends FakePsiElement {
        private final PsiElement context;
        private final String name;
        private final String owner;

        KeywordElement(PsiElement context, String name, String owner) {
            this.context = context;
            this.name = name;
            this.owner = owner;
        }

        @Override
        public PsiElement getParent() {
            return context;
        }

        @Override
        public String getName() {
            return name;
        }
    }

    /** The key before {@code segment} when {@code segment} is a keyword D2 documents; otherwise null. */
    private static @Nullable D2Docs.Entry keyword(D2KeySegment segment) {
        if (D2PsiUtil.isQuoted(segment)) {
            return null;
        }
        String name = D2PsiUtil.name(segment);
        String owner = D2PsiUtil.ownerKey(segment);
        D2Docs.Entry entry = D2Docs.find(name, owner);
        if (entry == null) {
            return null;
        }
        boolean config = name.equalsIgnoreCase("d2-config") || "d2-config".equals(owner);
        // Anything else below vars is a variable of that name, not the keyword.
        if (!config && D2PsiUtil.isInside(segment, "vars") && !(name.equalsIgnoreCase("vars") && owner == null)) {
            return null;
        }
        return config || D2PsiUtil.isKeyword(segment) ? entry : null;
    }

    @Override
    public @Nullable PsiElement getCustomDocumentationElement(@NotNull Editor editor, @NotNull PsiFile file,
                                                              @Nullable PsiElement contextElement, int targetOffset) {
        if (contextElement == null) {
            return null;
        }
        D2KeySegment segment = PsiTreeUtil.getParentOfType(contextElement, D2KeySegment.class, false);
        if (segment != null) {
            return keyword(segment) != null ? segment : null;
        }
        // On a plain value, show the key it belongs to: "0.4" explains opacity, "cylinder" explains shape.
        D2Value value = PsiTreeUtil.getParentOfType(contextElement, D2Value.class, false);
        if (value == null || file.findReferenceAt(targetOffset) != null) {
            return null;
        }
        PsiElement parent = value.getParent();
        if (parent instanceof D2Array && parent.getParent() instanceof D2Value outer) {
            parent = outer.getParent();
        }
        if (parent instanceof D2Declaration declaration && declaration.getKeyPath() != null) {
            List<D2KeySegment> segments = declaration.getKeyPath().getKeySegmentList();
            D2KeySegment last = segments.isEmpty() ? null : segments.get(segments.size() - 1);
            return last != null && keyword(last) != null ? last : null;
        }
        return null;
    }

    @Override
    public @Nullable PsiElement getDocumentationElementForLookupItem(PsiManager psiManager, Object object, PsiElement element) {
        if (!(object instanceof String name) || element == null || !(element.getParent() instanceof D2KeySegment segment)) {
            return null;
        }
        String owner = D2PsiUtil.ownerKey(segment);
        return D2Docs.find(name, owner) == null ? null : new KeywordElement(element, name, owner);
    }

    @Override
    public @Nullable String generateDoc(PsiElement element, @Nullable PsiElement originalElement) {
        if (element instanceof KeywordElement keyword) {
            D2Docs.Entry entry = D2Docs.find(keyword.name, keyword.owner);
            return entry == null ? null : keywordDoc(keyword.name, keyword.owner, entry);
        }
        if (!(element instanceof D2KeySegment segment)) {
            return null;
        }
        D2Docs.Entry entry = keyword(segment);
        if (entry != null) {
            return keywordDoc(D2PsiUtil.name(segment), D2PsiUtil.ownerKey(segment), entry);
        }
        return nameDoc(segment, originalElement);
    }

    /** Shown when the pointer is over a name with Ctrl/Cmd held. */
    @Override
    public @Nullable String getQuickNavigateInfo(PsiElement element, PsiElement originalElement) {
        if (!(element instanceof D2KeySegment segment) || keyword(segment) != null) {
            return null;
        }
        D2Resolve.Target target = D2Resolve.target(segment);
        if (target == null) {
            return null;
        }
        String label = D2Describe.properties(D2Describe.mentions(segment, originalElement)).get("label");
        String text = target.kind().label() + " " + fullName(target);
        return StringUtil.escapeXmlEntities(label == null || target.kind() != D2Resolve.Kind.SHAPE ? text : text + ": " + label);
    }

    // ---- keywords ----

    private static String keywordDoc(String name, @Nullable String owner, D2Docs.Entry entry) {
        StringBuilder html = new StringBuilder();
        html.append(DocumentationMarkup.DEFINITION_START)
                .append("<b>").append(escape(name.toLowerCase())).append("</b> ")
                .append(DocumentationMarkup.GRAYED_START).append(entry.kind()).append(DocumentationMarkup.GRAYED_END)
                .append(DocumentationMarkup.DEFINITION_END);
        html.append(DocumentationMarkup.CONTENT_START).append(escape(entry.summary())).append(DocumentationMarkup.CONTENT_END);
        html.append(DocumentationMarkup.SECTIONS_START);
        String values = D2Docs.values(name, owner);
        if (values != null) {
            section(html, "Values:", escape(values));
        }
        section(html, "See:", "<a href=\"" + entry.url() + "\">d2lang.com/tour/" + entry.page() + "</a>");
        html.append(DocumentationMarkup.SECTIONS_END);
        return html.toString();
    }

    // ---- shapes, boards, classes, variables ----

    private static @Nullable String nameDoc(D2KeySegment segment, @Nullable PsiElement context) {
        D2Resolve.Target target = D2Resolve.target(segment);
        if (target == null) {
            return null;
        }
        List<D2KeySegment> mentions = D2Describe.mentions(segment, context);
        StringBuilder html = new StringBuilder();
        html.append(DocumentationMarkup.DEFINITION_START)
                .append(kindLabel(target)).append(" <b>").append(escape(fullName(target))).append("</b>")
                .append(DocumentationMarkup.DEFINITION_END);
        html.append(DocumentationMarkup.SECTIONS_START);
        switch (target.kind()) {
            case SHAPE -> {
                for (Map.Entry<String, String> property : D2Describe.properties(mentions).entrySet()) {
                    section(html, StringUtil.capitalize(property.getKey()) + ":", escape(property.getValue()));
                }
                if (!target.board().isEmpty()) {
                    section(html, "Board:", escape(boardName(target.board())));
                }
            }
            case VAR -> {
                String value = D2Describe.variableValue(mentions);
                if (value != null) {
                    section(html, "Value:", escape(value));
                } else {
                    entries(html, "Entries:", D2Describe.entries(mentions));
                }
            }
            case CLASS -> entries(html, "Sets:", D2Describe.entries(mentions));
            case BOARD -> {
                if (target.board().size() > 2) {
                    section(html, "Inside:", escape(boardName(target.board().subList(0, target.board().size() - 2))));
                }
            }
        }
        section(html, "Declared in:", escape(location(mentions.get(0))));
        if (mentions.size() > 1) {
            section(html, "Mentioned:", mentions.size() + " times");
        }
        html.append(DocumentationMarkup.SECTIONS_END);
        return html.toString();
    }

    private static void entries(StringBuilder html, String title, List<String> entries) {
        if (entries.isEmpty()) {
            return;
        }
        List<String> lines = new ArrayList<>();
        for (String entry : entries.subList(0, Math.min(8, entries.size()))) {
            lines.add("<code>" + escape(entry) + "</code>");
        }
        if (entries.size() > 8) {
            lines.add("…");
        }
        section(html, title, String.join("<br>", lines));
    }

    private static String kindLabel(D2Resolve.Target target) {
        if (target.kind() != D2Resolve.Kind.BOARD) {
            return target.kind().label();
        }
        String kind = target.board().get(target.board().size() - 2);
        return kind.substring(0, kind.length() - 1); // layers -> layer
    }

    private static String fullName(D2Resolve.Target target) {
        return target.kind() == D2Resolve.Kind.BOARD ? target.board().get(target.board().size() - 1) : String.join(".", target.path());
    }

    private static String boardName(List<String> board) {
        return String.join(".", board);
    }

    private static String location(D2KeySegment declaration) {
        PsiFile file = declaration.getContainingFile();
        Document document = PsiDocumentManager.getInstance(file.getProject()).getDocument(file);
        int offset = declaration.getTextOffset();
        String line = document == null || offset > document.getTextLength() ? "" : ", line " + (document.getLineNumber(offset) + 1);
        return file.getName() + line;
    }

    private static void section(StringBuilder html, String title, String content) {
        html.append(DocumentationMarkup.SECTION_HEADER_START).append(title)
                .append(DocumentationMarkup.SECTION_SEPARATOR).append(content).append(DocumentationMarkup.SECTION_END);
    }

    private static String escape(String text) {
        return StringUtil.escapeXmlEntities(text);
    }
}
