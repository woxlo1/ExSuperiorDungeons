package io.github.woxlo1.exsuperiordungeons.core.party;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.security.SecureRandom;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

/** Covers join-code format, uniqueness and collision retry. */
class JoinCodeGeneratorTest {

    @Test
    void generatesShortUnambiguousCodes() {
        JoinCodeGenerator generator = new JoinCodeGenerator();
        Set<String> codes = new HashSet<>();

        for (int i = 0; i < 1000; i++) {
            String code = generator.next(codes);
            assertTrue(code.matches("[A-HJ-NP-Z2-9]{6}"), code);
            codes.add(code);
        }

        assertEquals(1000, codes.size());
    }

    @Test
    void retriesWhenTheGeneratedCodeIsAlreadyUsed() {
        AtomicInteger draws = new AtomicInteger();
        SecureRandom forced = new SecureRandom() {
            @Override
            public int nextInt(int bound) {
                return draws.getAndIncrement() < 6 ? 0 : 1;
            }
        };
        JoinCodeGenerator generator = new JoinCodeGenerator(forced);
        Set<String> used = new HashSet<>();

        String first = generator.next(used);
        used.add(first);
        String second = generator.next(used);

        assertEquals("AAAAAA", first);
        assertEquals("BBBBBB", second);
        assertNotEquals(first, second);
    }
}
