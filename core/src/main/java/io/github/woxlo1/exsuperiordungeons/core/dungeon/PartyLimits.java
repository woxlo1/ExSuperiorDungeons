package io.github.woxlo1.exsuperiordungeons.core.dungeon;

/** Optional per-dungeon party size bounds. Missing values default to one and unlimited. */
public record PartyLimits(int minSize, int maxSize) {

    public static final int UNLIMITED = Integer.MAX_VALUE;

    public PartyLimits {
        if (minSize < 1) {
            throw new IllegalArgumentException("minSize must be at least 1");
        }
        if (maxSize < minSize) {
            throw new IllegalArgumentException("maxSize must be at least minSize");
        }
    }

    /** Returns the default bounds used by dungeon files without a party section. */
    public static PartyLimits unlimited() {
        return new PartyLimits(1, UNLIMITED);
    }

    /** Returns whether a party of the given size is within these bounds. */
    public boolean accepts(int size) {
        return size >= minSize && size <= maxSize;
    }
}
