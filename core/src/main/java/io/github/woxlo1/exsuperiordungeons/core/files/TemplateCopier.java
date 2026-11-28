package io.github.woxlo1.exsuperiordungeons.core.files;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Set;

import io.github.woxlo1.exsuperiordungeons.core.safety.PathSafety;

/**
 * Copies a template world into a new generated instance directory. The copy
 * refuses symlinks and special files, omits the world-unique {@code uid.dat}
 * and stale {@code session.lock}, and removes a partial copy on failure.
 */
public final class TemplateCopier {

    private static final Set<String> EXCLUDED_ROOT_FILES = Set.of("uid.dat", "session.lock");

    private TemplateCopier() {
    }

    /**
     * @param worldContainer server world container
     * @param templateName safe direct-child name of the source world
     * @param instanceName generated instance name, starting with {@code sdng_}
     * @return the new instance directory
     */
    public static Path copy(Path worldContainer, String templateName, String instanceName) throws IOException {
        if (!PathSafety.isSafeSegment(templateName)) {
            throw new IllegalArgumentException("Unsafe template name");
        }
        if (!PathSafety.isInstanceName(instanceName)) {
            throw new IllegalArgumentException("Unsafe instance name");
        }
        if (worldContainer == null) {
            throw new IllegalArgumentException("Missing world container");
        }

        Path container = worldContainer.toRealPath();
        if (!Files.isDirectory(container)) {
            throw new NotDirectoryException(container.toString());
        }
        Path template = child(container, templateName);
        Path target = child(container, instanceName);
        if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
            throw new FileAlreadyExistsException(target.toString());
        }
        if (!Files.isDirectory(template) || Files.isSymbolicLink(template)
                || !Files.isRegularFile(template.resolve("level.dat"), LinkOption.NOFOLLOW_LINKS)) {
            throw new NotDirectoryException("Template world is missing level.dat: " + template);
        }

        Files.createDirectory(target);
        try {
            Files.walkFileTree(template, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                    rejectUnsupported(dir);
                    if (!dir.equals(template)) {
                        Files.createDirectory(target.resolve(relative(dir)));
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    rejectUnsupported(file);
                    if (!attrs.isRegularFile()) {
                        throw new IOException("Template contains a non-regular file: " + file);
                    }
                    String relative = relative(file);
                    if (EXCLUDED_ROOT_FILES.contains(relative)) {
                        return FileVisitResult.CONTINUE;
                    }
                    Files.copy(file, target.resolve(relative));
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException failure) throws IOException {
                    throw failure;
                }

                private String relative(Path path) {
                    return template.relativize(path).toString();
                }

                private void rejectUnsupported(Path path) throws IOException {
                    if (Files.isSymbolicLink(path)) {
                        throw new IOException("Template contains a symbolic link: " + path);
                    }
                }
            });
            return target;
        } catch (IOException | RuntimeException e) {
            GeneratedInstanceCleaner.deleteGeneratedIfExists(container, target);
            throw e;
        }
    }

    private static Path child(Path container, String name) throws IOException {
        Path candidate = container.resolve(name).toAbsolutePath().normalize();
        Path parent = candidate.getParent();
        if (parent == null || !parent.toRealPath().equals(container)) {
            throw new java.nio.file.AccessDeniedException(candidate.toString());
        }
        return candidate;
    }
}
