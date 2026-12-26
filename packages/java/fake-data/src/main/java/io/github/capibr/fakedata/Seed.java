package io.github.capibr.fakedata;

import java.util.function.LongSupplier;

/**
 * Sorteios com semente (interno). Todo gerador dos pacotes da Capibr sorteia pelo {@code
 * RandomSource.randomInt()} de {@code capibr-core}; aqui ele é alimentado pela sequência Mulberry32
 * da semente, transformada num número em [0, 1) como o {@code Math.random()} de TypeScript o daria,
 * para que uma semente dê os mesmos sorteios, e os mesmos dados, em toda linguagem.
 */
final class Seed {
    /** A maior semente: acima dela, um número de JavaScript perde dígitos. */
    static final long MAX_SEED = 9_007_199_254_740_991L;

    /** 2^32, que transforma um número de 32 bits sem sinal num número em [0, 1). */
    static final double TWO_TO_THE_32 = 4_294_967_296.0;

    private Seed() {}

    /**
     * Mulberry32: a função que dá o próximo número de 32 bits sem sinal da sequência iniciada por
     * {@code seed} (tomada módulo 2^32).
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

    /** Confere que {@code seed} é um inteiro que toda linguagem guarda sem perda. */
    static long check(long seed) {
        if (seed < -MAX_SEED || seed > MAX_SEED) {
            throw new IllegalArgumentException(
                    "fake-data: the seed must be an integer from -" + MAX_SEED + " to " + MAX_SEED);
        }
        return seed;
    }
}
