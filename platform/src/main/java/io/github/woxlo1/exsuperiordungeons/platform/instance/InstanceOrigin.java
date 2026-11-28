package io.github.woxlo1.exsuperiordungeons.platform.instance;

/** Origin of an instance in its host world. Dungeon coordinates are relative to this point. */
public record InstanceOrigin(double x, double y, double z) {

    public static final InstanceOrigin ZERO = new InstanceOrigin(0, 0, 0);
}
