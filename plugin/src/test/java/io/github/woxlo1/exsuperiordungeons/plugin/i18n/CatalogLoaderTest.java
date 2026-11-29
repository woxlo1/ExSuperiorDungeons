package io.github.woxlo1.exsuperiordungeons.plugin.i18n;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.lang.reflect.Field;
import java.util.Map;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import io.github.woxlo1.exsuperiordungeons.core.i18n.MessageKeys;
import io.github.woxlo1.exsuperiordungeons.core.i18n.MessageService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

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
            assertTrue(catalog.get(MessageKeys.COMMAND_HELP_PLAYER).contains("\\<dungeon>"),
                    locale + " help must escape required arguments from MiniMessage tags");
            assertTrue(catalog.get(MessageKeys.COMMAND_HELP_ADMIN).contains("\\<id>"),
                    locale + " admin help must escape required arguments from MiniMessage tags");
        }
    }

    @Test
    void helpRendersBulletListAndHidesAdminCommandsWithoutPermission() {
        Map<String, String> catalog = CatalogLoader.flatten(YamlConfiguration.loadConfiguration(
                new File("src/main/resources/lang", "en_US.yml")));
        MessageService service = new MessageService(Map.of("en_US", catalog), "en_US");

        String denied = renderHelp(service, false);
        assertTrue(denied.startsWith("[ExSD] ExSuperiorDungeons"));
        assertTrue(denied.contains(" • /sdungeon open <dungeon>"));
        assertTrue(denied.contains(" • /sdungeon start"));
        assertTrue(denied.contains("<required> / [optional]"));
        assertFalse(denied.contains("Admin"));
        assertFalse(denied.contains("\\<"));

        String allowed = renderHelp(service, true);
        assertTrue(allowed.contains(" • /sdungeon admin validate [id|file|all]"));
        assertTrue(allowed.contains(" • /sdungeon admin test-instance <id>"));
    }

    private static String renderHelp(MessageService service, boolean admin) {
        Component adminCommands = admin
                ? service.render(MessageKeys.COMMAND_HELP_ADMIN, "en_US")
                : Component.empty();
        Component help = service.renderChat(MessageKeys.COMMAND_HELP, "en_US",
                Placeholder.component("player_commands",
                        service.render(MessageKeys.COMMAND_HELP_PLAYER, "en_US")),
                Placeholder.component("admin_commands", adminCommands));
        return PlainTextComponentSerializer.plainText().serialize(help);
    }
}
