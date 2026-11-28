package io.github.woxlo1.exsuperiordungeons.plugin.dungeon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import io.github.woxlo1.exsuperiordungeons.core.dungeon.ValidationCode;
import io.github.woxlo1.exsuperiordungeons.plugin.dungeon.DungeonFileLoader.LoadedDungeon;

/** Covers the file-to-parser boundary used by the admin commands. */
class DungeonFileLoaderTest {

    @TempDir
    Path tempDir;

    @Test
    void loadsAValidDungeonAndFindsItById() throws IOException {
        Path directory = Files.createDirectory(tempDir.resolve("dungeons"));
        Files.writeString(directory.resolve("test.yml"), """
                schema-version: 1
                id: test
                display-name: Test Dungeon
                template: template_world
                spawn:
                  x: 1
                  y: 2
                  z: 3
                  yaw: 0
                  pitch: 0
                """);
        DungeonFileLoader loader = new DungeonFileLoader(directory);

        assertEquals(1, loader.loadAll().size());
        assertTrue(loader.findById("test").isPresent());
        assertTrue(loader.loadFile("test").isPresent());
    }

    @Test
    void reportsMalformedYamlAsMachineReadableFinding() throws IOException {
        Path directory = Files.createDirectory(tempDir.resolve("dungeons"));
        Files.writeString(directory.resolve("broken.yml"), "schema-version: [");
        DungeonFileLoader loader = new DungeonFileLoader(directory);

        LoadedDungeon loaded = loader.loadAll().get(0);
        assertTrue(loaded.result().definition().isEmpty());
        assertTrue(loaded.result().errors().stream()
                .anyMatch(error -> error.code() == ValidationCode.INVALID_YAML));
        assertTrue(loader.loadFile("../escape.yml").isEmpty());
    }
}
