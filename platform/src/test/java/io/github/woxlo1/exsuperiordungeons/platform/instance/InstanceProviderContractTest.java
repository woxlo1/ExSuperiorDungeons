package io.github.woxlo1.exsuperiordungeons.platform.instance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import io.github.woxlo1.exsuperiordungeons.core.dungeon.DungeonDefinition;
import io.github.woxlo1.exsuperiordungeons.core.dungeon.PartyLimits;
import io.github.woxlo1.exsuperiordungeons.core.dungeon.RelativeSpawn;
import io.github.woxlo1.exsuperiordungeons.core.dungeon.RunLimits;

/**
 * Server-free contract skeleton. These tests validate the provider contract
 * with an in-memory implementation; they do not exercise Paper world creation.
 */
class InstanceProviderContractTest {

    private static final InstanceBounds BOUNDS = new InstanceBounds(-64, -64, -64, 64, 320, 64);

    @Test
    void createReturnsDistinctHandlesThatCarryRelativeCoordinates() {
        InMemoryInstanceProvider provider = new InMemoryInstanceProvider();
        DungeonDefinition definition = definition();

        InstanceHandle first = done(provider.create(definition));
        InstanceHandle second = done(provider.create(definition));

        assertFalse(first.id().equals(second.id()));
        assertEquals("shared_world", first.worldName());
        assertEquals(InstanceOrigin.ZERO, first.origin());
        assertEquals(BOUNDS, first.bounds());
    }

    @Test
    void teardownIsSafeToRepeatAndSweepIsCallable() {
        InMemoryInstanceProvider provider = new InMemoryInstanceProvider();
        InstanceHandle handle = done(provider.create(definition()));

        done(provider.teardown(handle));
        done(provider.teardown(handle));
        provider.sweep();

        assertEquals(1, provider.tornDownCount());
        assertTrue(provider.swept);
    }

    @Test
    void boundsUseRelativeCoordinatesOnly() {
        assertTrue(BOUNDS.contains(new RelativeSpawn(0, 0, 0, 0, 0)));
        assertFalse(BOUNDS.contains(new RelativeSpawn(65, 0, 0, 0, 0)));
        assertFalse(BOUNDS.contains(new RelativeSpawn(0, 321, 0, 0, 0)));
    }

    private static DungeonDefinition definition() {
        return new DungeonDefinition(1, "test", "Test Dungeon", "test_template",
                new RelativeSpawn(1, 2, 3, 0, 0), PartyLimits.unlimited(), RunLimits.defaults());
    }

    private static <T> T done(CompletableFuture<T> future) {
        return assertTimeoutPreemptively(Duration.ofSeconds(1), future::join);
    }

    private static final class InMemoryInstanceProvider implements InstanceProvider {

        private final AtomicInteger sequence = new AtomicInteger();
        private final Set<String> tornDown = ConcurrentHashMap.newKeySet();
        private boolean swept;

        @Override
        public CompletableFuture<InstanceHandle> create(DungeonDefinition definition) {
            String id = "instance-" + sequence.incrementAndGet();
            return CompletableFuture.completedFuture(
                    new InstanceHandle(id, "shared_world", InstanceOrigin.ZERO, BOUNDS));
        }

        @Override
        public CompletableFuture<Void> teardown(InstanceHandle handle) {
            tornDown.add(handle.id());
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public void sweep() {
            swept = true;
        }

        private int tornDownCount() {
            return tornDown.size();
        }
    }
}
