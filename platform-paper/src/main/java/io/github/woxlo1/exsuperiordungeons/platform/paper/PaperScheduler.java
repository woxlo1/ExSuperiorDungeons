package io.github.woxlo1.exsuperiordungeons.platform.paper;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;

import io.github.woxlo1.exsuperiordungeons.platform.scheduler.Scheduler;
import io.github.woxlo1.exsuperiordungeons.platform.scheduler.TaskHandle;

/**
 * Paper scheduler adapter. Paper has one main thread, so region and entity
 * contexts are mapped onto it; the retired check exists for the Folia adapter.
 */
public final class PaperScheduler implements Scheduler {

    private final Plugin plugin;

    public PaperScheduler(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public TaskHandle runGlobal(Runnable task) {
        return wrap(scheduler().runTask(plugin, task));
    }

    @Override
    public TaskHandle runAt(Location location, Runnable task) {
        return wrap(scheduler().runTask(plugin, task));
    }

    @Override
    public TaskHandle runFor(Entity entity, Runnable task, BooleanSupplier retired) {
        return wrap(scheduler().runTask(plugin, task));
    }

    @Override
    public TaskHandle runAsync(Runnable task) {
        return wrap(scheduler().runTaskAsynchronously(plugin, task));
    }

    @Override
    public TaskHandle runGlobalLater(Runnable task, long delayTicks) {
        return wrap(scheduler().runTaskLater(plugin, task, delayTicks));
    }

    @Override
    public TaskHandle runAtLater(Location location, Runnable task, long delayTicks) {
        return wrap(scheduler().runTaskLater(plugin, task, delayTicks));
    }

    @Override
    public TaskHandle runForLater(Entity entity, Runnable task, BooleanSupplier retired, long delayTicks) {
        return wrap(scheduler().runTaskLater(plugin, task, delayTicks));
    }

    @Override
    public TaskHandle runAsyncLater(Runnable task, long delayTicks) {
        return wrap(scheduler().runTaskLaterAsynchronously(plugin, task, delayTicks));
    }

    @Override
    public TaskHandle runGlobalRepeating(Runnable task, long delayTicks, long periodTicks) {
        return wrap(scheduler().runTaskTimer(plugin, task, delayTicks, periodTicks));
    }

    @Override
    public TaskHandle runAtRepeating(Location location, Runnable task, long delayTicks, long periodTicks) {
        return wrap(scheduler().runTaskTimer(plugin, task, delayTicks, periodTicks));
    }

    @Override
    public TaskHandle runForRepeating(Entity entity, Runnable task, BooleanSupplier retired, long delayTicks,
            long periodTicks) {
        return wrap(scheduler().runTaskTimer(plugin, task, delayTicks, periodTicks));
    }

    @Override
    public TaskHandle runAsyncRepeating(Runnable task, long delayTicks, long periodTicks) {
        return wrap(scheduler().runTaskTimerAsynchronously(plugin, task, delayTicks, periodTicks));
    }

    private static BukkitScheduler scheduler() {
        return Bukkit.getScheduler();
    }

    private static TaskHandle wrap(BukkitTask task) {
        return new BukkitTaskHandle(task);
    }

    private static final class BukkitTaskHandle implements TaskHandle {

        private final BukkitTask task;
        private final AtomicBoolean cancelled = new AtomicBoolean();

        private BukkitTaskHandle(BukkitTask task) {
            this.task = task;
        }

        @Override
        public void cancel() {
            task.cancel();
            cancelled.set(true);
        }

        @Override
        public boolean isCancelled() {
            return cancelled.get();
        }
    }
}
