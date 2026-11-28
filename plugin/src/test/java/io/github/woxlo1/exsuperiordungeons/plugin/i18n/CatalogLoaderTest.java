package io.github.woxlo1.exsuperiordungeons.plugin.i18n;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.lang.reflect.Field;
import java.util.Map;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import io.github.woxlo1.exsuperiordungeons.core.i18n.MessageKeys;

/** Guards the runtime lookup shape, not just the source-file path shape. */
class CatalogLoaderTest {

    @Test
    void flattensEveryReferencedKeyInBothCatalogs() throws IllegalAccessException {
        for (String locale : new String[] {"en_US", "ja_JP"}) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(
                    new File("src/main/resources/lang", locale + ".yml"));
            Map<String, String> catalog = CatalogLoader.flatten(yaml);

            for (Field field : MessageKeys.class.getFields()) {
                assertTrue(catalog.containsKey((String) field.get(null)),
                        locale + " runtime catalog missing " + field.get(null));
            }
            assertTrue(catalog.get(MessageKeys.PREFIX).contains("ExSD"));
        }
    }
}
