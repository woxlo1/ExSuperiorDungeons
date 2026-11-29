package io.github.woxlo1.exsuperiordungeons.plugin.game;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.stream.Collectors;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.player.PlayerRespawnEvent;

import io.github.woxlo1.exsuperiordungeons.core.dungeon.DungeonDefinition;
import io.github.woxlo1.exsuperiordungeons.core.i18n.MessageKeys;
import io.github.woxlo1.exsuperiordungeons.core.i18n.MessageService;
import io.github.woxlo1.exsuperiordungeons.core.party.JoinCodeGenerator;
import io.github.woxlo1.exsuperiordungeons.core.party.Party;
import io.github.woxlo1.exsuperiordungeons.core.party.PartyError;
import io.github.woxlo1.exsuperiordungeons.core.party.PartyException;
import io.github.woxlo1.exsuperiordungeons.core.run.DungeonRun;
import io.github.woxlo1.exsuperiordungeons.core.run.RunState;
import io.github.woxlo1.exsuperiordungeons.platform.instance.InstanceHandle;
import io.github.woxlo1.exsuperiordungeons.platform.instance.InstanceProvider;
import io.github.woxlo1.exsuperiordungeons.platform.scheduler.Scheduler;
import io.github.woxlo1.exsuperiordungeons.platform.scheduler.TaskHandle;
import io.github.woxlo1.exsuperiordungeons.platform.world.TeleportGateway;
import io.github.woxlo1.exsuperiordungeons.plugin.ExSuperiorDungeonsPlugin;
import io.github.woxlo1.exsuperiordungeons.plugin.dungeon.DungeonFileLoader;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/** Orchestrates parties and run instances without owning Bukkit scheduler state. */
public final class GameService {

    private static final String PERM_OPEN = "exsuperiordungeons.command.open";
    private static final String PERM_JOIN = "exsuperiordungeons.command.join";
    private static final String PERM_LEAVE = "exsuperiordungeons.command.leave";
    private static final String PERM_READY = "exsuperiordungeons.command.ready";
    private static final String PERM_START = "exsuperiordungeons.command.start";
    private static final String PERM_EXIT = "exsuperiordungeons.command.exit";
    private static final String PERM_PARTY = "exsuperiordungeons.command.party";
    private static final long TICKS_PER_SECOND = 20L;

    private final ExSuperiorDungeonsPlugin plugin;
    private final MessageService messages;
    private final DungeonFileLoader loader;
    private final InstanceProvider instances;
    private final TeleportGateway teleports;
    private final Scheduler scheduler;
    private final Function<CommandSender, String> localeOf;
    private final JoinCodeGenerator codes = new JoinCodeGenerator();
    private final long readyTimeoutTicks;
    private final Duration reconnectGrace;

    private final ConcurrentHashMap<String, Party> parties = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, String> partyByPlayer = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, RunEntry> runs = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, String> runByPlayer = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Location> pendingReturns = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, TaskHandle> readyTimeouts = new ConcurrentHashMap<>();

    public GameService(ExSuperiorDungeonsPlugin plugin, MessageService messages,
            DungeonFileLoader loader, InstanceProvider instances, TeleportGateway teleports,
            Scheduler scheduler, Function<CommandSender, String> localeOf) {
        this.plugin = plugin;
        this.messages = messages;
        this.loader = loader;
        this.instances = instances;
        this.teleports = teleports;
        this.scheduler = scheduler;
        this.localeOf = localeOf;
        long readySeconds = Math.max(1L,
                plugin.getConfig().getLong("party.ready-timeout-seconds", 30L));
        long graceSeconds = Math.max(1L,
                plugin.getConfig().getLong("run.reconnect-grace-seconds", 30L));
        this.readyTimeoutTicks = Math.min(readySeconds, Long.MAX_VALUE / TICKS_PER_SECOND)
                * TICKS_PER_SECOND;
        this.reconnectGrace = Duration.ofSeconds(graceSeconds);
    }

