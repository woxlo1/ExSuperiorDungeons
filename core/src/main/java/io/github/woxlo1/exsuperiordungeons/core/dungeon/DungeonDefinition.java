package io.github.woxlo1.exsuperiordungeons.core.dungeon;

/** Immutable dungeon definition parsed from a versioned dungeon file. */
public record DungeonDefinition(
        int schemaVersion,
        String id,
        String displayName,
        String template,
        RelativeSpawn spawn,
        PartyLimits party,
        RunLimits run) {

    public static final int CURRENT_SCHEMA_VERSION = 1;
}
