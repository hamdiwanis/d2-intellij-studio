package com.hamdiwanis.d2.psi;

import com.hamdiwanis.d2.index.D2ImportIndex;
import com.intellij.openapi.project.DumbService;
import com.intellij.openapi.project.IndexNotReadyException;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiManager;
import com.intellij.psi.search.GlobalSearchScope;
import com.intellij.psi.util.CachedValueProvider;
import com.intellij.psi.util.CachedValuesManager;
import com.intellij.psi.util.PsiModificationTracker;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.util.indexing.FileBasedIndex;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * {@code @path/to/file} and {@code @file.key.path}: which file an import names, which files import a file.
 * <p>
 * The path is relative to the importing file, the {@code .d2} extension is optional, and anything after
 * the file name is a key inside that file whose map is imported instead of the whole file.
 */
public final class D2Imports {

    /**
     * @param file       the imported file
     * @param pathLength how many characters of the written path (without quotes) name the file
     * @param keys       the key path inside the file, empty when the whole file is imported
     */
    public record Resolved(@NotNull PsiFile file, int pathLength, @NotNull List<String> keys) {
    }

    private D2Imports() {
    }

    public static @Nullable Resolved resolve(@NotNull D2ImportPath importPath) {
        PsiFile containing = importPath.getContainingFile().getOriginalFile();
        VirtualFile source = containing.getVirtualFile();
        VirtualFile dir = source == null ? null : source.getParent();
        if (dir == null) {
            return null;
        }
        String path = D2PsiUtil.unquote(importPath.getText());
        int firstDot = path.lastIndexOf('/') + 1;
        for (int cut = path.length(); cut > firstDot; cut = path.lastIndexOf('.', cut - 1)) {
            VirtualFile target = find(dir, path.substring(0, cut));
            if (target != null) {
                PsiFile file = PsiManager.getInstance(containing.getProject()).findFile(target);
                if (file == null) {
                    return null;
                }
                List<String> keys = new ArrayList<>();
                if (cut < path.length()) {
                    for (String key : path.substring(cut + 1).split("\\.")) {
                        keys.add(key.trim());
                    }
                }
                return new Resolved(file, cut, keys);
            }
            if (path.lastIndexOf('.', cut - 1) < firstDot) {
                break;
            }
        }
        return null;
    }

    private static @Nullable VirtualFile find(VirtualFile dir, String path) {
        if (path.isEmpty()) {
            return null;
        }
        VirtualFile target = file(dir, path);
        return target != null ? target : file(dir, path + ".d2");
    }

    private static @Nullable VirtualFile file(VirtualFile dir, String path) {
        VirtualFile target = path.startsWith("/") ? dir.getFileSystem().findFileByPath(path) : dir.findFileByRelativePath(path);
        return target == null || target.isDirectory() ? null : target;
    }

    /** The maps in {@code container} (a file or a map) that the key path {@code keys} leads to. */
    public static @NotNull List<D2Block> blocksAt(@NotNull PsiElement container, @NotNull List<String> keys) {
        List<D2Block> result = new ArrayList<>();
        for (D2Declaration declaration : PsiTreeUtil.getChildrenOfTypeAsList(container, D2Declaration.class)) {
            D2KeyPath path = declaration.getKeyPath();
            D2Block block = declaration.getBlock();
            if (path == null || block == null) {
                continue;
            }
            List<String> names = path.getKeySegmentList().stream().map(D2PsiUtil::name).toList();
            if (names.isEmpty() || names.size() > keys.size() || !keys.subList(0, names.size()).equals(names)) {
                continue;
            }
            if (names.size() == keys.size()) {
                result.add(block);
            } else {
                result.addAll(blocksAt(block, keys.subList(names.size(), keys.size())));
            }
        }
        return result;
    }

    /** The import paths written in {@code file}. */
    public static @NotNull List<D2ImportPath> importPaths(@NotNull PsiFile file) {
        return new ArrayList<>(PsiTreeUtil.findChildrenOfType(file, D2ImportPath.class));
    }

    /** True when the file has an import that cannot be found, so names may come from somewhere unknown. */
    public static boolean hasUnresolvedImports(@NotNull PsiFile file) {
        for (D2ImportPath path : importPaths(file)) {
            if (resolve(path) == null) {
                return true;
            }
        }
        return false;
    }

    /** Every file {@code file} imports, directly or through another import. */
    public static @NotNull Set<PsiFile> imported(@NotNull PsiFile file) {
        Set<PsiFile> seen = new LinkedHashSet<>();
        Deque<PsiFile> queue = new ArrayDeque<>();
        queue.add(file);
        PsiFile self = file.getOriginalFile();
        while (!queue.isEmpty()) {
            for (D2ImportPath path : importPaths(queue.poll())) {
                Resolved resolved = resolve(path);
                if (resolved != null && !resolved.file().equals(self) && seen.add(resolved.file())) {
                    queue.add(resolved.file());
                }
            }
        }
        return seen;
    }

    /** Every file of the project that imports {@code file}, directly or through another import. */
    public static @NotNull Set<PsiFile> importers(@NotNull PsiFile file) {
        PsiFile original = file.getOriginalFile();
        if (original.getVirtualFile() == null) {
            return Set.of();
        }
        return CachedValuesManager.getCachedValue(original, () -> CachedValueProvider.Result.create(
                findImporters(original), PsiModificationTracker.MODIFICATION_COUNT));
    }

    private static Set<PsiFile> findImporters(PsiFile file) {
        Project project = file.getProject();
        Set<PsiFile> result = new LinkedHashSet<>();
        if (DumbService.isDumb(project)) {
            return result;
        }
        PsiManager manager = PsiManager.getInstance(project);
        Deque<PsiFile> queue = new ArrayDeque<>();
        queue.add(file);
        try {
            while (!queue.isEmpty()) {
                PsiFile target = queue.poll();
                String key = D2ImportIndex.key(target.getVirtualFile().getNameWithoutExtension());
                for (VirtualFile candidate : FileBasedIndex.getInstance()
                        .getContainingFiles(D2ImportIndex.NAME, key, GlobalSearchScope.projectScope(project))) {
                    PsiFile importer = manager.findFile(candidate);
                    if (importer == null || importer.equals(file) || result.contains(importer)) {
                        continue;
                    }
                    for (D2ImportPath path : importPaths(importer)) {
                        Resolved resolved = resolve(path);
                        if (resolved != null && resolved.file().equals(target)) {
                            result.add(importer);
                            queue.add(importer);
                            break;
                        }
                    }
                }
            }
        } catch (IndexNotReadyException ignored) {
            // Indexing started meanwhile: what was found so far is still right.
        }
        return result;
    }
}
