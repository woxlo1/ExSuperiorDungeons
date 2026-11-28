package io.github.woxlo1.exsuperiordungeons.platform.scheduler;

import java.util.function.BooleanSupplier;

import org.bukkit.Location;
import org.bukkit.entity.Entity;

/**
 * Platform-independent scheduler with four execution contexts. Implementations
 * own every Bukkit/Folia scheduler call; callers never touch those APIs.
 */
public interface Scheduler {

    TaskHandle runGlobal(Runnable task);

    TaskHandle runAt(Location location, Runnable task);

    TaskHandle runFor(Entity entity, Runnable task, BooleanSupplier retired);

    TaskHandle runAsync(Runnable task);

    TaskHandle runGlobalLater(Runnable task, long delayTicks);

    TaskHandle runAtLater(Location location, Runnable task, long delayTicks);

    TaskHandle runForLater(Entity entity, Runnable task, BooleanSupplier retired, long delayTicks);

    TaskHandle runAsyncLater(Runnable task, long delayTicks);

    TaskHandle runGlobalRepeating(Runnable task, long delayTicks, long periodTicks);

    TaskHandle runAtRepeating(Location location, Runnable task, long delayTicks, long periodTicks);

    TaskHandle runForRepeating(Entity entity, Runnable task, BooleanSupplier retired, long delayTicks,
            long periodTicks);

    TaskHandle runAsyncRepeating(Runnable task, long delayTicks, long periodTicks);
}
