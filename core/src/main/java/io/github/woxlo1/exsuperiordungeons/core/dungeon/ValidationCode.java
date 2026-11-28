package io.github.woxlo1.exsuperiordungeons.core.dungeon;

/** Machine-readable validation findings. The host maps these keys to catalog messages. */
public enum ValidationCode {
    MISSING_KEY,
    EMPTY_VALUE,
    INVALID_ID,
    INVALID_TEMPLATE,
    UNSUPPORTED_SCHEMA,
    ABSOLUTE_COORDINATES,
    INVALID_NUMBER,
    INVALID_YAML,
    INVALID_PARTY_LIMITS,
    INVALID_RUN_LIMITS,
    UNKNOWN_KEY
}