    /** Creates a party for a dungeon and starts its ready-check timeout. */
    public void open(CommandSender sender, String dungeonId) {
        String locale = localeOf.apply(sender);
        Player player = requirePlayer(sender, PERM_OPEN, locale);
        if (player == null) {
            return;
        }
        UUID playerId = player.getUniqueId();
        if (partyByPlayer.containsKey(playerId)) {
            partyError(sender, locale, PartyError.ALREADY_MEMBER);
            return;
        }
        DungeonDefinition dungeon = loader.findById(dungeonId).orElse(null);
        if (dungeon == null) {
            send(sender, locale, MessageKeys.DUNGEON_NOT_FOUND,
                    Placeholder.unparsed("id", dungeonId));
            return;
        }
        String code = codes.next(parties.keySet());
        Party party = Party.create(dungeon.id(), code, dungeon.party(), member(player));
        parties.put(code, party);
        partyByPlayer.put(playerId, code);
        send(sender, locale, MessageKeys.PARTY_CREATED,
                Placeholder.unparsed("dungeon", dungeon.displayName()),
                Placeholder.unparsed("code", code));
        scheduleReadyTimeout(party);
    }

    /** Joins an existing party by its short code. */
    public void join(CommandSender sender, String rawCode) {
        String locale = localeOf.apply(sender);
        Player player = requirePlayer(sender, PERM_JOIN, locale);
        if (player == null) {
            return;
        }
        UUID playerId = player.getUniqueId();
        if (partyByPlayer.containsKey(playerId)) {
            partyError(sender, locale, PartyError.ALREADY_MEMBER);
            return;
        }
        Party party = parties.get(normalize(rawCode));
        if (party == null || party.isStarted() || party.isClosed()) {
            send(sender, locale, MessageKeys.PARTY_NOT_FOUND);
            return;
        }
        try {
            party.join(member(player));
        } catch (PartyException e) {
            partyError(sender, locale, e.error());
            return;
        }
        partyByPlayer.put(playerId, party.joinCode());
        cancelReadyTimeout(party.joinCode());
        scheduleReadyTimeout(party);
        broadcast(party, MessageKeys.PARTY_JOINED,
                Placeholder.unparsed("player", player.getName()),
                Placeholder.unparsed("count", Integer.toString(party.size())));
    }

    /** Leaves a pre-run party. During a run this delegates to {@code exit}. */
    public void leave(CommandSender sender) {
        String locale = localeOf.apply(sender);
        String current = sender instanceof Player senderPlayer
                ? partyByPlayer.get(senderPlayer.getUniqueId()) : null;
        String permission = current != null && runs.containsKey(current)
                ? PERM_EXIT : PERM_LEAVE;
        Player player = requirePlayer(sender, permission, locale);
        if (player == null) {
            return;
        }
        UUID playerId = player.getUniqueId();
        String code = partyByPlayer.get(playerId);
        if (code == null) {
            send(sender, locale, MessageKeys.PARTY_NOT_FOUND);
            return;
        }
        if (runs.containsKey(code)) {
            exit(sender);
            return;
        }
        Party party = parties.get(code);
        if (party == null) {
            partyByPlayer.remove(playerId, code);
            send(sender, locale, MessageKeys.PARTY_NOT_FOUND);
            return;
        }
        try {
            party.leave(playerId);
        } catch (PartyException e) {
            partyError(sender, locale, e.error());
            return;
        }
        partyByPlayer.remove(playerId, code);
        if (!party.isEmpty()) {
            cancelReadyTimeout(code);
            scheduleReadyTimeout(party);
        }
        broadcast(party, MessageKeys.PARTY_LEFT,
                Placeholder.unparsed("player", player.getName()),
                Placeholder.unparsed("count", Integer.toString(party.size())));
        if (party.isEmpty()) {
            closeParty(code);
        }
    }

    /** Marks the sender ready for the party's ready check. */
    public void ready(CommandSender sender) {
        String locale = localeOf.apply(sender);
        Player player = requirePlayer(sender, PERM_READY, locale);
        if (player == null) {
            return;
        }
        UUID playerId = player.getUniqueId();
        String code = partyByPlayer.get(playerId);
        Party party = code == null ? null : parties.get(code);
        if (party == null) {
            send(sender, locale, MessageKeys.PARTY_NOT_FOUND);
            return;
        }
        try {
            party.setReady(playerId, true);
        } catch (PartyException e) {
            partyError(sender, locale, e.error());
            return;
        }
        broadcast(party, MessageKeys.PARTY_READY,
                Placeholder.unparsed("player", player.getName()));
        if (party.allReady()) {
            broadcast(party, MessageKeys.PARTY_ALL_READY);
        }
    }

