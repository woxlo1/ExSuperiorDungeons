package io.github.woxlo1.exsuperiordungeons.core.safety;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Covers the deletion gate that protects server worlds. */
class PathSafetyTest {

    @TempDir
    Path tempDir;

    @Test
    void acceptsOnlyPrefixedDirectChildren() throws IOException {
        Path container = Files.createDirectory(tempDir.resolve("worlds"));
        Path instance = Files.createDirectory(container.resolve("sdng_run_1"));

        assertTrue(PathSafety.isDeletableInstance(container, instance));
        assertFalse(PathSafety.isDeletableInstance(container, Files.createDirectory(container.resolve("world"))));
    }

    @Test
    void rejectsTraversalAndMissingDirectories() throws IOException {
        Path container = Files.createDirectory(tempDir.resolve("worlds"));
        Files.createDirectory(tempDir.resolve("sdng_outside"));

        assertFalse(PathSafety.isDeletableInstance(container, container.resolve("../sdng_outside")));
        assertFalse(PathSafety.isDeletableInstance(container, container.resolve("sdng_missing")));
    }

    @Test
    void rejectsSymlinkedCandidatesWhenSupported() throws IOException {
        Path container = Files.createDirectory(tempDir.resolve("worlds"));
        Path outside = Files.createDirectory(tempDir.resolve("outside"));
        Path link = container.resolve("sdng_link");
        boolean created;
        try {
            Files.createSymbolicLink(link, outside);
            created = true;
        } catch (IOException | UnsupportedOperationException e) {
            created = false;
        }
        assumeTrue(created, "symlinks are unavailable on this test host");

        assertFalse(PathSafety.isDeletableInstance(container, link));
    }

    @Test
    void validatesUserProvidedSegments() {
        assertTrue(PathSafety.isSafeSegment("example_dungeon-1"));
        assertFalse(PathSafety.isSafeSegment("../escape"));
        assertFalse(PathSafety.isSafeSegment("sdng/escape"));
        assertFalse(PathSafety.isSafeSegment(""));
        assertFalse(PathSafety.isInstanceName("sdng_"));
        assertTrue(PathSafety.isInstanceName("sdng_run_1"));
    }
}
