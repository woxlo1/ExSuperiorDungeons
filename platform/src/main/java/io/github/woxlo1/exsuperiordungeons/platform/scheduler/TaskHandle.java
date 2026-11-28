package io.github.woxlo1.exsuperiordungeons.platform.scheduler;

/** Cancellable handle returned by every scheduler method. */
public interface TaskHandle {

    /** Cancels the scheduled task if it has not run yet. */
    void cancel();

    /** Returns whether cancellation was requested. */
    boolean isCancelled();
}
