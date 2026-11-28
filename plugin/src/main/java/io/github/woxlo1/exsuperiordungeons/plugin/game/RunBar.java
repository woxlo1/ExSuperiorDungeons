package io.github.woxlo1.exsuperiordungeons.plugin.game;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import org.bukkit.entity.Player;

import io.github.woxlo1.exsuperiordungeons.core.i18n.MessageKeys;
import io.github.woxlo1.exsuperiordungeons.core.i18n.MessageService;
import io.github.woxlo1.exsuperiordungeons.core.run.DungeonRun;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

/** Localized Adventure boss bar for one player's run timer. */
final class RunBar {

    private final UUID playerId;
    private final Audience audience;
    private final MessageService messages;
    private final String locale;
    private final String dungeonName;
    private final BossBar bar;

    RunBar(Player player, String locale, MessageService messages, String dungeonName, DungeonRun run) {
        this.playerId = player.getUniqueId();
        this.audience = player;
        this.messages = messages;
        this.locale = locale;
        this.dungeonName = dungeonName;
        Instant now = Instant.now();
        this.bar = BossBar.bossBar(render(run, now), run.progress(now),
                BossBar.Color.BLUE, BossBar.Overlay.NOTCHED_10);
    }

    /** Returns the player this bar belongs to. */
    UUID playerId() {
        return playerId;
    }

    /** Displays the bar to its player. */
    void show() {
        audience.showBossBar(bar);
    }

    /** Removes the bar from its player. */
    void hide() {
        audience.hideBossBar(bar);
    }

    /** Refreshes the localized title and remaining-time progress. */
    void update(DungeonRun run, Instant now) {
        bar.name(render(run, now));
        bar.progress(run.progress(now));
    }

    private Component render(DungeonRun run, Instant now) {
        return messages.render(MessageKeys.RUN_BOSSBAR, locale,
                Placeholder.unparsed("dungeon", dungeonName),
                Placeholder.unparsed("remaining", formatRemaining(run.remaining(now))));
    }

    /** Formats a remaining duration as {@code mm:ss}. */
    static String formatRemaining(Duration remaining) {
        long seconds = Math.max(0L, remaining.getSeconds());
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60L, seconds % 60L);
    }
}
