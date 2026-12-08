package com.hamdiwanis.d2.exec;

import com.hamdiwanis.d2.settings.D2Settings;
import com.intellij.openapi.util.SystemInfo;
import com.intellij.util.EnvironmentUtil;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Finds the d2 executable: the configured path first, then PATH, then the usual install locations. */
public final class D2Executable {

    private static final long RECHECK_MS = 5_000;

    private static volatile String cached;
    private static volatile long checkedAt;

    private D2Executable() {
    }

    /** Forget the cached lookup, e.g. after the settings changed. */
    public static void invalidate() {
        checkedAt = 0;
    }

    /** Absolute path of a runnable d2, or null. Cheap to call often: the lookup is cached for a few seconds. */
    public static @Nullable String find() {
        long now = System.currentTimeMillis();
        String current = cached;
        if (now - checkedAt < RECHECK_MS && (current == null || new File(current).canExecute())) {
            return current;
        }
        current = locate();
        cached = current;
        checkedAt = now;
        return current;
    }

    private static @Nullable String locate() {
        String configured = D2Settings.get().executablePath;
        if (configured != null && !configured.isBlank()) {
            File file = new File(configured.trim());
            return file.isFile() && file.canExecute() ? file.getAbsolutePath() : null;
        }

        String name = SystemInfo.isWindows ? "d2.exe" : "d2";

        // An IDE started from the Dock does not inherit the shell's PATH, so look at the shell environment too.
        for (String path : new String[]{System.getenv("PATH"), EnvironmentUtil.getValue("PATH")}) {
            if (path == null) {
                continue;
            }
            for (String dir : path.split(File.pathSeparator)) {
                File file = new File(dir, name);
                if (!dir.isEmpty() && file.isFile() && file.canExecute()) {
                    return file.getAbsolutePath();
                }
            }
        }

        for (String candidate : candidates(name)) {
            File file = new File(candidate);
            if (file.isFile() && file.canExecute()) {
                return file.getAbsolutePath();
            }
        }
        return null;
    }

    private static List<String> candidates(String name) {
        String home = System.getProperty("user.home");
        List<String> result = new ArrayList<>();
        if (SystemInfo.isWindows) {
            String programFiles = System.getenv("ProgramFiles");
            String localAppData = System.getenv("LOCALAPPDATA");
            if (programFiles != null) {
                result.add(programFiles + "\\D2\\" + name);
            }
            if (localAppData != null) {
                result.add(localAppData + "\\Programs\\D2\\" + name);
                result.add(localAppData + "\\Microsoft\\WinGet\\Links\\" + name);
            }
            result.add(home + "\\scoop\\shims\\" + name);
            result.add(home + "\\go\\bin\\" + name);
        } else {
            result.add("/opt/homebrew/bin/" + name);
            result.add("/usr/local/bin/" + name);
            result.add("/usr/bin/" + name);
            result.add("/home/linuxbrew/.linuxbrew/bin/" + name);
            result.add(home + "/.local/bin/" + name);
            result.add(home + "/go/bin/" + name);
        }
        return result;
    }
}
