package io.github.woxlo1.exsuperiordungeons.plugin.command;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.stream.Stream;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.github.woxlo1.exsuperiordungeons.core.dungeon.DungeonDefinition;
import io.github.woxlo1.exsuperiordungeons.core.dungeon.RelativeSpawn;
import io.github.woxlo1.exsuperiordungeons.core.dungeon.ValidationError;
import io.github.woxlo1.exsuperiordungeons.core.i18n.MessageKeys;
import io.github.woxlo1.exsuperiordungeons.core.i18n.MessageService;
import io.github.woxlo1.exsuperiordungeons.platform.instance.InstanceHandle;
import io.github.woxlo1.exsuperiordungeons.platform.instance.InstanceProvider;
import io.github.woxlo1.exsuperiordungeons.platform.world.TeleportGateway;
import io.github.woxlo1.exsuperiordungeons.plugin.ExSuperiorDungeonsPlugin;
import io.github.woxlo1.exsuperiordungeons.plugin.dungeon.DungeonFileLoader;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/** Handles {@code /sdungeon admin validate} and {@code /sdungeon admin test-instance}. */
public final class AdminCommandHandler {

    private static final String PERMISSION = "exsuperiordungeons.admin";
    private static final long TEST_TEARDOWN_DELAY_TICKS = 20L * 60L;

    private final ExSuperiorDungeonsPlugin plugin;
    private final MessageService messages;
    private final InstanceProvider instances;
    private final TeleportGateway teleports;
    private final DungeonFileLoader loader;
    private final Function<CommandSender, String> localeOf;

    public AdminCommandHandler(ExSuperiorDungeonsPlugin plugin, MessageService messages,
            InstanceProvider instances, TeleportGateway teleports, DungeonFileLoader loader,
            Function<CommandSender, String> localeOf) {
        this.plugin = plugin;
        this.messages = messages;
        this.instances = instances;
        this.teleports = teleports;
        this.loader = loader;
        this.localeOf = localeOf;
    }

