package io.github.woxlo1.exsuperiordungeons.core.files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Covers template copying and the deletion gate used by startup sweep and teardown. */
class InstanceFilesTest {

    @TempDir
    Path tempDir;

    @Test
    void copiesNestedTemplateContentIntoGeneratedDirectory() throws IOException {
        Path container = Files.createDirectory(tempDir.resolve("worlds"));
        Path template = createTemplate(container, "dungeon_template");

        Path target = TemplateCopier.copy(container, "dungeon_template", "sdng_run_1");

        assertTrue(Files.isRegularFile(target.resolve("level.dat")));
        assertEquals("world", Files.readString(target.resolve("level.dat")));
        assertEquals("block", Files.readString(target.resolve("region/data.dat")));
        assertTrue(Files.isRegularFile(template.resolve("level.dat")));
    }

    @Test
    void omitsWorldUniquenessAndLockFiles() throws IOException {
        Path container = Files.createDirectory(tempDir.resolve("worlds"));
        Path template = createTemplate(container, "dungeon_template");
        Files.writeString(template.resolve("uid.dat"), "old-uid");
        Files.writeString(template.resolve("session.lock"), "old-lock");

        Path target = TemplateCopier.copy(container, "dungeon_template", "sdng_run_1");

        assertFalse(Files.exists(target.resolve("uid.dat")));
        assertFalse(Files.exists(target.resolve("session.lock")));
        assertTrue(Files.isRegularFile(target.resolve("level.dat")));
    }

    @Test
    void refusesUnsafeNamesAndExistingTargets() throws IOException {
        Path container = Files.createDirectory(tempDir.resolve("worlds"));
        createTemplate(container, "dungeon_template");
        TemplateCopier.copy(container, "dungeon_template", "sdng_run_1");

        assertThrows(IllegalArgumentException.class,
                () -> TemplateCopier.copy(container, "../escape", "sdng_run_2"));
        assertThrows(IllegalArgumentException.class,
                () -> TemplateCopier.copy(container, "dungeon_template", "world"));
        assertThrows(FileAlreadyExistsException.class,
                () -> TemplateCopier.copy(container, "dungeon_template", "sdng_run_1"));
    }

    @Test
    void refusesTemplateWithoutLevelDat() throws IOException {
        Path container = Files.createDirectory(tempDir.resolve("worlds"));
        Files.createDirectory(container.resolve("dungeon_template"));

        assertThrows(IOException.class,
                () -> TemplateCopier.copy(container, "dungeon_template", "sdng_run_1"));
        assertFalse(Files.exists(container.resolve("sdng_run_1")));
    }

    @Test
    void deletesGeneratedInstanceButNotOrdinaryDirectories() throws IOException {
        Path container = Files.createDirectory(tempDir.resolve("worlds"));
        Path template = createTemplate(container, "dungeon_template");
        Path target = TemplateCopier.copy(container, "dungeon_template", "sdng_run_1");
        Path ordinary = Files.createDirectory(container.resolve("world"));

        GeneratedInstanceCleaner.deleteGenerated(container, target);
        assertFalse(Files.exists(target));
        assertThrows(AccessDeniedException.class, () -> GeneratedInstanceCleaner.deleteGenerated(container, ordinary));
        assertTrue(Files.isDirectory(ordinary));
        assertFalse(GeneratedInstanceCleaner.deleteGeneratedIfExists(container, target));
    }

    @Test
    void removesPartialCopyWhenTemplateContainsSymlink() throws IOException {
        Path container = Files.createDirectory(tempDir.resolve("worlds"));
        Path template = createTemplate(container, "dungeon_template");
        Path outside = Files.createFile(tempDir.resolve("outside.dat"));
        boolean created;
        try {
            Files.createSymbolicLink(template.resolve("region/link.dat"), outside);
            created = true;
        } catch (IOException | UnsupportedOperationException e) {
            created = false;
        }
        org.junit.jupiter.api.Assumptions.assumeTrue(created, "symlinks are unavailable on this test host");

        assertThrows(IOException.class,
                () -> TemplateCopier.copy(container, "dungeon_template", "sdng_partial"));
        assertFalse(Files.exists(container.resolve("sdng_partial")));
    }

    private static Path createTemplate(Path container, String name) throws IOException {
        Path template = Files.createDirectory(container.resolve(name));
        Files.writeString(template.resolve("level.dat"), "world");
        Path region = Files.createDirectory(template.resolve("region"));
        Files.writeString(region.resolve("data.dat"), "block");
        return template;
    }
}
