package io.github.capibr.gerador;

import java.util.function.LongSupplier;

/**
 * Seeded draws (internal). Every generator of the Capibr packages draws through {@code
 * RandomSource.randomInt()} of {@code capibr-core}; here it is fed by the Mulberry32 sequence of
 * the seed, turned into a number in [0, 1) as TypeScript's {@code Math.random()} would give it, so
 * one seed gives the same draws, and the same data, in every language.
 */
final class Seed {
    /** The largest seed: beyond it, a JavaScript number loses digits. */
    static final long MAX_SEED = 9_007_199_254_740_991L;

    /** 2^32, which turns an unsigned 32-bit number into one in [0, 1). */
    static final double TWO_TO_THE_32 = 4_294_967_296.0;

    private Seed() {}

    /**
     * Mulberry32: the function that yields the next unsigned 32-bit number of the sequence started
     * by {@code seed} (taken modulo 2^32).
     */
    static LongSupplier sequence(long seed) {
        int[] state = {(int) seed};
        return () -> {
            state[0] += 0x6D2B79F5;
            int s = state[0];
            int t = (s ^ (s >>> 15)) * (s | 1);
            t = (t + ((t ^ (t >>> 7)) * (t | 61))) ^ t;
            return Integer.toUnsignedLong(t ^ (t >>> 14));
        };
    }

    /** Checks that {@code seed} is an integer that every language holds exactly. */
    static long check(long seed) {
        if (seed < -MAX_SEED || seed > MAX_SEED) {
            throw new IllegalArgumentException(
                    "gerador: the seed must be an integer from -" + MAX_SEED + " to " + MAX_SEED);
        }
        return seed;
    }
}