    /** Returns whether the command was handled. */
    public boolean onCommand(CommandSender sender, String[] args) {
        String locale = localeOf.apply(sender);
        if (!sender.hasPermission(PERMISSION)) {
            send(sender, locale, MessageKeys.ADMIN_ONLY);
            return true;
        }
        if (args.length < 2) {
            send(sender, locale, MessageKeys.ADMIN_VALIDATE_USAGE);
            return true;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        return switch (action) {
            case "validate" -> validate(sender, locale, args);
            case "test-instance" -> testInstance(sender, locale, args);
            default -> {
                send(sender, locale, MessageKeys.COMMAND_UNKNOWN,
                        Placeholder.unparsed("input", "admin " + action));
                yield true;
            }
        };
    }

    /** Returns tab suggestions for the admin subcommands and their arguments. */
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (!sender.hasPermission(PERMISSION)) {
            return List.of();
        }
        if (args.length == 2) {
            return List.of("validate", "test-instance").stream()
                    .filter(value -> value.startsWith(args[1].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        if (args.length != 3) {
            return List.of();
        }
        String prefix = args[2].toLowerCase(Locale.ROOT);
        if ("validate".equalsIgnoreCase(args[1])) {
            return Stream.concat(Stream.of("all"), loader.loadAll().stream()
                            .map(DungeonFileLoader.LoadedDungeon::file))
                    .filter(file -> file.toLowerCase(Locale.ROOT).startsWith(prefix))
                    .toList();
        }
        if ("test-instance".equalsIgnoreCase(args[1])) {
            return loader.loadAll().stream()
                    .map(DungeonFileLoader.LoadedDungeon::result)
                    .flatMap(result -> result.definition().stream())
                    .map(DungeonDefinition::id)
                    .filter(id -> id.startsWith(prefix))
                    .distinct()
                    .toList();
        }
        return List.of();
    }

    private boolean validate(CommandSender sender, String locale, String[] args) {
        if (args.length > 3) {
            send(sender, locale, MessageKeys.ADMIN_VALIDATE_USAGE);
            return true;
        }
        List<DungeonFileLoader.LoadedDungeon> files = args.length == 3
                && !"all".equalsIgnoreCase(args[2])
                ? loader.loadFile(args[2]).map(List::of).orElseGet(List::of)
                : loader.loadAll();
        if (files.isEmpty()) {
            send(sender, locale, MessageKeys.ADMIN_VALIDATE_ERROR);
            return true;
        }
        int issues = 0;
        for (DungeonFileLoader.LoadedDungeon file : files) {
            for (ValidationError error : file.result().errors()) {
                issues++;
                send(sender, locale, MessageKeys.ADMIN_VALIDATE_ISSUE,
                        Placeholder.unparsed("file", error.file()),
                        Placeholder.unparsed("path", error.keyPath()),
                        Placeholder.unparsed("code", error.code().name()));
            }
        }
        if (issues == 0) {
            send(sender, locale, MessageKeys.ADMIN_VALIDATE_OK,
                    Placeholder.unparsed("count", Integer.toString(files.size())));
        }
        return true;
    }

    private boolean testInstance(CommandSender sender, String locale, String[] args) {
        if (args.length != 3) {
            send(sender, locale, MessageKeys.ADMIN_TEST_USAGE);
            return true;
        }
        if (!(sender instanceof Player player)) {
            send(sender, locale, MessageKeys.ADMIN_TEST_PLAYER_ONLY);
            return true;
        }
        String id = args[2];
        Optional<DungeonDefinition> definition = loader.findById(id);
        if (definition.isEmpty()) {
            send(sender, locale, MessageKeys.ADMIN_TEST_NOT_FOUND,
                    Placeholder.unparsed("id", id));
            return true;
        }
        DungeonDefinition dungeon = definition.orElseThrow();
        send(sender, locale, MessageKeys.ADMIN_TEST_CREATING,
                Placeholder.unparsed("id", id));
        instances.create(dungeon).whenComplete((handle, error) -> plugin.scheduler().runGlobal(() -> {
            if (error != null || handle == null) {
                plugin.getLogger().log(Level.WARNING, "Test instance creation failed", error);
                send(sender, locale, MessageKeys.ADMIN_TEST_FAIL);
                return;
            }
            World world = Bukkit.getWorld(handle.worldName());
            if (world == null) {
                teardownQuietly(handle);
                send(sender, locale, MessageKeys.ADMIN_TEST_FAIL);
                return;
            }
            RelativeSpawn spawn = dungeon.spawn();
            Location previous = player.getLocation();
            Location destination = new Location(world, spawn.x(), spawn.y(), spawn.z(),
                    spawn.yaw(), spawn.pitch());
            teleports.teleport(player, destination).whenComplete((ok, teleportError) ->
                    plugin.scheduler().runGlobal(() -> {
                        if (teleportError != null || !Boolean.TRUE.equals(ok)) {
                            plugin.getLogger().log(Level.WARNING, "Test instance teleport failed", teleportError);
                            teardownQuietly(handle);
                            send(sender, locale, MessageKeys.ADMIN_TEST_FAIL);
                            return;
                        }
                        send(sender, locale, MessageKeys.ADMIN_TEST_OK,
                                Placeholder.unparsed("world", handle.worldName()));
                        scheduleReturnAndTeardown(player, previous, handle);
                    }));
        }));
        return true;
    }

    private void scheduleReturnAndTeardown(Player player, Location previous, InstanceHandle handle) {
        plugin.scheduler().runGlobalLater(() -> {
            if (!player.isOnline()) {
                teardownQuietly(handle);
                return;
            }
            World previousWorld = previous.getWorld();
            if (previousWorld == null || Bukkit.getWorld(previousWorld.getName()) == null) {
                teardownQuietly(handle);
                return;
            }
            teleports.teleport(player, previous.clone()).whenComplete((ok, error) ->
                    plugin.scheduler().runGlobal(() -> {
                        if (error != null || !Boolean.TRUE.equals(ok)) {
                            plugin.getLogger().log(Level.WARNING,
                                    "Could not return test player before teardown", error);
                        }
                        teardownQuietly(handle);
                    }));
        }, TEST_TEARDOWN_DELAY_TICKS);
    }

    private void teardownQuietly(InstanceHandle handle) {
        instances.teardown(handle).exceptionally(error -> {
            plugin.getLogger().log(Level.WARNING, "Test instance teardown failed", error);
            return null;
        });
    }

    private void send(CommandSender sender, String locale, String key, TagResolver... resolvers) {
        sender.sendMessage(messages.renderChat(key, locale, resolvers));
    }
}
