package io.github.woxlo1.exsuperiordungeons.plugin.game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;

import org.junit.jupiter.api.Test;

/** Covers the boss bar's pure remaining-time formatting. */
class RunBarTest {

    @Test
    void formatsRemainingTimeAsMinutesAndSeconds() {
        assertEquals("0:00", RunBar.formatRemaining(Duration.ZERO));
        assertEquals("0:09", RunBar.formatRemaining(Duration.ofSeconds(9)));
        assertEquals("1:05", RunBar.formatRemaining(Duration.ofSeconds(65)));
        assertEquals("10:00", RunBar.formatRemaining(Duration.ofMinutes(10)));
    }

    @Test
    void clampsNegativeTime() {
        assertEquals("0:00", RunBar.formatRemaining(Duration.ofSeconds(-5)));
    }
}
