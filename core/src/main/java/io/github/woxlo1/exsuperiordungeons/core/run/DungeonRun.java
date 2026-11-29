package io.github.woxlo1.exsuperiordungeons.core.run;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import io.github.woxlo1.exsuperiordungeons.core.dungeon.RunLimits;

/**
 * Thread-safe owner of one run's state. Every state transition goes through
 * {@link RunStateMachine}; no listener or task mutates run state directly.
 */
public final class DungeonRun {

    /** Host-resolved instance reference. Core never holds a Bukkit world. */
    public record InstanceRef(String id, String worldName) {
        public InstanceRef {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(worldName, "worldName");
        }
    }

    private final Object lock = new Object();
    private final RunStateMachine states = new RunStateMachine();
    private final String dungeonId;
    private final String partyCode;
    private final int initialLives;
    private final Duration timeLimit;
    private final Map<UUID, Instant> disconnected = new HashMap<>();
    private int lives;
    private Instant startedAt;
    private InstanceRef instance;

    public DungeonRun(String dungeonId, String partyCode, RunLimits limits) {
        if (dungeonId == null || dungeonId.isBlank()) {
            throw new IllegalArgumentException("Missing dungeon id");
        }
        if (partyCode == null || partyCode.isBlank()) {
            throw new IllegalArgumentException("Missing party code");
        }
        if (limits == null) {
            throw new IllegalArgumentException("Missing run limits");
        }
        this.dungeonId = dungeonId;
        this.partyCode = partyCode;
        this.initialLives = limits.lives();
        this.timeLimit = limits.timeLimit();
        this.lives = initialLives;
    }

    /** Returns the current state from the authoritative state machine. */
    public RunState state() {
        return states.current();
    }

    public String dungeonId() {
        return dungeonId;
    }

    public String partyCode() {
        return partyCode;
    }

    public int lives() {
        synchronized (lock) {
            return lives;
        }
    }

    public Duration timeLimit() {
        return timeLimit;
    }

    public Optional<InstanceRef> instance() {
        synchronized (lock) {
            return Optional.ofNullable(instance);
        }
    }

    /** Records the instance created for this run. */
    public void setInstance(InstanceRef value) {
        Objects.requireNonNull(value, "instance");
        synchronized (lock) {
            instance = value;
        }
    }

    /** Starts the run. The party's ready check is passed in by the host. */
    public void start(Instant now, boolean partyReady) {
        Objects.requireNonNull(now, "now");
        synchronized (lock) {
            if (!partyReady) {
                throw new IllegalStateException("Party is not ready");
            }
            states.transitionTo(RunState.STARTING);
            startedAt = now;
            states.transitionTo(RunState.RUNNING);
        }
    }

    /** Returns the remaining time, clamped to zero after the deadline. */
    public Duration remaining(Instant now) {
        Objects.requireNonNull(now, "now");
        synchronized (lock) {
            if (states.current() != RunState.RUNNING || startedAt == null) {
                return Duration.ZERO;
            }
            Duration elapsed = Duration.between(startedAt, now);
            if (elapsed.isNegative()) {
                return timeLimit;
            }
            Duration remaining = timeLimit.minus(elapsed);
            return remaining.isNegative() ? Duration.ZERO : remaining;
        }
    }

    /** Returns boss-bar progress in the range 0..1. */
    public float progress(Instant now) {
        double totalSeconds = seconds(timeLimit);
        if (totalSeconds <= 0d) {
            return 0f;
        }
        double progress = seconds(remaining(now)) / totalSeconds;
        return (float) Math.max(0d, Math.min(1d, progress));
    }

    private static double seconds(Duration duration) {
        return duration.getSeconds() + duration.getNano() / 1_000_000_000d;
    }

    /** Removes team lives and moves to FAILED when none remain. */
    public boolean loseLives(int amount) {
        if (amount < 1) {
            throw new IllegalArgumentException("Life loss must be positive");
        }
        synchronized (lock) {
            if (states.current() != RunState.RUNNING) {
                return false;
            }
            lives = Math.max(0, lives - amount);
            return lives == 0 && states.tryTransitionTo(RunState.FAILED);
        }
    }

    /** Completes the run from RUNNING. */
    public boolean complete() {
        synchronized (lock) {
            return states.tryTransitionTo(RunState.COMPLETED);
        }
    }

    /** Fails the run from STARTING or RUNNING. */
    public boolean fail() {
        synchronized (lock) {
            return states.tryTransitionTo(RunState.FAILED);
        }
    }

    /** Fails the run if the time limit has elapsed. */
    public boolean expireTimeout(Instant now) {
        Objects.requireNonNull(now, "now");
        synchronized (lock) {
            if (states.current() != RunState.RUNNING || !remaining(now).isZero()) {
                return false;
            }
            return states.tryTransitionTo(RunState.FAILED);
        }
    }

    /** Records a disconnection during STARTING or RUNNING. */
    public boolean disconnect(UUID playerId, Instant now) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(now, "now");
        synchronized (lock) {
            RunState state = states.current();
            if (state != RunState.STARTING && state != RunState.RUNNING) {
                return false;
            }
            disconnected.putIfAbsent(playerId, now);
            return true;
        }
    }

    /** Clears a reconnecting player's disconnection record. */
    public boolean reconnect(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        synchronized (lock) {
            return disconnected.remove(playerId) != null;
        }
    }

    /** Returns and forgets players whose reconnect grace period has elapsed. */
    public List<UUID> expiredDisconnections(Instant now, Duration grace) {
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(grace, "grace");
        List<UUID> expired = new ArrayList<>();
        synchronized (lock) {
            Iterator<Map.Entry<UUID, Instant>> iterator = disconnected.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<UUID, Instant> entry = iterator.next();
                if (!Duration.between(entry.getValue(), now).minus(grace).isNegative()) {
                    expired.add(entry.getKey());
                    iterator.remove();
                }
            }
        }
        return List.copyOf(expired);
    }

    /** Begins CLEANUP from any non-closed state so teardown always runs. */
    public boolean beginCleanup() {
        synchronized (lock) {
            return states.tryTransitionTo(RunState.CLEANUP);
        }
    }

    /** Finishes CLEANUP. */
    public boolean finishCleanup() {
        synchronized (lock) {
            return states.tryTransitionTo(RunState.CLOSED);
        }
    }
}
