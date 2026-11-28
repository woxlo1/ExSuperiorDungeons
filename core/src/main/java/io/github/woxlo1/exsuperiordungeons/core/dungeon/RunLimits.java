package io.github.woxlo1.exsuperiordungeons.core.dungeon;

import java.time.Duration;

/** Optional per-dungeon run limits. Missing values use generous built-in defaults. */
public record RunLimits(int lives, Duration timeLimit) {

    public static final int DEFAULT_LIVES = 3;
    public static final Duration DEFAULT_TIME_LIMIT = Duration.ofMinutes(10);

    public RunLimits {
        if (lives < 1) {
            throw new IllegalArgumentException("lives must be at least 1");
        }
        if (timeLimit == null || timeLimit.isZero() || timeLimit.isNegative()) {
            throw new IllegalArgumentException("timeLimit must be positive");
        }
    }

    /** Returns the defaults used by dungeon files without a run section. */
    public static RunLimits defaults() {
        return new RunLimits(DEFAULT_LIVES, DEFAULT_TIME_LIMIT);
    }
}
