package io.github.woxlo1.exsuperiordungeons.platform.instance;

import io.github.woxlo1.exsuperiordungeons.core.dungeon.RelativeSpawn;

/** Inclusive relative bounds of one instance. Paper uses a dedicated world; Folia will use a slot. */
public record InstanceBounds(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {

    public InstanceBounds {
        if (minX > maxX || minY > maxY || minZ > maxZ) {
            throw new IllegalArgumentException("Instance bounds must be ordered");
        }
    }

    /** Returns whether a relative spawn lies inside these bounds. */
    public boolean contains(RelativeSpawn spawn) {
        return spawn.x() >= minX && spawn.x() <= maxX
                && spawn.y() >= minY && spawn.y() <= maxY
                && spawn.z() >= minZ && spawn.z() <= maxZ;
    }
}
