package io.github.woxlo1.exsuperiordungeons.core.files;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;

import io.github.woxlo1.exsuperiordungeons.core.safety.PathSafety;

/** Deletes only directories that pass the generated-instance safety gate. */
public final class GeneratedInstanceCleaner {

    private GeneratedInstanceCleaner() {
    }

    /**
     * Deletes one generated instance directory. Refuses a missing, unsafe or
     * symlinked candidate before touching the file system.
     *
     * @throws java.nio.file.AccessDeniedException when the gate refuses the candidate
     */
    public static void deleteGenerated(Path worldContainer, Path candidate) throws IOException {
        if (!PathSafety.isDeletableInstance(worldContainer, candidate)) {
            throw new java.nio.file.AccessDeniedException(String.valueOf(candidate));
        }
        Path target = candidate.toAbsolutePath().normalize();
        Files.walkFileTree(target, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException failure) throws IOException {
                if (failure != null) {
                    throw failure;
                }
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    /** Deletes a generated instance when it exists; repeated calls are safe. */
    public static boolean deleteGeneratedIfExists(Path worldContainer, Path candidate) throws IOException {
        if (candidate == null || !Files.exists(candidate.toAbsolutePath().normalize(),
                LinkOption.NOFOLLOW_LINKS)) {
            return false;
        }
        deleteGenerated(worldContainer, candidate);
        return true;
    }
}
