package io.github.woxlo1.exsuperiordungeons.plugin.listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import io.github.woxlo1.exsuperiordungeons.plugin.game.GameService;

/** Connects Bukkit lifecycle events to the run lifecycle without owning state. */
public final class GameListener implements Listener {

    private final GameService game;

    public GameListener(GameService game) {
        this.game = game;
    }

    /** Records a disconnect so the reconnect grace can start. */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        game.onQuit(event.getPlayer());
    }

    /** Reconnects a player inside the grace period or returns an expired player. */
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        game.onJoin(event.getPlayer());
    }

    /** Spends one team life when a run member dies. */
    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        game.onDeath(event.getEntity());
    }

    /** Sends a surviving member back to the instance, or a failed run member home. */
    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        game.onRespawn(event.getPlayer(), event);
    }
}