    /** Lets the leader disband a waiting party before the run starts. */
    public void cancel(CommandSender sender) {
        String locale = localeOf.apply(sender);
        Player player = requirePlayer(sender, PERM_PARTY, locale);
        if (player == null) {
            return;
        }
        UUID playerId = player.getUniqueId();
        String code = partyByPlayer.get(playerId);
        Party party = code == null ? null : parties.get(code);
        if (party == null) {
            send(sender, locale, MessageKeys.PARTY_NOT_FOUND);
            return;
        }
        if (!playerId.equals(party.leaderId())) {
            partyError(sender, locale, PartyError.NOT_LEADER);
            return;
        }
        if (party.isStarted()) {
            partyError(sender, locale, PartyError.RUN_ALREADY_STARTED);
            return;
        }
        broadcast(party, MessageKeys.PARTY_CANCELLED);
        closeParty(code);
    }

    /** Starts the run asynchronously after the party's ready gate passes. */
    public void start(CommandSender sender) {
        String locale = localeOf.apply(sender);
        Player player = requirePlayer(sender, PERM_START, locale);
        if (player == null) {
            return;
        }
        UUID playerId = player.getUniqueId();
        String code = partyByPlayer.get(playerId);
        Party party = code == null ? null : parties.get(code);
        if (party == null) {
            send(sender, locale, MessageKeys.PARTY_NOT_FOUND);
            return;
        }
        if (runs.containsKey(code)) {
            partyError(sender, locale, PartyError.RUN_ALREADY_STARTED);
            return;
        }
        DungeonDefinition dungeon = loader.findById(party.dungeonId()).orElse(null);
        if (dungeon == null) {
            send(sender, locale, MessageKeys.DUNGEON_NOT_FOUND,
                    Placeholder.unparsed("id", party.dungeonId()));
            return;
        }
        Map<UUID, Location> previous = new HashMap<>();
        for (UUID memberId : party.snapshot().members().stream()
                .map(Party.Member::uuid)
                .toList()) {
            Player member = plugin.getServer().getPlayer(memberId);
            if (member != null && member.isOnline()) {
                previous.put(memberId, member.getLocation().clone());
            }
        }
        RunEntry entry = new RunEntry(code, party, dungeon, previous);
        if (runs.putIfAbsent(code, entry) != null) {
            partyError(sender, locale, PartyError.RUN_ALREADY_STARTED);
            return;
        }
        try {
            party.markStarted(playerId);
        } catch (PartyException e) {
            runs.remove(code, entry);
            partyError(sender, locale, e.error());
            return;
        }
        for (UUID memberId : entry.members) {
            runByPlayer.put(memberId, code);
        }
        cancelReadyTimeout(code);
        broadcast(party, MessageKeys.PARTY_STARTING,
                Placeholder.unparsed("dungeon", dungeon.displayName()));
        try {
            instances.create(dungeon).whenComplete((handle, error) ->
                    scheduler.runGlobal(() -> onCreated(entry, handle, error)));
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Dungeon instance creation failed", e);
            sendRunMembers(entry, MessageKeys.RUN_FAILED);
            finishRun(entry);
        }
    }

    /** Leaves an active run and returns the player to the saved location. */
    public void exit(CommandSender sender) {
        String locale = localeOf.apply(sender);
        Player player = requirePlayer(sender, PERM_EXIT, locale);
        if (player == null) {
            return;
        }
        UUID playerId = player.getUniqueId();
        String code = runByPlayer.get(playerId);
        RunEntry entry = code == null ? null : runs.get(code);
        if (entry == null) {
            send(sender, locale, MessageKeys.RUN_NOT_FOUND);
            return;
        }
        removeRunMember(entry, playerId, true);
    }

