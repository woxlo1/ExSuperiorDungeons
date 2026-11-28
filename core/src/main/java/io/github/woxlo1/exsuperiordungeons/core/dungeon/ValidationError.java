package io.github.woxlo1.exsuperiordungeons.core.dungeon;

/**
 * An actionable finding: which file, which key path, and what class of problem.
 * The text is rendered by the host through the i18n catalog.
 */
public record ValidationError(String file, String keyPath, ValidationCode code) {

    public ValidationError {
        if (file == null || keyPath == null || code == null) {
            throw new IllegalArgumentException("Validation error fields must not be null");
        }
    }
}
