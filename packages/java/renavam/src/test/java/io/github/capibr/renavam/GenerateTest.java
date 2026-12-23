package io.github.capibr.renavam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.capibr.core.RandomSource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class GenerateTest {
    @AfterEach
    void restoreSource() {
        RandomSource.useSource(null);
    }

    /** Faz a fonte de sorteio devolver {@code numbers} em ordem; devolve os intervalos pedidos. */
    private static List<List<Integer>> draw(int... numbers) {
        List<List<Integer>> calls = new ArrayList<>();
        RandomSource.useSource((min, max) -> {
            calls.add(List.of(min, max));
            return numbers[calls.size() - 1];
        });
        return calls;
    }

    private static int[] repeat(int n, int times) {
        return IntStream.generate(() -> n).limit(times).toArray();
    }

    private static int[] concat(int[] a, int... b) {
        return IntStream.concat(IntStream.of(a), IntStream.of(b)).toArray();
    }

    private static List<List<Integer>> digits(int count) {
        return Collections.nCopies(count, List.of(0, 9));
    }

    @Test
    void generatesValidNumbers() {
        for (int i = 0; i < 500; i++) {
            String value = Renavam.generate();
            assertTrue(value.matches("[0-9]{11}"), value);
            assertTrue(Renavam.isValid(value), value);
        }
    }

    @Test
    void appendsTheCheckDigitToTheDrawnBase() {
        List<List<Integer>> calls = draw(6, 0, 3, 9, 0, 9, 0, 8, 5, 5);
        assertEquals("60390908553", Renavam.generate());
        assertEquals(digits(10), calls);
    }

    @Test
    void drawsAgainWhenTheBaseIsOneDigitRepeated() {
        List<List<Integer>> calls = draw(concat(repeat(4, 10), 6, 0, 3, 9, 0, 9, 0, 8, 5, 5));
        assertEquals("60390908553", Renavam.generate());
        assertEquals(20, calls.size());
    }

    @Test
    void keepsABaseWhereOnlySomeDigitsRepeat() {
        List<List<Integer>> calls = draw(0, 0, 1, 0, 0, 0, 0, 0, 0, 1);
        assertEquals("00100000010", Renavam.generate());
        assertEquals(10, calls.size());
    }

    @Test
    void aSeededSourceRepeatsTheSameNumbers() {
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        List<String> first = IntStream.range(0, 5).mapToObj(i -> Renavam.generate()).toList();
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        assertEquals(first, IntStream.range(0, 5).mapToObj(i -> Renavam.generate()).toList());
    }
}
