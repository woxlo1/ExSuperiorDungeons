package io.github.woxlo1.exsuperiordungeons.core.safety;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

/** Fail-closed checks for generated instance directories and user-provided path segments. */
public final class PathSafety {

    private static final Pattern INSTANCE_NAME = Pattern.compile("sdng_[A-Za-z0-9_-]+");
    private static final Pattern SAFE_SEGMENT = Pattern.compile("[a-z0-9_-]+");

    private PathSafety() {
    }

    /** Returns whether a name may be used as a generated instance directory or world name. */
    public static boolean isInstanceName(String name) {
        return name != null && INSTANCE_NAME.matcher(name).matches();
    }

    /** Returns whether a user-provided segment is safe as a file or directory name. */
    public static boolean isSafeSegment(String value) {
        return value != null && SAFE_SEGMENT.matcher(value).matches();
    }

    /**
     * Returns whether a candidate may be deleted as a generated instance directory.
     * Every check must pass; any I/O problem fails closed.
     */
    public static boolean isDeletableInstance(Path worldContainer, Path candidate) {
        if (worldContainer == null || candidate == null) {
            return false;
        }
        try {
            Path container = worldContainer.toRealPath();
            if (!Files.isDirectory(container)) {
                return false;
            }
            Path normalized = candidate.toAbsolutePath().normalize();
            Path parent = normalized.getParent();
            if (parent == null || !parent.toRealPath().equals(container)) {
                return false;
            }
            String name = normalized.getFileName().toString();
            if (!isInstanceName(name) || Files.isSymbolicLink(normalized)) {
                return false;
            }
            Path real = normalized.toRealPath();
            return Files.isDirectory(real) && real.getParent().equals(container);
        } catch (IOException | SecurityException e) {
            return false;
        }
    }
}
