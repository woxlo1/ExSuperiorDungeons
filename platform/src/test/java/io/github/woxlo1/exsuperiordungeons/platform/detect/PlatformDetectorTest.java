package io.github.woxlo1.exsuperiordungeons.platform.detect;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PlatformDetectorTest {

    @Test
    void detectsPaperWhenFoliaMarkerIsAbsent() {
        assertEquals(Platform.PAPER, PlatformDetector.detect());
    }
}
