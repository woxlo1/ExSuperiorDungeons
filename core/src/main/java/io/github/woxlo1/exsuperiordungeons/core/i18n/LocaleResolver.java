package io.github.woxlo1.exsuperiordungeons.core.i18n;

import java.util.Locale;

/** Resolves a locale tag using player locale, then server default, then en_US. */
public final class LocaleResolver {

    public static final String FALLBACK = "en_US";

    private LocaleResolver() {
    }

    /**
     * Returns a supported locale tag. Unsupported or null inputs are skipped.
     *
     * @param playerLocale the player's client locale, or null
     * @param serverDefault the configured server default locale, or null
     */
    public static String resolve(String playerLocale, String serverDefault) {
        String player = normalize(playerLocale);
        if (isSupported(player)) {
            return player;
        }
        String server = normalize(serverDefault);
        if (isSupported(server)) {
            return server;
        }
        return FALLBACK;
    }

    private static String normalize(String tag) {
        if (tag == null || tag.trim().isEmpty()) {
            return "";
        }
        return tag.trim().replace('-', '_').replace("__", "_");
    }

    private static boolean isSupported(String tag) {
        return FALLBACK.equals(tag) || "ja_JP".equals(tag);
    }

    /** Returns the normalized tag for logging and catalog lookup. */
    public static String normalizeTag(String tag) {
        String normalized = normalize(tag);
        return normalized.isEmpty() ? FALLBACK : normalized.toLowerCase(Locale.ROOT);
    }
}
