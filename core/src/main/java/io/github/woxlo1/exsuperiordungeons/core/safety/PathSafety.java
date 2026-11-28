package io.github.woxlo1.exsuperiordungeons.core.safety;

import java.nio.file.Path;

/**
 * Decision point for deleting generated instance directories. The implementation
 * and its tests arrive with the instance work in M1; no caller exists yet.
 */
public interface PathSafety {

    /** Returns whether a candidate may be deleted as a generated instance. */
    boolean isDeletableInstance(Path candidate);
}
