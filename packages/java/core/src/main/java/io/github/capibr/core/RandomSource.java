package io.github.capibr.core;

import java.security.SecureRandom;
import java.util.function.DoubleSupplier;
import java.util.function.IntBinaryOperator;
import java.util.function.Supplier;

/**
 * Random helpers shared by document generators.
 *
 * <p>Intended for producing test fixtures, not a cryptographic source of identifiers. Every
 * generator of the Capibr packages draws through {@link #randomInt(int, int)}, in the same order
 * and with the same ranges as the TypeScript, PHP and Python generators, so the same numbers give
 * the same documents in every language. The source is one per JVM, as in the other languages
 * (Python's {@code use_source}, PHP's {@code Random::useSource()}): replace it in tests, not in
 * concurrent production code.
 */
public final class RandomSource {
    private static final SecureRandom SYSTEM = new SecureRandom();

    private static volatile IntBinaryOperator source;

    private RandomSource() {}

    /**
     * Returns a random integer in the inclusive range [{@code min}, {@code max}].
     *
     * @param min the lowest value
     * @param max the highest value, not below {@code min}
     * @return the number the current source gives
     */
    public static int randomInt(int min, int max) {
        IntBinaryOperator current = source;
        return current == null
                ? (int) SYSTEM.nextLong(min, (long) max + 1)
                : current.applyAsInt(min, max);
    }

    /**
     * Returns a string of {@code length} random digits.
     *
     * @param length how many digits
     * @return the digits
     */
    public static String randomDigits(int length) {
        return randomDigits(length, "");
    }

    /**
     * Returns a string of {@code length} random digits, keeping a fixed prefix: only the positions
     * after the prefix are drawn, one {@code randomInt(0, 9)} each.
     *
     * @param length the total length, prefix included
     * @param prefix the fixed start
     * @return the prefix followed by the drawn digits
     */
    public static String randomDigits(int length, String prefix) {
        StringBuilder out = new StringBuilder(prefix);
        for (int i = prefix.length(); i < length; i++) {
            out.append(randomInt(0, 9));
        }
        return out.toString();
    }

    /**
     * Replaces the number source behind {@link #randomInt(int, int)}; {@code null} restores the
     * default, which draws from {@link SecureRandom}.
     *
     * <p>Pass a function of ({@code min}, {@code max}) that returns fixed numbers in tests, or a
     * seeded generator to make generation repeatable: {@code
     * RandomSource.useSource(RandomSource.fromUnitInterval(new java.util.Random(42)::nextDouble))}.
     *
     * @param newSource the source, or {@code null} for the default
     */
    public static void useSource(IntBinaryOperator newSource) {
        source = newSource;
    }

    /**
     * Runs {@code action} with every draw taken from {@code newSource}, and restores the source
     * that was there before, even when {@code action} throws.
     *
     * @param <T> what {@code action} returns
     * @param newSource the source for the length of the call, or {@code null} for the default
     * @param action what to run
     * @return what {@code action} returned
     */
    public static <T> T withSource(IntBinaryOperator newSource, Supplier<T> action) {
        IntBinaryOperator previous = source;
        source = newSource;
        try {
            return action.get();
        } finally {
            source = previous;
        }
    }

    /**
     * Turns a supplier of numbers in [0, 1) into a source, with the steps of the TypeScript {@code
     * randomInt()}: {@code min + floor(next * (max - min + 1))}. Fed with the same numbers as
     * {@code Math.random()} in TypeScript, it gives the same draws.
     *
     * @param next a supplier of numbers from 0 (inclusive) to 1 (exclusive)
     * @return a source for {@link #useSource(IntBinaryOperator)}
     */
    public static IntBinaryOperator fromUnitInterval(DoubleSupplier next) {
        return (min, max) ->
                (int) (min + Math.floor(next.getAsDouble() * ((double) max - min + 1)));
    }
}