    /** Prints a localized party status line. */
    public void info(CommandSender sender) {
        String locale = localeOf.apply(sender);
        Player player = requirePlayer(sender, PERM_PARTY, locale);
        if (player == null) {
            return;
        }
        String code = partyByPlayer.get(player.getUniqueId());
        Party party = code == null ? null : parties.get(code);
        if (party == null) {
            send(sender, locale, MessageKeys.PARTY_NOT_FOUND);
            return;
        }
        Party.Snapshot snapshot = party.snapshot();
        String leader = snapshot.members().stream()
                .filter(member -> member.uuid().equals(snapshot.leaderId()))
                .map(Party.Member::name)
                .findFirst()
                .orElse("");
        String memberNames = snapshot.members().stream()
                .map(Party.Member::name)
                .collect(Collectors.joining(", "));
        send(sender, locale, MessageKeys.PARTY_INFO,
                Placeholder.unparsed("code", snapshot.joinCode()),
                Placeholder.unparsed("dungeon", snapshot.dungeonId()),
                Placeholder.unparsed("leader", leader),
                Placeholder.unparsed("count", Integer.toString(snapshot.members().size())),
                Placeholder.unparsed("ready", Integer.toString(snapshot.ready().size())),
                Placeholder.unparsed("members", memberNames));
    }

    /** Records a disconnection and starts the configured reconnect grace. */
    public void onQuit(Player player) {
        UUID playerId = player.getUniqueId();
        String code = runByPlayer.get(playerId);
        RunEntry entry = code == null ? null : runs.get(code);
        if (entry == null) {
            return;
        }
        if (!entry.run.disconnect(playerId, Instant.now())) {
            return;
        }
        broadcast(entry, MessageKeys.RUN_MEMBER_LEFT,
                Placeholder.unparsed("player", player.getName()));
    }

    /** Reconnects a player inside the grace period or returns an expired player. */
    public void onJoin(Player player) {
        UUID playerId = player.getUniqueId();
        String code = runByPlayer.get(playerId);
        if (code != null) {
            RunEntry entry = runs.get(code);
            if (entry == null) {
                runByPlayer.remove(playerId, code);
            } else if (entry.run.reconnect(playerId)) {
                broadcast(entry, MessageKeys.RUN_RECONNECT,
                        Placeholder.unparsed("player", player.getName()));
                teleportToRun(entry, player);
                return;
            }
        }
        Location pending = pendingReturns.get(playerId);
        if (pending != null) {
            teleportHome(player, pending);
        }
    }

    /** Spends one team life on a run member's death. */
    public void onDeath(Player player) {
        UUID playerId = player.getUniqueId();
        String code = runByPlayer.get(playerId);
        RunEntry entry = code == null ? null : runs.get(code);
        if (entry == null) {
            return;
        }
        String instanceWorld = entry.handle == null ? null : entry.handle.worldName();
        if (instanceWorld == null || !instanceWorld.equals(player.getWorld().getName())
                || !isRunActive(entry.run)) {
            return;
        }
        boolean failed = entry.run.loseLives(1);
        broadcast(entry, MessageKeys.RUN_LIVES,
                Placeholder.unparsed("lives", Integer.toString(entry.run.lives())));
        if (failed) {
            broadcast(entry, MessageKeys.RUN_FAILED);
            finishRun(entry, playerId);
        }
    }

    /** Routes a respawn to the active instance or to the saved return location. */
    public void onRespawn(Player player, PlayerRespawnEvent event) {
        UUID playerId = player.getUniqueId();
        String code = runByPlayer.get(playerId);
        RunEntry entry = code == null ? null : runs.get(code);
        Location spawn = entry == null || !entry.members.contains(playerId) ? null : entry.spawn;
        if (spawn != null && isRunActive(entry.run)) {
            event.setRespawnLocation(spawn.clone());
            pendingReturns.remove(playerId);
            return;
        }
        Location home = pendingReturns.get(playerId);
        if (home != null) {
            event.setRespawnLocation(home.clone());
            pendingReturns.remove(playerId);
        }
    }

    private static boolean isRunActive(DungeonRun run) {
        RunState state = run.state();
        return state == RunState.STARTING || state == RunState.RUNNING;
    }

