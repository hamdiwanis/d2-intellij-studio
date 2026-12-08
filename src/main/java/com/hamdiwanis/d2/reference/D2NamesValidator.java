package com.hamdiwanis.d2.reference;

import com.intellij.lang.refactoring.NamesValidator;
import com.intellij.openapi.project.Project;
import org.jetbrains.annotations.NotNull;

/** D2 keys can be almost any text (they are quoted when needed), so Rename accepts anything on one line. */
public final class D2NamesValidator implements NamesValidator {

    @Override
    public boolean isKeyword(@NotNull String name, Project project) {
        return false;
    }

    @Override
    public boolean isIdentifier(@NotNull String name, Project project) {
        return !name.isBlank() && name.indexOf('\n') < 0 && name.indexOf('\r') < 0 && name.equals(name.strip());
    }
}
