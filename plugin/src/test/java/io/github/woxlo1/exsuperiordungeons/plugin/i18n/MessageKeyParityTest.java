package io.github.woxlo1.exsuperiordungeons.plugin.i18n;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.lang.reflect.Field;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import io.github.woxlo1.exsuperiordungeons.core.i18n.MessageKeys;

/** Fails when a referenced key is missing or a translation defines an unknown key. */
class MessageKeyParityTest {

    @Test
    void allCatalogsMatchTheCodeKeys() throws IllegalAccessException {
        YamlConfiguration english = load("en_US.yml");
        YamlConfiguration japanese = load("ja_JP.yml");

        assertFalse(english.getKeys(false).isEmpty());
        for (Field field : MessageKeys.class.getFields()) {
            String key = (String) field.get(null);
            assertTrue(english.contains(key), "en_US missing key: " + key);
            assertTrue(japanese.contains(key), "ja_JP missing key: " + key);
        }
        for (String key : japanese.getKeys(false)) {
            assertTrue(english.contains(key), "ja_JP defines unknown key: " + key);
        }
    }

    private static YamlConfiguration load(String name) {
        return YamlConfiguration.loadConfiguration(new File("src/main/resources/lang", name));
    }
}
