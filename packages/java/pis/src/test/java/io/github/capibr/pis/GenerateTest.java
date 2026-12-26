package io.github.capibr.pis;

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
            String value = Pis.generate();
            assertTrue(value.matches("[0-9]{11}"), value);
            assertTrue(Pis.isValid(value), value);
        }
    }

    @Test
    void honorsTheFormattedFlag() {
        for (int i = 0; i < 50; i++) {
            String value = Pis.generate(true);
            assertTrue(value.matches("[0-9]{3}\\.[0-9]{5}\\.[0-9]{2}-[0-9]"), value);
            assertTrue(Pis.isValid(value), value);
            assertTrue(Pis.generate(false).matches("[0-9]{11}"));
        }
    }

    @Test
    void formatsTheGeneratedNumberWhenAsked() {
        draw(3, 2, 9, 9, 5, 0, 6, 1, 5, 8);
        assertEquals("329.95061.58-9", Pis.generate(true));
    }

    @Test
    void appendsTheCheckDigitToTheDrawnBase() {
        List<List<Integer>> calls = draw(3, 2, 9, 9, 5, 0, 6, 1, 5, 8);
        assertEquals("32995061589", Pis.generate());
        assertEquals(digits(10), calls);
    }

    @Test
    void drawsAgainWhenTheBaseIsOneDigitRepeated() {
        List<List<Integer>> calls = draw(concat(repeat(4, 10), 3, 2, 9, 9, 5, 0, 6, 1, 5, 8));
        assertEquals("32995061589", Pis.generate());
        assertEquals(20, calls.size());
    }

    @Test
    void keepsABaseWhereOnlySomeDigitsRepeat() {
        List<List<Integer>> calls = draw(0, 0, 0, 0, 0, 0, 0, 0, 0, 1);
        assertEquals("00000000019", Pis.generate());
        assertEquals(10, calls.size());
    }

    @Test
    void aSeededSourceRepeatsTheSameNumbers() {
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        List<String> first = IntStream.range(0, 5).mapToObj(i -> Pis.generate()).toList();
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        assertEquals(first, IntStream.range(0, 5).mapToObj(i -> Pis.generate()).toList());
    }
}
