package io.github.woxlo1.exsuperiordungeons.plugin.command;

import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.bukkit.command.CommandSender;

import io.github.woxlo1.exsuperiordungeons.core.i18n.MessageKeys;
import io.github.woxlo1.exsuperiordungeons.plugin.game.GameService;

/** Routes the M2 player commands to {@link GameService}. */
public final class GameCommandHandler {

    private static final Set<String> SUBCOMMANDS = Set.of(
            "open", "join", "leave", "ready", "start", "exit", "party");

    private final GameService game;

    public GameCommandHandler(GameService game) {
        this.game = game;
    }

    /** Returns whether this handler owns the given root subcommand. */
    public boolean handles(String subcommand) {
        return subcommand != null && SUBCOMMANDS.contains(subcommand.toLowerCase(Locale.ROOT));
    }

    /** Returns whether the command was handled. */
    public boolean onCommand(CommandSender sender, String[] args) {
        if (args.length == 0 || !handles(args[0])) {
            return false;
        }
        String action = args[0].toLowerCase(Locale.ROOT);
        switch (action) {
            case "open" -> {
                if (args.length != 2) {
                    usage(sender, MessageKeys.PARTY_USAGE);
                } else {
                    game.open(sender, args[1]);
                }
            }
            case "join" -> {
                if (args.length != 2) {
                    usage(sender, MessageKeys.PARTY_USAGE);
                } else {
                    game.join(sender, args[1]);
                }
            }
            case "leave" -> {
                if (args.length != 1) {
                    usage(sender, MessageKeys.PARTY_USAGE);
                } else {
                    game.leave(sender);
                }
            }
            case "ready" -> {
                if (args.length != 1) {
                    usage(sender, MessageKeys.RUN_USAGE);
                } else {
                    game.ready(sender);
                }
            }
            case "start" -> {
                if (args.length != 1) {
                    usage(sender, MessageKeys.RUN_USAGE);
                } else {
                    game.start(sender);
                }
            }
            case "exit" -> {
                if (args.length != 1) {
                    usage(sender, MessageKeys.RUN_USAGE);
                } else {
                    game.exit(sender);
                }
            }
            case "party" -> party(sender, args);
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Returns tab suggestions for M2 commands and their first argument. */
    public List<String> tabComplete(String[] args) {
        if (args.length == 1) {
            return List.of();
        }
        String action = args[0].toLowerCase(Locale.ROOT);
        String prefix = args[1].toLowerCase(Locale.ROOT);
        if ("open".equals(action)) {
            return game.dungeonIds().stream()
                    .filter(id -> id.toLowerCase(Locale.ROOT).startsWith(prefix))
                    .toList();
        }
        if ("join".equals(action)) {
            return game.joinCodes().stream()
                    .filter(code -> code.toLowerCase(Locale.ROOT).startsWith(prefix))
                    .toList();
        }
        if ("party".equals(action)) {
            return List.of("info", "cancel").stream()
                    .filter(value -> value.startsWith(prefix))
                    .toList();
        }
        return List.of();
    }

    private void party(CommandSender sender, String[] args) {
        if (args.length != 2) {
            usage(sender, MessageKeys.PARTY_USAGE);
            return;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "info" -> game.info(sender);
            case "cancel" -> game.cancel(sender);
            default -> usage(sender, MessageKeys.PARTY_USAGE);
        }
    }

    private void usage(CommandSender sender, String key) {
        game.usage(sender, key);
    }
}
