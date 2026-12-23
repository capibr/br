package io.github.capibr.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntBinaryOperator;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class RandomSourceTest {
    @AfterEach
    void restoreSource() {
        RandomSource.useSource(null);
    }

    /** Uma fonte que devolve {@code numbers} em ordem e registra os intervalos pedidos. */
    private static List<int[]> draw(int... numbers) {
        List<int[]> calls = new ArrayList<>();
        RandomSource.useSource((min, max) -> {
            calls.add(new int[] {min, max});
            return numbers[calls.size() - 1];
        });
        return calls;
    }

    @Test
    void randomIntStaysInTheInclusiveRangeAndReachesBothEnds() {
        Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < 2000; i++) {
            int n = RandomSource.randomInt(0, 9);
            assertTrue(n >= 0 && n <= 9);
            seen.add(n);
        }
        assertEquals(IntStream.rangeClosed(0, 9).boxed().collect(Collectors.toSet()), seen);
    }

    @Test
    void randomIntWithASingleValueRange() {
        assertEquals(4, RandomSource.randomInt(4, 4));
        assertEquals(-7, RandomSource.randomInt(-7, -7));
    }

    @Test
    void randomIntReachesTheEndsOfTheIntRange() {
        assertEquals(
                Integer.MAX_VALUE, RandomSource.randomInt(Integer.MAX_VALUE, Integer.MAX_VALUE));
        assertEquals(
                Integer.MIN_VALUE, RandomSource.randomInt(Integer.MIN_VALUE, Integer.MIN_VALUE));
    }

    @Test
    void randomIntRejectsAnEmptyRange() {
        assertThrows(IllegalArgumentException.class, () -> RandomSource.randomInt(5, 4));
    }

    @Test
    void randomIntAsksTheSource() {
        List<int[]> calls = draw(42);
        assertEquals(42, RandomSource.randomInt(3, 7));
        assertEquals(1, calls.size());
        assertEquals(List.of(3, 7), List.of(calls.get(0)[0], calls.get(0)[1]));
    }

    @Test
    void useSourceNullRestoresTheDefault() {
        RandomSource.useSource((min, max) -> 42);
        RandomSource.useSource(null);
        Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            seen.add(RandomSource.randomInt(0, 1));
        }
        assertEquals(Set.of(0, 1), seen);
    }

    @Test
    void aSeededSourceRepeatsTheSameNumbers() {
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(7)::nextDouble));
        String first = RandomSource.randomDigits(20);
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(7)::nextDouble));
        assertEquals(first, RandomSource.randomDigits(20));
    }

    @Test
    void randomDigitsReturnsExactlyLengthDigits() {
        assertTrue(RandomSource.randomDigits(9).matches("[0-9]{9}"));
        assertEquals(1, RandomSource.randomDigits(1).length());
        assertEquals("", RandomSource.randomDigits(0));
    }

    @Test
    void randomDigitsKeepsThePrefix() {
        String value = RandomSource.randomDigits(8, "78");
        assertTrue(value.matches("78[0-9]{6}"));
        assertEquals("78", RandomSource.randomDigits(2, "78"));
        assertEquals("78", RandomSource.randomDigits(1, "78"));
    }

    @Test
    void randomDigitsDrawsEachDigitWithRandomInt0To9() {
        List<int[]> calls = new ArrayList<>();
        RandomSource.useSource((min, max) -> {
            calls.add(new int[] {min, max});
            return calls.size();
        });
        assertEquals("71234", RandomSource.randomDigits(5, "7"));
        assertEquals(4, calls.size());
        for (int[] call : calls) {
            assertEquals(List.of(0, 9), List.of(call[0], call[1]));
        }
    }

    @Test
    void withSourceRunsWithTheSourceAndRestoresThePreviousOne() {
        IntBinaryOperator outer = (min, max) -> 1;
        RandomSource.useSource(outer);
        String inner = RandomSource.withSource((min, max) -> 5, () -> RandomSource.randomDigits(3));
        assertEquals("555", inner);
        assertEquals("111", RandomSource.randomDigits(3));
    }

    @Test
    void withSourceRestoresThePreviousSourceWhenTheActionThrows() {
        RandomSource.useSource((min, max) -> 2);
        IllegalStateException e =
                assertThrows(
                        IllegalStateException.class,
                        () ->
                                RandomSource.withSource(
                                        (min, max) -> 9,
                                        () -> {
                                            throw new IllegalStateException(
                                                    String.valueOf(RandomSource.randomInt(0, 9)));
                                        }));
        assertEquals("9", e.getMessage());
        assertEquals(2, RandomSource.randomInt(0, 9));
    }

    @Test
    void withSourceNullUsesTheDefaultForTheCall() {
        RandomSource.useSource((min, max) -> 2);
        AtomicInteger calls = new AtomicInteger();
        Set<Integer> seen =
                RandomSource.withSource(
                        null,
                        () -> {
                            Set<Integer> out = new HashSet<>();
                            for (int i = 0; i < 200; i++) {
                                calls.incrementAndGet();
                                out.add(RandomSource.randomInt(0, 1));
                            }
                            return out;
                        });
        assertEquals(Set.of(0, 1), seen);
        assertEquals(200, calls.get());
        assertEquals(2, RandomSource.randomInt(0, 1));
    }

    @Test
    void fromUnitIntervalFollowsTheTypeScriptSteps() {
        double[] next = {0.0, 0.5, 0.999999, 0.5, 0.25};
        AtomicInteger i = new AtomicInteger();
        IntBinaryOperator source = RandomSource.fromUnitInterval(() -> next[i.getAndIncrement()]);

        assertEquals(3, source.applyAsInt(3, 7));
        assertEquals(5, source.applyAsInt(3, 7));
        assertEquals(7, source.applyAsInt(3, 7));
        // max - min + 1 é calculado sem estouro de int, como fazem os números de JavaScript.
        assertEquals(0, source.applyAsInt(Integer.MIN_VALUE, Integer.MAX_VALUE));
        assertEquals(-5, source.applyAsInt(-6, -3));
    }

    @Test
    void fromUnitIntervalGivesTheSameSourceToUseSource() {
        IntBinaryOperator source = RandomSource.fromUnitInterval(() -> 0.0);
        RandomSource.useSource(source);
        assertEquals(10, RandomSource.randomInt(10, 20));
    }
}
