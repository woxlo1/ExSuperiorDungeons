package io.github.woxlo1.exsuperiordungeons.core.i18n;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/**
 * Renders catalog keys through MiniMessage. Chat messages receive the configured
 * prefix automatically; other renderings (boss bars, titles, action bars) do not.
 */
public final class MessageService {

    private final Map<String, Map<String, String>> catalogs;
    private final String serverDefault;
    private final MiniMessage miniMessage;

    /**
     * @param catalogs locale tag to message key to MiniMessage template
     * @param serverDefault configured default locale tag
     */
    public MessageService(Map<String, Map<String, String>> catalogs, String serverDefault) {
        Map<String, Map<String, String>> copy = new HashMap<>();
        for (Map.Entry<String, Map<String, String>> entry : catalogs.entrySet()) {
            copy.put(entry.getKey(), Collections.unmodifiableMap(new HashMap<>(entry.getValue())));
        }
        this.catalogs = Collections.unmodifiableMap(copy);
        this.serverDefault = serverDefault;
        this.miniMessage = MiniMessage.miniMessage();
    }

    /** Renders a message without the chat prefix. */
    public Component render(String key, String playerLocale, TagResolver... resolvers) {
        return miniMessage.deserialize(template(key, playerLocale), resolvers);
    }

    /** Renders a chat message with the configured prefix. */
    public Component renderChat(String key, String playerLocale, TagResolver... resolvers) {
        String prefix = lookup(LocaleResolver.FALLBACK, MessageKeys.PREFIX);
        return miniMessage.deserialize(prefix + template(key, playerLocale), resolvers);
    }

    private String template(String key, String playerLocale) {
        String locale = LocaleResolver.resolve(playerLocale, serverDefault);
        Map<String, String> catalog = catalogs.get(locale);
        if (catalog != null && catalog.containsKey(key)) {
            return catalog.get(key);
        }
        Map<String, String> fallback = catalogs.get(LocaleResolver.FALLBACK);
        if (fallback != null && fallback.containsKey(key)) {
            return fallback.get(key);
        }
        throw new IllegalArgumentException("Missing message key in en_US catalog: " + key);
    }

    private String lookup(String locale, String key) {
        Map<String, String> catalog = catalogs.get(locale);
        if (catalog == null || !catalog.containsKey(key)) {
            throw new IllegalArgumentException("Missing message key in en_US catalog: " + key);
        }
        return catalog.get(key);
    }
}
