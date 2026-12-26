package io.github.capibr.cnh;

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

    @Test
    void generatesValidNumbers() {
        for (int i = 0; i < 500; i++) {
            String value = Cnh.generate();
            assertTrue(value.matches("[0-9]{11}"), value);
            assertTrue(Cnh.isValid(value), value);
        }
    }

    @Test
    void appendsTheCheckDigitsToTheDrawnBase() {
        List<List<Integer>> calls = draw(2, 2, 5, 2, 2, 7, 9, 1, 5);
        assertEquals("22522791508", Cnh.generate());
        assertEquals(Collections.nCopies(9, List.of(0, 9)), calls);
    }

    @Test
    void drawsAgainWhenTheBaseIsOneDigitRepeated() {
        List<List<Integer>> calls = draw(7, 7, 7, 7, 7, 7, 7, 7, 7, 2, 2, 5, 2, 2, 7, 9, 1, 5);
        assertEquals("22522791508", Cnh.generate());
        assertEquals(18, calls.size());
    }

    @Test
    void keepsABaseWhereOnlySomeDigitsRepeat() {
        List<List<Integer>> calls = draw(1, 0, 0, 0, 5, 5, 0, 0, 0);
        assertEquals("10005500000", Cnh.generate());
        assertEquals(9, calls.size());
    }

    @Test
    void aSeededSourceRepeatsTheSameNumbers() {
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        List<String> first = IntStream.range(0, 5).mapToObj(i -> Cnh.generate()).toList();
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        assertEquals(first, IntStream.range(0, 5).mapToObj(i -> Cnh.generate()).toList());
    }
}
