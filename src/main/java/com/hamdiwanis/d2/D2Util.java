package com.hamdiwanis.d2;

import com.google.common.collect.Lists;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiComment;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiManager;
import com.intellij.psi.PsiWhiteSpace;
import com.intellij.psi.search.FileTypeIndex;
import com.intellij.psi.search.GlobalSearchScope;
import com.intellij.psi.util.PsiTreeUtil;
import com.hamdiwanis.d2.psi.D2File;
import com.hamdiwanis.d2.psi.D2Property;
import org.jetbrains.annotations.NotNull;

import java.util.*;
public class D2Util {

    /**
     * Searches the entire project for D2 language files with instances of the D2 property with the given key.
     *
     * @param project current project
     * @param key     to check
     * @return matching properties
     */
    public static List<D2Property> findProperties(Project project, String key) {
        List<D2Property> result = new ArrayList<>();
        Collection<VirtualFile> virtualFiles =
                FileTypeIndex.getFiles(D2FileType.INSTANCE, GlobalSearchScope.allScope(project));
        for (VirtualFile virtualFile : virtualFiles) {
            D2File D2File = (D2File) PsiManager.getInstance(project).findFile(virtualFile);
            if (D2File != null) {
                D2Property[] properties = PsiTreeUtil.getChildrenOfType(D2File, D2Property.class);
                if (properties != null) {
                    for (D2Property property : properties) {
                        if (key.equals(property.getKey())) {
                            result.add(property);
                        }
                    }
                }
            }
        }
        return result;
    }

    public static List<D2Property> findProperties(Project project) {
        List<D2Property> result = new ArrayList<>();
        Collection<VirtualFile> virtualFiles =
                FileTypeIndex.getFiles(D2FileType.INSTANCE, GlobalSearchScope.allScope(project));
        for (VirtualFile virtualFile : virtualFiles) {
            D2File D2File = (D2File) PsiManager.getInstance(project).findFile(virtualFile);
            if (D2File != null) {
                D2Property[] properties = PsiTreeUtil.getChildrenOfType(D2File, D2Property.class);
                if (properties != null) {
                    Collections.addAll(result, properties);
                }
            }
        }
        return result;
    }

    /**
     * Attempts to collect any comment elements above the D2 key/value pair.
     */
    public static @NotNull String findDocumentationComment(D2Property property) {
        List<String> result = new LinkedList<>();
        PsiElement element = property.getPrevSibling();
        while (element instanceof PsiComment || element instanceof PsiWhiteSpace) {
            if (element instanceof PsiComment) {
                String commentText = element.getText().replaceFirst("[!# ]+", "");
                result.add(commentText);
            }
            element = element.getPrevSibling();
        }
        return StringUtil.join(Lists.reverse(result), "\n ");
    }

}