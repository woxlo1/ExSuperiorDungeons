package io.github.woxlo1.exsuperiordungeons.platform.world;

import java.util.concurrent.CompletableFuture;

import org.bukkit.Location;
import org.bukkit.entity.Player;

/** Async teleport boundary so callers never use blocking teleports on a server thread. */
public interface TeleportGateway {

    /** Teleports a player and completes with whether the teleport succeeded. */
    CompletableFuture<Boolean> teleport(Player player, Location destination);
}
