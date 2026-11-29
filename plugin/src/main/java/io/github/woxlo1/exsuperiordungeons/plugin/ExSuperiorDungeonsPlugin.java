package io.github.woxlo1.exsuperiordungeons.plugin;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import io.github.woxlo1.exsuperiordungeons.core.i18n.MessageKeys;
import io.github.woxlo1.exsuperiordungeons.core.i18n.MessageService;
import io.github.woxlo1.exsuperiordungeons.platform.detect.Platform;
import io.github.woxlo1.exsuperiordungeons.platform.detect.PlatformDetector;
import io.github.woxlo1.exsuperiordungeons.platform.instance.InstanceProvider;
import io.github.woxlo1.exsuperiordungeons.platform.paper.PaperScheduler;
import io.github.woxlo1.exsuperiordungeons.platform.paper.PaperTeleportGateway;
import io.github.woxlo1.exsuperiordungeons.platform.paper.WorldCopyProvider;
import io.github.woxlo1.exsuperiordungeons.platform.scheduler.Scheduler;
import io.github.woxlo1.exsuperiordungeons.platform.world.TeleportGateway;
import io.github.woxlo1.exsuperiordungeons.plugin.command.AdminCommandHandler;
import io.github.woxlo1.exsuperiordungeons.plugin.command.GameCommandHandler;
import io.github.woxlo1.exsuperiordungeons.plugin.dungeon.DungeonFileLoader;
import io.github.woxlo1.exsuperiordungeons.plugin.game.GameService;
import io.github.woxlo1.exsuperiordungeons.plugin.i18n.CatalogLoader;
import io.github.woxlo1.exsuperiordungeons.plugin.listener.GameListener;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

/** Entry point. Wires configuration, platform detection and the scaffold services. */
public final class ExSuperiorDungeonsPlugin extends JavaPlugin {

    private MessageService messages;
    private Scheduler scheduler;
    private InstanceProvider instances;
    private AdminCommandHandler adminCommands;
    private GameCommandHandler gameCommands;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Platform platform = PlatformDetector.detect();
        if (platform != Platform.PAPER) {
            getLogger().severe("Folia and unknown platforms are not supported in v0.1.0. Disabling.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.scheduler = new PaperScheduler(this);
        this.messages = new MessageService(loadCatalogs(), configuredLocale());
        this.instances = new WorldCopyProvider(this, scheduler);
        TeleportGateway teleports = new PaperTeleportGateway();
        DungeonFileLoader loader = new DungeonFileLoader(
                getDataFolder().toPath().resolve("dungeons"));
        this.adminCommands = new AdminCommandHandler(this, messages, instances, teleports,
                loader, this::localeOf);
        GameService game = new GameService(this, messages, loader, instances, teleports,
                scheduler, this::localeOf);
        this.gameCommands = new GameCommandHandler(game);
        getServer().getPluginManager().registerEvents(new GameListener(game), this);

        PluginCommand command = getCommand("sdungeon");
        if (command == null) {
            getLogger().severe("Missing /sdungeon command definition in plugin.yml. Disabling.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        command.setExecutor((sender, cmd, label, args) -> {
            if (args.length > 0 && "admin".equalsIgnoreCase(args[0])) {
                return adminCommands.onCommand(sender, args);
            }
            if (args.length > 0 && gameCommands.handles(args[0])) {
                return gameCommands.onCommand(sender, args);
            }
            return onCommand(sender, cmd, label, args);
        });
        command.setTabCompleter((sender, cmd, alias, args) -> {
            if (args.length > 0 && "admin".equalsIgnoreCase(args[0])) {
                return adminCommands.tabComplete(sender, args);
            }
            if (args.length > 0 && gameCommands.handles(args[0])) {
                return gameCommands.tabComplete(args);
            }
            return completeRoot(sender, args);
        });
        scheduler.runGlobalLater(instances::sweep, 20L);
        getLogger().info("ExSuperiorDungeons " + getDescription().getVersion() + " enabled on Paper.");
    }

    /** Returns the message service; available after a successful enable. */
    public MessageService messages() {
        return messages;
    }

    /** Returns the platform scheduler; available after a successful enable. */
    public Scheduler scheduler() {
        return scheduler;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (messages == null) {
            return false;
        }
        String locale = localeOf(sender);
        String subcommand = args.length == 0 ? "help" : args[0].toLowerCase(Locale.ROOT);
        String permission = switch (subcommand) {
            case "help" -> "exsuperiordungeons.command.help";
            case "version" -> "exsuperiordungeons.command.version";
            default -> null;
        };
        if (permission != null && !sender.hasPermission(permission)) {
            sender.sendMessage(messages.renderChat(MessageKeys.COMMAND_NO_PERMISSION, locale,
                    Placeholder.unparsed("permission", permission)));
            return true;
        }
        switch (subcommand) {
            case "help": {
                Component playerCommands = messages.render(MessageKeys.COMMAND_HELP_PLAYER, locale);
                Component adminCommands = sender.hasPermission("exsuperiordungeons.admin")
                        ? messages.render(MessageKeys.COMMAND_HELP_ADMIN, locale)
                        : Component.empty();
                sender.sendMessage(messages.renderChat(MessageKeys.COMMAND_HELP, locale,
                        Placeholder.component("player_commands", playerCommands),
                        Placeholder.component("admin_commands", adminCommands)));
                return true;
            }
            case "version":
                sender.sendMessage(messages.renderChat(MessageKeys.COMMAND_VERSION, locale,
                        Placeholder.unparsed("version", getDescription().getVersion())));
                return true;
            default:
                sender.sendMessage(messages.renderChat(MessageKeys.COMMAND_UNKNOWN, locale,
                        Placeholder.unparsed("input", subcommand)));
                return true;
        }
    }

    private List<String> completeRoot(CommandSender sender, String[] args) {
        if (args.length != 1) {
            return Collections.emptyList();
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        List<String> values = new ArrayList<>(List.of("help", "version"));
        if (sender.hasPermission("exsuperiordungeons.admin")) {
            values.add("admin");
        }
        values.addAll(List.of("open", "join", "leave", "ready", "start", "exit", "party"));
        return values.stream()
                .filter(value -> value.startsWith(prefix))
                .toList();
    }

    private String localeOf(CommandSender sender) {
        if (sender instanceof Player) {
            return ((Player) sender).locale().toLanguageTag();
        }
        return configuredLocale();
    }

    private String configuredLocale() {
        return getConfig().getString("language.default", "en_US");
    }

    private Map<String, Map<String, String>> loadCatalogs() {
        Map<String, Map<String, String>> catalogs = new HashMap<>();
        for (String locale : new String[] {"en_US", "ja_JP"}) {
            InputStream stream = getResource("lang/" + locale + ".yml");
            if (stream == null) {
                getLogger().warning("Missing bundled language file: " + locale);
                continue;
            }
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                YamlConfiguration yaml = YamlConfiguration.loadConfiguration(reader);
                catalogs.put(locale, CatalogLoader.flatten(yaml));
            } catch (IOException e) {
                getLogger().log(Level.WARNING, "Failed to read bundled language file: " + locale, e);
            }
        }
        return catalogs;
    }
}
