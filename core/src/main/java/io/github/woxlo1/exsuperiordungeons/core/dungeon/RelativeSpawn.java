package io.github.woxlo1.exsuperiordungeons.core.dungeon;

/** A spawn position relative to the instance origin. Absolute coordinates are never stored here. */
public record RelativeSpawn(double x, double y, double z, float yaw, float pitch) {

    public RelativeSpawn {
        if (!isFinite(x) || !isFinite(y) || !isFinite(z) || !isFinite(yaw) || !isFinite(pitch)) {
            throw new IllegalArgumentException("Relative spawn coordinates must be finite");
        }
    }

    private static boolean isFinite(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value);
    }
}
