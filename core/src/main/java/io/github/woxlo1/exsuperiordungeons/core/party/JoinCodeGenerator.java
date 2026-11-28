package io.github.woxlo1.exsuperiordungeons.core.party;

import java.security.SecureRandom;
import java.util.Set;

/** Generates short, unambiguous join codes that never repeat within a used set. */
public final class JoinCodeGenerator {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int LENGTH = 6;

    private final SecureRandom random;

    public JoinCodeGenerator() {
        this(new SecureRandom());
    }

    public JoinCodeGenerator(SecureRandom random) {
        if (random == null) {
            throw new IllegalArgumentException("Missing random source");
        }
        this.random = random;
    }

    /**
     * Returns a code not present in {@code used}. The loop is unbounded because the
     * project has no artificial cap on parties; collisions only require another draw.
     */
    public String next(Set<String> used) {
        Set<String> taken = used == null ? Set.of() : used;
        while (true) {
            StringBuilder code = new StringBuilder(LENGTH);
            for (int i = 0; i < LENGTH; i++) {
                code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
            }
            String value = code.toString();
            if (!taken.contains(value)) {
                return value;
            }
        }
    }
}
