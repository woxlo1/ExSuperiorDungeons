package io.github.woxlo1.exsuperiordungeons.platform.instance;

import java.util.concurrent.CompletableFuture;

import io.github.woxlo1.exsuperiordungeons.core.dungeon.DungeonDefinition;

/** Creates and removes instances. Implementations decide how an instance is represented. */
public interface InstanceProvider {

    /** Creates an instance for one immutable definition. Never performs file I/O on a server thread. */
    CompletableFuture<InstanceHandle> create(DungeonDefinition definition);

    /** Removes an instance. Implementations must make repeated calls safe. */
    CompletableFuture<Void> teardown(InstanceHandle handle);

    /** Removes leftovers from a previous run. Implementations schedule their own I/O. */
    void sweep();
}