    /** Sends a usage line through the same player-context gate as other messages. */
    public void usage(CommandSender sender, String key) {
        send(sender, localeOf.apply(sender), key);
    }

    /** Returns sorted dungeon ids for tab completion. */
    public List<String> dungeonIds() {
        return loader.loadAll().stream()
                .flatMap(file -> file.result().definition().stream())
                .map(DungeonDefinition::id)
                .distinct()
                .sorted()
                .toList();
    }

    /** Returns active join codes for tab completion. */
    public List<String> joinCodes() {
        return parties.keySet().stream().sorted().toList();
    }

    private void onCreated(RunEntry entry, InstanceHandle handle, Throwable error) {
        if (!runs.containsKey(entry.code)) {
            if (handle != null) {
                teardownHandle(handle);
            }
            return;
        }
        if (error != null || handle == null) {
            plugin.getLogger().log(Level.WARNING, "Dungeon instance creation failed", error);
            sendRunMembers(entry, MessageKeys.RUN_FAILED);
            finishRun(entry);
            return;
        }
        World world = plugin.getServer().getWorld(handle.worldName());
        if (world == null) {
            plugin.getLogger().warning("Created dungeon world is not loaded: " + handle.worldName());
            sendRunMembers(entry, MessageKeys.RUN_FAILED);
            finishRun(entry);
            teardownHandle(handle);
            return;
        }
        entry.handle = handle;
        entry.run.setInstance(new DungeonRun.InstanceRef(handle.id(), handle.worldName()));
        RelativeDestination destination = new RelativeDestination(entry.dungeon);
        Location spawn = destination.toLocation(world);
        entry.spawn = spawn.clone();

        try {
            entry.run.start(Instant.now(), true);
        } catch (IllegalStateException e) {
            plugin.getLogger().log(Level.WARNING,
                    "Could not start dungeon run " + entry.code, e);
            sendRunMembers(entry, MessageKeys.RUN_FAILED);
            finishRun(entry);
            return;
        }

        Instant now = Instant.now();
        for (UUID memberId : List.copyOf(entry.members)) {
            Player member = plugin.getServer().getPlayer(memberId);
            if (member == null || !member.isOnline()) {
                entry.run.disconnect(memberId, now);
                continue;
            }
            teleportToInstance(entry, member, spawn);
        }
        startTimer(entry);
    }

    private void teleportToRun(RunEntry entry, Player player) {
        if (entry.spawn == null) {
            return;
        }
        teleportToInstance(entry, player, entry.spawn);
    }

    private void teleportToInstance(RunEntry entry, Player player, Location spawn) {
        scheduleForPlayer(player, () -> teleports.teleport(player, spawn.clone())
                .whenComplete((ok, error) -> {
                    if (error != null || !Boolean.TRUE.equals(ok)) {
                        plugin.getLogger().log(Level.WARNING,
                                "Dungeon teleport failed for " + player.getName(), error);
                        scheduleForPlayer(player, () -> {
                            send(player, localeOf.apply(player), MessageKeys.RUN_FAILED);
                            removeRunMember(entry, player.getUniqueId(), true);
                        });
                        return;
                    }
                    scheduleForPlayer(player, () -> {
                        UUID playerId = player.getUniqueId();
                        if (runs.get(entry.code) != entry
                                || !entry.members.contains(playerId)
                                || !isRunActive(entry.run)) {
                            return;
                        }
                        RunBar previous = entry.bars.stream()
                                .filter(bar -> bar.playerId().equals(playerId))
                                .findFirst()
                                .orElse(null);
                        if (previous != null) {
                            entry.bars.remove(previous);
                            previous.hide();
                        }
                        RunBar bar = new RunBar(player, localeOf.apply(player), messages,
                                entry.dungeon.displayName(), entry.run);
                        entry.bars.add(bar);
                        bar.show();
                        send(player, localeOf.apply(player), MessageKeys.RUN_STARTED,
                                Placeholder.unparsed("world", entry.handle.worldName()));
                    });
                }));
    }

