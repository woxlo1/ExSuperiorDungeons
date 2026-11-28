package io.github.woxlo1.exsuperiordungeons.core.run;

/**
 * The lifecycle states of a dungeon run. This enum is the single source of truth
 * for run transitions; no other class may decide which transitions are legal.
 */
public enum RunState {
    OPEN,
    STARTING,
    RUNNING,
    COMPLETED,
    FAILED,
    CLEANUP,
    CLOSED
}
