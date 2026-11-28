package io.github.woxlo1.exsuperiordungeons.plugin.i18n;

import java.util.HashMap;
import java.util.Map;

import org.bukkit.configuration.file.YamlConfiguration;

/** Flattens bundled YAML catalogs into the dotted keys MessageService expects. */
public final class CatalogLoader {

    private CatalogLoader() {
    }

    /**
     * Bukkit treats a dotted key such as {@code admin.validate.ok} as nested
     * paths. {@code getKeys(false)} therefore returns only {@code admin}, which
     * made every dotted message fail at runtime. Collect leaf values instead.
     */
    public static Map<String, String> flatten(YamlConfiguration yaml) {
        Map<String, String> catalog = new HashMap<>();
        for (Map.Entry<String, Object> entry : yaml.getValues(true).entrySet()) {
            if (entry.getValue() instanceof String value) {
                catalog.put(entry.getKey(), value);
            }
        }
        return catalog;
    }
}
