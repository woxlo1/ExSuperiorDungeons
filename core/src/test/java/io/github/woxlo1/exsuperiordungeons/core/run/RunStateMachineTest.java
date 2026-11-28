package io.github.woxlo1.exsuperiordungeons.core.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class RunStateMachineTest {

    @Test
    void startsOpen() {
        assertEquals(RunState.OPEN, new RunStateMachine().current());
    }

    @Test
    void acceptsEveryAllowedTransition() {
        for (RunState from : RunState.values()) {
            for (RunState to : allowed(from)) {
                RunStateMachine machine = at(from);
                assertTrue(machine.canTransitionTo(to), from + " -> " + to);
                assertTrue(machine.tryTransitionTo(to), from + " -> " + to);
                assertEquals(to, machine.current());
            }
        }
    }

    @Test
    void rejectsEveryForbiddenTransition() {
        for (RunState from : RunState.values()) {
            for (RunState to : RunState.values()) {
                if (allowed(from).contains(to)) {
                    continue;
                }
                RunStateMachine machine = at(from);
                assertFalse(machine.canTransitionTo(to), from + " -> " + to);
                assertFalse(machine.tryTransitionTo(to), from + " -> " + to);
                assertThrows(IllegalStateException.class, () -> machine.transitionTo(to));
                assertEquals(from, machine.current());
            }
        }
    }

    @Test
    void allowedTargetsIsAnImmutableSnapshot() {
        RunStateMachine machine = new RunStateMachine();
        EnumSet<RunState> snapshot = EnumSet.copyOf(machine.allowedTargets());
        machine.transitionTo(RunState.STARTING);
        assertEquals(EnumSet.of(RunState.STARTING, RunState.CLEANUP, RunState.CLOSED), snapshot);
        assertEquals(EnumSet.of(RunState.RUNNING, RunState.FAILED, RunState.CLEANUP),
                EnumSet.copyOf(machine.allowedTargets()));
        assertThrows(UnsupportedOperationException.class, () -> machine.allowedTargets().add(RunState.OPEN));
    }

    @Test
    void concurrentTransitionsHaveOneWinner() throws InterruptedException {
        for (int attempt = 0; attempt < 50; attempt++) {
            RunStateMachine machine = new RunStateMachine();
            CountDownLatch start = new CountDownLatch(1);
            CountDownLatch done = new CountDownLatch(2);
            AtomicInteger winners = new AtomicInteger();
            Runnable task = () -> {
                try {
                    start.await();
                    if (machine.tryTransitionTo(RunState.STARTING)) {
                        winners.incrementAndGet();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            };
            Thread one = new Thread(task);
            Thread two = new Thread(task);
            one.start();
            two.start();
            start.countDown();
            assertTrue(done.await(5, TimeUnit.SECONDS));
            one.join();
            two.join();
            assertEquals(1, winners.get());
            assertEquals(RunState.STARTING, machine.current());
        }
    }

    private static RunStateMachine at(RunState target) {
        RunStateMachine machine = new RunStateMachine();
        switch (target) {
            case OPEN:
                break;
            case STARTING:
                machine.transitionTo(RunState.STARTING);
                break;
            case RUNNING:
                machine.transitionTo(RunState.STARTING);
                machine.transitionTo(RunState.RUNNING);
                break;
            case COMPLETED:
                machine.transitionTo(RunState.STARTING);
                machine.transitionTo(RunState.RUNNING);
                machine.transitionTo(RunState.COMPLETED);
                break;
            case FAILED:
                machine.transitionTo(RunState.STARTING);
                machine.transitionTo(RunState.RUNNING);
                machine.transitionTo(RunState.FAILED);
                break;
            case CLEANUP:
                machine.transitionTo(RunState.STARTING);
                machine.transitionTo(RunState.RUNNING);
                machine.transitionTo(RunState.CLEANUP);
                break;
            case CLOSED:
                machine.transitionTo(RunState.CLOSED);
                break;
            default:
                throw new IllegalArgumentException(target.name());
        }
        assertEquals(target, machine.current());
        return machine;
    }

    private static List<RunState> allowed(RunState from) {
        List<RunState> result = new ArrayList<>();
        switch (from) {
            case OPEN:
                result.add(RunState.STARTING);
                result.add(RunState.CLEANUP);
                result.add(RunState.CLOSED);
                break;
            case STARTING:
                result.add(RunState.RUNNING);
                result.add(RunState.FAILED);
                result.add(RunState.CLEANUP);
                break;
            case RUNNING:
                result.add(RunState.COMPLETED);
                result.add(RunState.FAILED);
                result.add(RunState.CLEANUP);
                break;
            case COMPLETED:
            case FAILED:
                result.add(RunState.CLEANUP);
                break;
            case CLEANUP:
                result.add(RunState.CLOSED);
                break;
            case CLOSED:
                break;
            default:
                throw new IllegalArgumentException(from.name());
        }
        return result;
    }
}
