package io.github.woxlo1.exsuperiordungeons.platform.paper;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.plugin.Plugin;

import io.github.woxlo1.exsuperiordungeons.core.dungeon.DungeonDefinition;
import io.github.woxlo1.exsuperiordungeons.core.files.GeneratedInstanceCleaner;
import io.github.woxlo1.exsuperiordungeons.core.files.TemplateCopier;
import io.github.woxlo1.exsuperiordungeons.core.safety.PathSafety;
import io.github.woxlo1.exsuperiordungeons.platform.instance.InstanceBounds;
import io.github.woxlo1.exsuperiordungeons.platform.instance.InstanceHandle;
import io.github.woxlo1.exsuperiordungeons.platform.instance.InstanceOrigin;
import io.github.woxlo1.exsuperiordungeons.platform.instance.InstanceProvider;
import io.github.woxlo1.exsuperiordungeons.platform.scheduler.Scheduler;

/** Paper instance provider that copies a template world into a dedicated generated world. */
public final class WorldCopyProvider implements InstanceProvider {

    private static final InstanceBounds BOUNDS = new InstanceBounds(-64, -64, -64, 64, 320, 64);

    private final Plugin plugin;
    private final Scheduler scheduler;
    private final Path worldContainer;

    public WorldCopyProvider(Plugin plugin, Scheduler scheduler) {
        this.plugin = plugin;
        this.scheduler = scheduler;
        this.worldContainer = plugin.getServer().getWorldContainer().toPath()
                .toAbsolutePath().normalize();
    }

    @Override
    public CompletableFuture<InstanceHandle> create(DungeonDefinition definition) {
        CompletableFuture<InstanceHandle> result = new CompletableFuture<>();
        if (definition == null) {
            result.completeExceptionally(new IllegalArgumentException("Missing dungeon definition"));
            return result;
        }
        if (!BOUNDS.contains(definition.spawn())) {
            result.completeExceptionally(new IllegalArgumentException("Spawn is outside instance bounds"));
            return result;
        }

        String worldName = newInstanceName(definition.id());
        Path target = worldContainer.resolve(worldName).normalize();
        try {
            scheduler.runAsync(() -> {
                try {
                    TemplateCopier.copy(worldContainer, definition.template(), worldName);
                } catch (Exception e) {
                    result.completeExceptionally(e);
                    return;
                }
                scheduler.runGlobal(() -> loadWorld(worldName, target, result));
            });
        } catch (RuntimeException e) {
            result.completeExceptionally(e);
        }
        return result;
    }

    @Override
    public CompletableFuture<Void> teardown(InstanceHandle handle) {
        CompletableFuture<Void> result = new CompletableFuture<>();
        if (handle == null || !PathSafety.isInstanceName(handle.worldName())) {
            result.completeExceptionally(new IllegalArgumentException("Invalid instance handle"));
            return result;
        }
        String worldName = handle.worldName();
        Path target = worldContainer.resolve(worldName).normalize();
        try {
            scheduler.runGlobal(() -> {
                World world = Bukkit.getWorld(worldName);
                if (world != null && !Bukkit.unloadWorld(world, false)) {
                    result.completeExceptionally(new IOException("Could not unload world: " + worldName));
                    return;
                }
                scheduler.runAsync(() -> {
                    try {
                        GeneratedInstanceCleaner.deleteGeneratedIfExists(worldContainer, target);
                        result.complete(null);
                    } catch (Exception e) {
                        result.completeExceptionally(e);
                    }
                });
            });
        } catch (RuntimeException e) {
            result.completeExceptionally(e);
        }
        return result;
    }

    @Override
    public void sweep() {
        try {
            scheduler.runAsync(this::sweepAsync);
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Could not schedule instance sweep", e);
        }
    }

    private void sweepAsync() {
        List<Path> candidates = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(worldContainer)) {
            for (Path child : stream) {
                if (PathSafety.isDeletableInstance(worldContainer, child)) {
                    candidates.add(child);
                }
            }
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Could not enumerate instance worlds", e);
            return;
        }
        if (candidates.isEmpty()) {
            return;
        }
        scheduler.runGlobal(() -> {
            List<Path> stale = new ArrayList<>();
            for (Path candidate : candidates) {
                if (Bukkit.getWorld(candidate.getFileName().toString()) == null) {
                    stale.add(candidate);
                }
            }
            if (stale.isEmpty()) {
                return;
            }
            scheduler.runAsync(() -> {
                int removed = 0;
                for (Path candidate : stale) {
                    try {
                        if (GeneratedInstanceCleaner.deleteGeneratedIfExists(worldContainer, candidate)) {
                            removed++;
                        }
                    } catch (IOException e) {
                        plugin.getLogger().log(Level.WARNING,
                                "Could not remove stale instance: " + candidate.getFileName(), e);
                    }
                }
                if (removed > 0) {
                    plugin.getLogger().info("Removed " + removed + " stale dungeon instance world(s).");
                }
            });
        });
    }

    private void loadWorld(String worldName, Path target, CompletableFuture<InstanceHandle> result) {
        try {
            World world = Bukkit.createWorld(new WorldCreator(worldName));
            if (world == null) {
                throw new IOException("World creation returned null: " + worldName);
            }
            try {
                world.setAutoSave(false);
                Path actual = world.getWorldFolder().toPath().toAbsolutePath().normalize();
                if (!actual.equals(target.toRealPath())) {
                    throw new IOException("World folder does not match the copied instance: " + worldName);
                }
            } catch (Exception e) {
                Bukkit.unloadWorld(world, false);
                throw e;
            }
            result.complete(new InstanceHandle(worldName, worldName, InstanceOrigin.ZERO, BOUNDS));
        } catch (Exception e) {
            result.completeExceptionally(e);
            deleteAfterFailure(target);
        }
    }

    private void deleteAfterFailure(Path target) {
        try {
            scheduler.runAsync(() -> {
                try {
                    GeneratedInstanceCleaner.deleteGeneratedIfExists(worldContainer, target);
                } catch (IOException e) {
                    plugin.getLogger().log(Level.WARNING, "Could not remove failed instance", e);
                }
            });
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Could not schedule failed instance cleanup", e);
        }
    }

    private static String newInstanceName(String dungeonId) {
        String suffix = UUID.randomUUID().toString().replace("-", "")
                .substring(0, 8).toLowerCase(Locale.ROOT);
        return "sdng_" + dungeonId + "_" + suffix;
    }
}
