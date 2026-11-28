package io.github.woxlo1.exsuperiordungeons.core.dungeon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Covers the M1 dungeon file contract, including rejection of absolute coordinates. */
class DungeonParserTest {

    @Test
    void parsesAValidRelativeDefinition() {
        DungeonParseResult result = DungeonParser.parse("dungeons/test.yml", validMap());

        assertTrue(result.definition().isPresent());
        assertTrue(result.errors().isEmpty());
        DungeonDefinition definition = result.definition().orElseThrow();
        assertEquals("test", definition.id());
        assertEquals(DungeonDefinition.CURRENT_SCHEMA_VERSION, definition.schemaVersion());
        assertEquals(1.5, definition.spawn().x());
        assertEquals(0.0, definition.spawn().y());
    }

    @Test
    void rejectsAbsoluteCoordinateMarkers() {
        Map<String, Object> root = validMap();
        @SuppressWarnings("unchecked")
        Map<String, Object> spawn = (Map<String, Object>) root.get("spawn");
        spawn.put("world", "world");

        DungeonParseResult result = DungeonParser.parse("dungeons/test.yml", root);

        assertTrue(result.definition().isEmpty());
        assertTrue(hasCode(result, ValidationCode.ABSOLUTE_COORDINATES));
        assertTrue(result.errors().stream().anyMatch(e -> "spawn.world".equals(e.keyPath())));
    }

    @Test
    void reportsMissingKeysWithFileAndKeyPath() {
        DungeonParseResult result = DungeonParser.parse("dungeons/broken.yml", new HashMap<>());

        assertTrue(result.definition().isEmpty());
        assertTrue(hasCode(result, ValidationCode.MISSING_KEY));
        assertTrue(result.errors().stream().allMatch(e -> "dungeons/broken.yml".equals(e.file())));
        assertTrue(result.errors().stream().anyMatch(e -> "schema-version".equals(e.keyPath())));
    }

    @Test
    void rejectsUnsafeIdsUnsupportedSchemasAndUnknownSpawnKeys() {
        Map<String, Object> root = validMap();
        root.put("id", "../escape");
        root.put("schema-version", 99);
        @SuppressWarnings("unchecked")
        Map<String, Object> spawn = (Map<String, Object>) root.get("spawn");
        spawn.put("dimension", "nether");

        DungeonParseResult result = DungeonParser.parse("dungeons/test.yml", root);

        assertFalse(result.definition().isPresent());
        assertTrue(hasCode(result, ValidationCode.INVALID_ID));
        assertTrue(hasCode(result, ValidationCode.UNSUPPORTED_SCHEMA));
        assertTrue(hasCode(result, ValidationCode.UNKNOWN_KEY));
    }

    private static boolean hasCode(DungeonParseResult result, ValidationCode code) {
        List<ValidationError> errors = result.errors();
        return errors.stream().anyMatch(e -> e.code() == code);
    }

    private static Map<String, Object> validMap() {
        Map<String, Object> root = new HashMap<>();
        root.put("schema-version", 1);
        root.put("id", "test");
        root.put("display-name", "Test Dungeon");
        root.put("template", "test_template");
        Map<String, Object> spawn = new HashMap<>();
        spawn.put("x", 1.5);
        spawn.put("y", 0);
        spawn.put("z", -2.25);
        spawn.put("yaw", 90f);
        spawn.put("pitch", 0f);
        root.put("spawn", spawn);
        return root;
    }
}
