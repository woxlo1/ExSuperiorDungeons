package io.github.woxlo1.exsuperiordungeons.core.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LocaleResolverTest {

    @Test
    void prefersPlayerLocale() {
        assertEquals("ja_JP", LocaleResolver.resolve("ja-JP", "en_US"));
    }

    @Test
    void fallsBackToServerDefault() {
        assertEquals("en_US", LocaleResolver.resolve("fr_FR", "en_US"));
        assertEquals("ja_JP", LocaleResolver.resolve(null, "ja_JP"));
    }

    @Test
    void fallsBackToEnUs() {
        assertEquals("en_US", LocaleResolver.resolve(null, null));
        assertEquals("en_US", LocaleResolver.resolve("  ", "unknown"));
    }
}
