package io.github.woxlo1.exsuperiordungeons.core.dungeon;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** Result of parsing one dungeon file. A definition exists only when there are no errors. */
public record DungeonParseResult(Optional<DungeonDefinition> definition, List<ValidationError> errors) {

    public DungeonParseResult {
        definition = Optional.ofNullable(definition.orElse(null));
        errors = Collections.unmodifiableList(List.copyOf(errors));
    }

    public static DungeonParseResult failure(List<ValidationError> errors) {
        return new DungeonParseResult(Optional.empty(), errors);
    }

    public static DungeonParseResult success(DungeonDefinition definition) {
        return new DungeonParseResult(Optional.of(definition), List.of());
    }
}
