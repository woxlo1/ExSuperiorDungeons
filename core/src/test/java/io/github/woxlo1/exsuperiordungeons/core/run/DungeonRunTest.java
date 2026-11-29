package io.github.woxlo1.exsuperiordungeons.core.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.github.woxlo1.exsuperiordungeons.core.dungeon.RunLimits;

/** Covers the run object's lives, timer, disconnect grace and cleanup guarantees. */
class DungeonRunTest {

    private static final Instant START = Instant.parse("2026-11-28T00:00:00Z");

    @Test
    void startRequiresReadyAndGoesThroughTheStateMachine() {
        DungeonRun run = run(3, Duration.ofSeconds(10));

        assertThrows(IllegalStateException.class, () -> run.start(START, false));
        assertEquals(RunState.OPEN, run.state());
        assertEquals(Duration.ZERO, run.remaining(START));

        run.start(START, true);
        assertEquals(RunState.RUNNING, run.state());
        assertThrows(IllegalStateException.class, () -> run.start(START, true));
    }

    @Test
    void livesMoveToFailedAndCleanupAlwaysFinishesClosed() {
        DungeonRun run = run(3, Duration.ofSeconds(10));
        run.start(START, true);

        assertFalse(run.loseLives(2));
        assertEquals(1, run.lives());
        assertTrue(run.loseLives(1));
        assertEquals(RunState.FAILED, run.state());
        assertFalse(run.complete());

        assertTrue(run.beginCleanup());
        assertTrue(run.finishCleanup());
        assertEquals(RunState.CLOSED, run.state());
        assertFalse(run.beginCleanup());
    }

    @Test
    void timerExpiresAtDeadlineAndProgressIsClamped() {
        DungeonRun run = run(3, Duration.ofSeconds(2));
        run.start(START, true);

        assertEquals(Duration.ofSeconds(2), run.remaining(START));
        assertEquals(1f, run.progress(START));
        assertFalse(run.expireTimeout(START.plusSeconds(1)));
        assertEquals(Duration.ofSeconds(1), run.remaining(START.plusSeconds(1)));
        assertEquals(0.5f, run.progress(START.plusSeconds(1)));

        assertTrue(run.expireTimeout(START.plusSeconds(2)));
        assertEquals(Duration.ZERO, run.remaining(START.plusSeconds(5)));
        assertEquals(0f, run.progress(START.plusSeconds(5)));
        assertEquals(RunState.FAILED, run.state());
    }

    @Test
    void progressDoesNotOverflowForVeryLargeTimeLimits() {
        DungeonRun run = run(1, Duration.ofSeconds(Long.MAX_VALUE));
        run.start(START, true);

        assertEquals(1f, run.progress(START), 0.0001f);
    }

    @Test
    void reconnectCancelsGraceAndExpiredPlayersAreReturnedOnce() {
        DungeonRun run = run(3, Duration.ofSeconds(60));
        run.start(START, true);
        UUID player = UUID.randomUUID();

        assertTrue(run.disconnect(player, START));
        assertTrue(run.reconnect(player));
        assertTrue(run.expiredDisconnections(START.plusSeconds(30), Duration.ofSeconds(5)).isEmpty());

        assertTrue(run.disconnect(player, START.plusSeconds(30)));
        assertEquals(List.of(player),
                run.expiredDisconnections(START.plusSeconds(36), Duration.ofSeconds(5)));
        assertTrue(run.expiredDisconnections(START.plusSeconds(36), Duration.ofSeconds(5)).isEmpty());
    }

    @Test
    void cleanupCanStartFromOpenWhenCreationFails() {
        DungeonRun run = run(3, Duration.ofSeconds(10));

        assertTrue(run.beginCleanup());
        assertEquals(RunState.CLEANUP, run.state());
        assertTrue(run.finishCleanup());
        assertEquals(RunState.CLOSED, run.state());
    }

    @Test
    void instanceReferenceIsStoredWithoutBukkitTypes() {
        DungeonRun run = run(3, Duration.ofSeconds(10));
        DungeonRun.InstanceRef reference = new DungeonRun.InstanceRef("sdng_example_1", "sdng_example_1");

        run.setInstance(reference);
        assertTrue(run.instance().isPresent());
        assertEquals(reference, run.instance().orElseThrow());
    }

    private static DungeonRun run(int lives, Duration limit) {
        return new DungeonRun("example", "ABC234", new RunLimits(lives, limit));
    }
}
