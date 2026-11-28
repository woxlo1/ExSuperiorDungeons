package io.github.woxlo1.exsuperiordungeons.platform.detect;

/**
 * Detects Folia by the presence of a Folia-only server class. The class name is
 * a string so this module still compiles against the oldest supported Paper API.
 */
public final class PlatformDetector {

    private static final String FOLIA_MARKER = "io.papermc.paper.threadedregions.RegionizedServer";

    private PlatformDetector() {
    }

    /** Returns the detected platform. Unknown failures fail closed at the caller. */
    public static Platform detect() {
        try {
            Class.forName(FOLIA_MARKER, false, PlatformDetector.class.getClassLoader());
            return Platform.FOLIA;
        } catch (ClassNotFoundException e) {
            return Platform.PAPER;
        } catch (LinkageError e) {
            return Platform.UNKNOWN;
        }
    }
}
