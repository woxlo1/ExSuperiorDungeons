package io.github.woxlo1.exsuperiordungeons.platform.instance;

import java.util.Objects;

/**
 * Opaque handle returned by an instance provider. {@code worldName} is a reference resolved by the
 * host; several handles may name the same world on Folia, so callers must never assume one world
 * per instance.
 */
public record InstanceHandle(String id, String worldName, InstanceOrigin origin, InstanceBounds bounds) {

    public InstanceHandle {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(worldName, "worldName");
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(bounds, "bounds");
    }
}
