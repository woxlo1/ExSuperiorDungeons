package io.github.woxlo1.exsuperiordungeons.core.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashMap;
import java.util.Map;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

import org.junit.jupiter.api.Test;

class MessageServiceTest {

    private static final String PREFIX = "<dark_gray>[<aqua>ExSD</aqua>]</dark_gray> ";

    @Test
    void chatMessagesGetPrefixOnce() {
        MessageService service = service();
        assertEquals("[ExSD] Hello", plain(service.renderChat(MessageKeys.COMMAND_HELP, "en_US")));
    }

    @Test
    void nonChatMessagesHaveNoPrefix() {
        MessageService service = service();
        assertEquals("Hello", plain(service.render(MessageKeys.COMMAND_HELP, "en_US")));
    }

    @Test
    void chatMessagesUseTheResolvedLocalePrefix() {
        Map<String, String> en = new HashMap<>();
        en.put(MessageKeys.PREFIX, PREFIX);
        en.put(MessageKeys.COMMAND_HELP, "Hello");
        Map<String, String> ja = new HashMap<>();
        ja.put(MessageKeys.PREFIX, "[JP] ");
        ja.put(MessageKeys.COMMAND_HELP, "こんにちは");
        Map<String, Map<String, String>> catalogs = new HashMap<>();
        catalogs.put("en_US", en);
        catalogs.put("ja_JP", ja);

        MessageService service = new MessageService(catalogs, "en_US");
        assertEquals("[JP] こんにちは",
                plain(service.renderChat(MessageKeys.COMMAND_HELP, "ja-JP")));
    }

    @Test
    void usesPlayerLocaleWhenAvailable() {
        MessageService service = service();
        assertEquals("こんにちは", plain(service.render(MessageKeys.COMMAND_HELP, "ja-JP")));
    }

    @Test
    void fallsBackToEnglishForUnknownLocale() {
        MessageService service = service();
        assertEquals("Hello", plain(service.render(MessageKeys.COMMAND_HELP, "fr_FR")));
    }

    @Test
    void resolvesPlaceholders() {
        MessageService service = service();
        Component result = service.render(MessageKeys.COMMAND_VERSION, "en_US",
                Placeholder.unparsed("version", "0.1.0"));
        assertEquals("Version 0.1.0", plain(result));
    }

    @Test
    void permissionSegmentsCanBeComposedAsComponents() {
        Map<String, String> en = new HashMap<>();
        en.put(MessageKeys.PREFIX, PREFIX);
        en.put(MessageKeys.COMMAND_HELP, "Main<newline><player><admin>");
        en.put(MessageKeys.COMMAND_HELP_PLAYER, "Player");
        en.put(MessageKeys.COMMAND_HELP_ADMIN, "<newline>Admin");
        Map<String, Map<String, String>> catalogs = new HashMap<>();
        catalogs.put("en_US", en);

        MessageService service = new MessageService(catalogs, "en_US");
        Component player = service.render(MessageKeys.COMMAND_HELP_PLAYER, "en_US");
        Component admin = service.render(MessageKeys.COMMAND_HELP_ADMIN, "en_US");

        assertEquals("Main\nPlayer", plain(service.render(MessageKeys.COMMAND_HELP, "en_US",
                Placeholder.component("player", player),
                Placeholder.component("admin", Component.empty()))));
        assertEquals("Main\nPlayer\nAdmin", plain(service.render(MessageKeys.COMMAND_HELP, "en_US",
                Placeholder.component("player", player),
                Placeholder.component("admin", admin))));
    }

    @Test
    void missingKeyFailsClosed() {
        MessageService service = service();
        assertThrows(IllegalArgumentException.class, () -> service.render("does.not.exist", "en_US"));
    }

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    private static MessageService service() {
        Map<String, String> en = new HashMap<>();
        en.put(MessageKeys.PREFIX, PREFIX);
        en.put(MessageKeys.COMMAND_HELP, "Hello");
        en.put(MessageKeys.COMMAND_VERSION, "Version <version>");
        Map<String, String> ja = new HashMap<>();
        ja.put(MessageKeys.PREFIX, PREFIX);
        ja.put(MessageKeys.COMMAND_HELP, "こんにちは");
        Map<String, Map<String, String>> catalogs = new HashMap<>();
        catalogs.put("en_US", en);
        catalogs.put("ja_JP", ja);
        return new MessageService(catalogs, "en_US");
    }
}
