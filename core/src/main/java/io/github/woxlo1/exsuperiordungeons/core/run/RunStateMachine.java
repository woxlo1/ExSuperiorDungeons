package io.github.woxlo1.exsuperiordungeons.core.run;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Set;

/**
 * Thread-safe owner of a single run's state. All mutations go through
 * {@link #transitionTo(RunState)} so the allowed-transition table is authoritative.
 */
public final class RunStateMachine {

    private static final EnumMap<RunState, EnumSet<RunState>> ALLOWED = buildTable();

    private final Object lock = new Object();
    private RunState state = RunState.OPEN;

    private static EnumMap<RunState, EnumSet<RunState>> buildTable() {
        EnumMap<RunState, EnumSet<RunState>> table = new EnumMap<>(RunState.class);
        for (RunState state : RunState.values()) {
            table.put(state, EnumSet.noneOf(RunState.class));
        }
        table.get(RunState.OPEN).add(RunState.STARTING);
        table.get(RunState.OPEN).add(RunState.CLEANUP);
        table.get(RunState.OPEN).add(RunState.CLOSED);
        table.get(RunState.STARTING).add(RunState.RUNNING);
        table.get(RunState.STARTING).add(RunState.FAILED);
        table.get(RunState.STARTING).add(RunState.CLEANUP);
        table.get(RunState.RUNNING).add(RunState.COMPLETED);
        table.get(RunState.RUNNING).add(RunState.FAILED);
        table.get(RunState.RUNNING).add(RunState.CLEANUP);
        table.get(RunState.COMPLETED).add(RunState.CLEANUP);
        table.get(RunState.FAILED).add(RunState.CLEANUP);
        table.get(RunState.CLEANUP).add(RunState.CLOSED);
        return table;
    }

    /** Returns the current state. */
    public RunState current() {
        synchronized (lock) {
            return state;
        }
    }

    /** Returns an immutable snapshot of the targets allowed from the current state. */
    public Set<RunState> allowedTargets() {
        synchronized (lock) {
            return Collections.unmodifiableSet(EnumSet.copyOf(ALLOWED.get(state)));
        }
    }

    /** Returns whether the transition is allowed from the current state. */
    public boolean canTransitionTo(RunState target) {
        synchronized (lock) {
            return ALLOWED.get(state).contains(target);
        }
    }

    /**
     * Atomically applies a transition.
     *
     * @throws IllegalStateException if the transition is not allowed
     */
    public void transitionTo(RunState target) {
        synchronized (lock) {
            if (!ALLOWED.get(state).contains(target)) {
                throw new IllegalStateException("Illegal run transition: " + state + " -> " + target);
            }
            state = target;
        }
    }

    /** Atomically attempts a transition, returning false instead of throwing on rejection. */
    public boolean tryTransitionTo(RunState target) {
        synchronized (lock) {
            if (!ALLOWED.get(state).contains(target)) {
                return false;
            }
            state = target;
            return true;
        }
    }
}
