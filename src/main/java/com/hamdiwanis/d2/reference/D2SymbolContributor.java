package com.hamdiwanis.d2.reference;

import com.hamdiwanis.d2.index.D2SymbolIndex;
import com.hamdiwanis.d2.psi.D2File;
import com.hamdiwanis.d2.psi.D2KeySegment;
import com.hamdiwanis.d2.psi.D2PsiUtil;
import com.hamdiwanis.d2.psi.D2Resolve;
import com.intellij.navigation.ChooseByNameContributorEx;
import com.intellij.navigation.NavigationItem;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiManager;
import com.intellij.psi.search.GlobalSearchScope;
import com.intellij.util.Processor;
import com.intellij.util.indexing.FileBasedIndex;
import com.intellij.util.indexing.FindSymbolParameters;
import com.intellij.util.indexing.IdFilter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/** Go to Symbol: the shapes, boards, classes and variables declared in the project's D2 files. */
public final class D2SymbolContributor implements ChooseByNameContributorEx {

    @Override
    public void processNames(@NotNull Processor<? super String> processor, @NotNull GlobalSearchScope scope, @Nullable IdFilter filter) {
        FileBasedIndex.getInstance().processAllKeys(D2SymbolIndex.NAME, processor, scope, filter);
    }

    @Override
    public void processElementsWithName(@NotNull String name, @NotNull Processor<? super NavigationItem> processor,
                                        @NotNull FindSymbolParameters parameters) {
        PsiManager manager = PsiManager.getInstance(parameters.getProject());
        for (VirtualFile file : FileBasedIndex.getInstance().getContainingFiles(D2SymbolIndex.NAME, name, parameters.getSearchScope())) {
            PsiFile psi = manager.findFile(file);
            if (!(psi instanceof D2File)) {
                continue;
            }
            for (Map.Entry<D2Resolve.Target, List<D2KeySegment>> entry : D2Resolve.index(psi).mentions().entrySet()) {
                // Only what this file itself declares: names it gets from an import are listed under that file.
                D2KeySegment declaration = entry.getValue().get(0);
                if (declaration.getContainingFile() == psi && name.equals(D2PsiUtil.name(declaration))
                        && declaration instanceof NavigationItem item && !processor.process(item)) {
                    return;
                }
            }
        }
    }
}