    private CompletableFuture<Boolean> teleportHome(Player player, Location destination) {
        if (player == null || !player.isOnline()) {
            return CompletableFuture.completedFuture(false);
        }
        UUID playerId = player.getUniqueId();
        CompletableFuture<Boolean> result = new CompletableFuture<>();
        try {
            scheduler.runFor(player, () -> teleports.teleport(player, destination.clone())
                    .whenComplete((ok, error) -> {
                        try {
                            if (error != null) {
                                plugin.getLogger().log(Level.WARNING,
                                        "Could not return dungeon player " + player.getName(), error);
                            } else if (!Boolean.TRUE.equals(ok)) {
                                plugin.getLogger().warning(
                                        "Could not return dungeon player " + player.getName());
                            }
                            if (Boolean.TRUE.equals(ok)) {
                                pendingReturns.remove(playerId);
                                send(player, localeOf.apply(player), MessageKeys.RUN_MEMBER_RETURNED);
                            }
                        } finally {
                            result.complete(Boolean.TRUE.equals(ok));
                        }
                    }), () -> !player.isOnline());
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.WARNING,
                    "Could not schedule a return task for " + player.getName(), e);
            result.complete(false);
        }
        return result;
    }

    private void startTimer(RunEntry entry) {
        entry.timer = scheduler.runAtRepeating(entry.spawn, () -> {
            if (!runs.containsKey(entry.code)) {
                return;
            }
            Instant now = Instant.now();
            if (entry.run.expireTimeout(now)) {
                sendRunMembers(entry, MessageKeys.RUN_FAILED);
                finishRun(entry);
                return;
            }
            for (UUID expired : entry.run.expiredDisconnections(now, reconnectGrace)) {
                removeRunMember(entry, expired, false);
            }
            if (!runs.containsKey(entry.code)) {
                return;
            }
            for (RunBar bar : entry.bars) {
                Player player = plugin.getServer().getPlayer(bar.playerId());
                if (player != null && player.isOnline()) {
                    scheduleForPlayer(player, () -> bar.update(entry.run, now));
                }
            }
        }, TICKS_PER_SECOND, TICKS_PER_SECOND);
    }

    private void scheduleReadyTimeout(Party party) {
        String code = party.joinCode();
        Runnable task = () -> {
            readyTimeouts.remove(code);
            if (party.isStarted() || party.isClosed()) {
                return;
            }
            broadcast(party, MessageKeys.PARTY_TIMEOUT);
            closeParty(code);
        };
        readyTimeouts.put(code, scheduler.runGlobalLater(task, readyTimeoutTicks));
    }

    private void cancelReadyTimeout(String code) {
        TaskHandle handle = readyTimeouts.remove(code);
        if (handle != null) {
            handle.cancel();
        }
    }

    private void removeRunMember(RunEntry entry, UUID playerId, boolean immediate) {
        entry.members.remove(playerId);
        runByPlayer.remove(playerId, entry.code);
        entry.run.reconnect(playerId);
        try {
            entry.party.leave(playerId);
        } catch (PartyException ignored) {
            // A player can already have left the party before cleanup reaches them.
        }
        Player player = plugin.getServer().getPlayer(playerId);
        for (RunBar bar : new ArrayList<>(entry.bars)) {
            if (bar.playerId().equals(playerId)) {
                entry.bars.remove(bar);
                if (player != null && player.isOnline()) {
                    scheduleForPlayer(player, bar::hide);
                }
            }
        }
        Location previous = entry.previous.remove(playerId);
        if (previous != null) {
            boolean defer = player != null && player.isDead();
            if (immediate && !defer && player != null && player.isOnline()) {
                CompletableFuture<Boolean> returning = teleportHome(player, previous);
                entry.returns.add(returning);
                returning.whenComplete((ok, error) -> entry.returns.remove(returning));
            } else {
                pendingReturns.put(playerId, previous);
            }
        }
        if (entry.members.isEmpty()) {
            finishRun(entry);
        }
    }

    private void finishRun(RunEntry entry) {
        finishRun(entry, null);
    }

    private void finishRun(RunEntry entry, UUID deferReturnFor) {
        if (!entry.run.beginCleanup()) {
            return;
        }
        runs.remove(entry.code, entry);
        if (entry.timer != null) {
            entry.timer.cancel();
        }
        for (RunBar bar : entry.bars) {
            Player player = plugin.getServer().getPlayer(bar.playerId());
            if (player != null && player.isOnline()) {
                scheduleForPlayer(player, bar::hide);
            }
        }
        entry.bars.clear();
        List<CompletableFuture<Boolean>> waits = new ArrayList<>(entry.returns);
        for (UUID playerId : List.copyOf(entry.members)) {
            runByPlayer.remove(playerId, entry.code);
            Location previous = entry.previous.get(playerId);
            if (previous != null) {
                pendingReturns.put(playerId, previous);
                Player player = plugin.getServer().getPlayer(playerId);
                boolean defer = playerId.equals(deferReturnFor)
                        || player != null && player.isDead();
                if (!defer && player != null && player.isOnline()) {
                    CompletableFuture<Boolean> returning = teleportHome(player, previous);
                    waits.add(returning);
                    returning.whenComplete((ok, error) -> waits.remove(returning));
                }
            }
        }
        entry.members.clear();
        closeParty(entry.code);
        clearEntitiesAndTeardown(entry, waits);
    }

    private void clearEntitiesAndTeardown(RunEntry entry) {
        clearEntitiesAndTeardown(entry, List.of());
    }

    private void clearEntitiesAndTeardown(RunEntry entry,
            List<CompletableFuture<Boolean>> waits) {
        if (waits.isEmpty()) {
            clearEntitiesNow(entry);
            return;
        }
        CompletableFuture.allOf(waits.toArray(new CompletableFuture<?>[0]))
                .whenComplete((ignored, error) -> {
                    try {
                        scheduler.runGlobal(() -> clearEntitiesNow(entry));
                    } catch (RuntimeException e) {
                        plugin.getLogger().log(Level.WARNING,
                                "Could not schedule dungeon cleanup for " + entry.code, e);
                        closeRunState(entry);
                    }
                });
    }

    private void clearEntitiesNow(RunEntry entry) {
        InstanceHandle handle = entry.handle;
        if (handle == null) {
            closeRunState(entry);
            return;
        }
        World world = plugin.getServer().getWorld(handle.worldName());
        if (world == null) {
            teardownHandle(handle, entry);
            return;
        }
        try {
            scheduler.runAt(world.getSpawnLocation(), () -> {
                try {
                    for (Entity entity : world.getEntities()) {
                        if (entity instanceof Monster || entity instanceof Item
                                || entity instanceof Projectile) {
                            entity.remove();
                        }
                    }
                } catch (RuntimeException e) {
                    plugin.getLogger().log(Level.WARNING,
                            "Could not clear entities in " + handle.worldName(), e);
                }
                teardownHandle(handle, entry);
            });
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.WARNING,
                    "Could not schedule entity cleanup in " + handle.worldName(), e);
            teardownHandle(handle, entry);
        }
    }

    private void teardownHandle(InstanceHandle handle) {
        teardownHandle(handle, null);
    }

    private void teardownHandle(InstanceHandle handle, RunEntry entry) {
        try {
            instances.teardown(handle).whenComplete((ignored, error) -> {
                try {
                    if (error != null) {
                        plugin.getLogger().log(Level.WARNING,
                                "Dungeon instance teardown failed for " + handle.worldName(), error);
                    }
                } finally {
                    if (entry == null) {
                        return;
                    }
                    closeRunState(entry);
                }
            });
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.WARNING,
                    "Dungeon instance teardown failed for " + handle.worldName(), e);
            if (entry != null) {
                closeRunState(entry);
            }
        }
    }

    private void closeRunState(RunEntry entry) {
        try {
            entry.run.finishCleanup();
        } catch (IllegalStateException ignored) {
            // Cleanup already reached CLOSED.
        }
    }

    private void closeParty(String code) {
        Party party = parties.remove(code);
        if (party != null) {
            party.close();
            for (Party.Member member : party.snapshot().members()) {
                partyByPlayer.remove(member.uuid(), code);
            }
        }
        cancelReadyTimeout(code);
    }

    private void sendRunMembers(RunEntry entry, String key, TagResolver... resolvers) {
        for (UUID playerId : List.copyOf(entry.members)) {
            Player player = plugin.getServer().getPlayer(playerId);
            if (player != null && player.isOnline()) {
                send(player, localeOf.apply(player), key, resolvers);
            }
        }
    }

    private void broadcast(Party party, String key, TagResolver... resolvers) {
        for (Party.Member member : party.snapshot().members()) {
            Player player = plugin.getServer().getPlayer(member.uuid());
            if (player != null && player.isOnline()) {
                send(player, localeOf.apply(player), key, resolvers);
            }
        }
    }

    private void broadcast(RunEntry entry, String key, TagResolver... resolvers) {
        for (UUID playerId : List.copyOf(entry.members)) {
            Player player = plugin.getServer().getPlayer(playerId);
            if (player != null && player.isOnline()) {
                send(player, localeOf.apply(player), key, resolvers);
            }
        }
    }

    private Player requirePlayer(CommandSender sender, String permission, String locale) {
        if (!sender.hasPermission(permission)) {
            send(sender, locale, MessageKeys.COMMAND_NO_PERMISSION,
                    Placeholder.unparsed("permission", permission));
            return null;
        }
        if (!(sender instanceof Player player)) {
            send(sender, locale, MessageKeys.RUN_PLAYER_ONLY);
            return null;
        }
        return player;
    }

    private void partyError(CommandSender sender, String locale, PartyError error) {
        String key = switch (error) {
            case NOT_MEMBER -> MessageKeys.PARTY_ERROR_NOT_MEMBER;
            case ALREADY_MEMBER -> MessageKeys.PARTY_ERROR_ALREADY_MEMBER;
            case PARTY_FULL -> MessageKeys.PARTY_ERROR_PARTY_FULL;
            case NOT_LEADER -> MessageKeys.PARTY_ERROR_NOT_LEADER;
            case NOT_READY -> MessageKeys.PARTY_ERROR_NOT_READY;
            case RUN_ALREADY_STARTED -> MessageKeys.PARTY_ERROR_RUN_ALREADY_STARTED;
            case CLOSED -> MessageKeys.PARTY_ERROR_CLOSED;
        };
        send(sender, locale, key);
    }

    private void send(CommandSender sender, String locale, String key, TagResolver... resolvers) {
        var component = messages.renderChat(key, locale, resolvers);
        if (sender instanceof Player player) {
            scheduleForPlayer(player, () -> player.sendMessage(component));
        } else {
            sender.sendMessage(component);
        }
    }

    private void scheduleForPlayer(Player player, Runnable task) {
        if (player == null || !player.isOnline()) {
            return;
        }
        try {
            scheduler.runFor(player, task, () -> !player.isOnline());
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.WARNING,
                    "Could not schedule a player task for " + player.getName(), e);
        }
    }

    private static Party.Member member(Player player) {
        return new Party.Member(player.getUniqueId(), player.getName());
    }

    private static String normalize(String code) {
        return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    }

    /** Converts a definition's relative spawn into a concrete world location. */
    private record RelativeDestination(DungeonDefinition dungeon) {
        Location toLocation(World world) {
            var spawn = dungeon.spawn();
            return new Location(world, spawn.x(), spawn.y(), spawn.z(), spawn.yaw(), spawn.pitch());
        }
    }

    private static final class RunEntry {
        final String code;
        final Party party;
        final DungeonDefinition dungeon;
        final DungeonRun run;
        final Set<UUID> members = ConcurrentHashMap.newKeySet();
        final Map<UUID, Location> previous = new ConcurrentHashMap<>();
        final List<RunBar> bars = new CopyOnWriteArrayList<>();
        final List<CompletableFuture<Boolean>> returns = new CopyOnWriteArrayList<>();
        volatile InstanceHandle handle;
        volatile TaskHandle timer;
        volatile Location spawn;

        RunEntry(String code, Party party, DungeonDefinition dungeon,
                Map<UUID, Location> previousLocations) {
            this.code = code;
            this.party = party;
            this.dungeon = dungeon;
            this.run = new DungeonRun(party.dungeonId(), code, dungeon.run());
            this.previous.putAll(previousLocations);
            for (Party.Member member : party.snapshot().members()) {
                members.add(member.uuid());
            }
        }
    }
}
