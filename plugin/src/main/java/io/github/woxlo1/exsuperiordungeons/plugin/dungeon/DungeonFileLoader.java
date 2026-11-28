package io.github.woxlo1.exsuperiordungeons.plugin.dungeon;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import io.github.woxlo1.exsuperiordungeons.core.dungeon.DungeonDefinition;
import io.github.woxlo1.exsuperiordungeons.core.dungeon.DungeonParseResult;
import io.github.woxlo1.exsuperiordungeons.core.dungeon.DungeonParser;
import io.github.woxlo1.exsuperiordungeons.core.dungeon.ValidationCode;
import io.github.woxlo1.exsuperiordungeons.core.dungeon.ValidationError;
import io.github.woxlo1.exsuperiordungeons.core.safety.PathSafety;

/** Reads dungeon YAML from the plugin data folder into the core parser contract. */
public final class DungeonFileLoader {

    /** One parsed file and its source name for actionable validation output. */
    public record LoadedDungeon(String file, DungeonParseResult result) {
    }

    private final Path directory;

    public DungeonFileLoader(Path directory) {
        this.directory = directory.toAbsolutePath().normalize();
    }

    /** Loads every regular, non-symlink YAML file in the dungeon directory. */
    public List<LoadedDungeon> loadAll() {
        List<LoadedDungeon> loaded = new ArrayList<>();
        if (!Files.isDirectory(directory)) {
            return loaded;
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory)) {
            for (Path file : stream) {
                if (isYamlFile(file)) {
                    loaded.add(loadOne(file));
                }
            }
        } catch (IOException e) {
            loaded.add(failure("<directory>", ValidationCode.INVALID_YAML));
        }
        return loaded;
    }

    /** Loads one named file. Missing, unsafe or non-YAML names yield an empty result. */
    public Optional<LoadedDungeon> loadFile(String name) {
        if (name == null || name.isBlank() || name.contains("/") || name.contains("\\")) {
            return Optional.empty();
        }
        String fileName = name.endsWith(".yml") || name.endsWith(".yaml") ? name : name + ".yml";
        Path file = directory.resolve(fileName).toAbsolutePath().normalize();
        if (!directory.equals(file.getParent()) || !isYamlFile(file)) {
            return Optional.empty();
        }
        return Optional.of(loadOne(file));
    }

    /** Finds the first valid definition with the requested id. */
    public Optional<DungeonDefinition> findById(String id) {
        for (LoadedDungeon loaded : loadAll()) {
            Optional<DungeonDefinition> definition = loaded.result().definition();
            if (definition.isPresent() && definition.orElseThrow().id().equals(id)) {
                return definition;
            }
        }
        return Optional.empty();
    }

    private LoadedDungeon loadOne(Path file) {
        String name = file.getFileName().toString();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(reader);
            return new LoadedDungeon(name, DungeonParser.parse(name, root(yaml)));
        } catch (Exception e) {
            return failure(name, ValidationCode.INVALID_YAML);
        }
    }

    private static LoadedDungeon failure(String file, ValidationCode code) {
        DungeonParseResult result = DungeonParseResult.failure(
                List.of(new ValidationError(file, "<root>", code)));
        return new LoadedDungeon(file, result);
    }

    private static Map<String, Object> root(YamlConfiguration yaml) {
        Map<String, Object> root = new HashMap<>();
        for (String key : new String[] {"schema-version", "id", "display-name", "template"}) {
            if (yaml.contains(key)) {
                root.put(key, yaml.get(key));
            }
        }
        section(root, yaml, "spawn");
        section(root, yaml, "party");
        section(root, yaml, "run");
        return root;
    }

    private static void section(Map<String, Object> root, YamlConfiguration yaml, String key) {
        ConfigurationSection values = yaml.getConfigurationSection(key);
        if (values != null) {
            root.put(key, values.getValues(false));
        } else if (yaml.contains(key)) {
            root.put(key, yaml.get(key));
        }
    }

    private static boolean isYamlFile(Path file) {
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(file)) {
            return false;
        }
        String name = file.getFileName().toString();
        if (!name.endsWith(".yml") && !name.endsWith(".yaml")) {
            return false;
        }
        String base = name.substring(0, name.lastIndexOf('.'));
        return PathSafety.isSafeSegment(base);
    }
}
