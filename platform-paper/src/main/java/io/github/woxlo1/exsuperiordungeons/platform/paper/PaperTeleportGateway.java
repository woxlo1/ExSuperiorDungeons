package io.github.woxlo1.exsuperiordungeons.platform.paper;

import java.util.concurrent.CompletableFuture;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import io.github.woxlo1.exsuperiordungeons.platform.world.TeleportGateway;

/** Uses Paper's async teleport so callers never block the global thread on chunk loading. */
public final class PaperTeleportGateway implements TeleportGateway {

    @Override
    public CompletableFuture<Boolean> teleport(Player player, Location destination) {
        if (player == null || destination == null) {
            return CompletableFuture.completedFuture(false);
        }
        return player.teleportAsync(destination);
    }
}
