package com.hamdiwanis.d2.format;

import com.hamdiwanis.d2.exec.D2Executable;
import com.hamdiwanis.d2.exec.D2Runner;
import com.hamdiwanis.d2.psi.D2File;
import com.intellij.formatting.service.AsyncDocumentFormattingService;
import com.intellij.formatting.service.AsyncFormattingRequest;
import com.intellij.psi.PsiFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.EnumSet;
import java.util.Set;

/**
 * Reformat Code for D2 files, done by {@code d2 fmt}. Because it is a regular formatter, the IDE's
 * "Reformat code" action on save works with it too; nothing is formatted unless the user asks.
 */
public final class D2FormattingService extends AsyncDocumentFormattingService {

    @Override
    public @NotNull Set<Feature> getFeatures() {
        return EnumSet.noneOf(Feature.class);
    }

    @Override
    public boolean canFormat(@NotNull PsiFile file) {
        return file instanceof D2File && D2Executable.find() != null;
    }

    @Override
    protected @Nullable FormattingTask createFormattingTask(@NotNull AsyncFormattingRequest request) {
        String text = request.getDocumentText();
        File ioFile = request.getIOFile();
        File workDir = ioFile == null ? null : ioFile.getParentFile();
        D2Runner.Handle handle = new D2Runner.Handle();
        return new FormattingTask() {
            @Override
            public void run() {
                D2Runner.Result result = D2Runner.format(text, workDir, handle);
                if (result.cancelled()) {
                    return;
                }
                if (result.ok()) {
                    request.onTextReady(result.stdout());
                } else {
                    request.onError("d2 fmt failed", result.errorText());
                }
            }

            @Override
            public boolean cancel() {
                handle.cancel();
                return true;
            }

            @Override
            public boolean isRunUnderProgress() {
                return true;
            }
        };
    }

    @Override
    protected @NotNull String getNotificationGroupId() {
        return "D2";
    }

    @Override
    protected @NotNull String getName() {
        return "d2 fmt";
    }
}
