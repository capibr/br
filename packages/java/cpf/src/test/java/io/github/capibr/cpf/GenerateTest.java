package io.github.capibr.cpf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.capibr.core.RandomSource;
import java.util.ArrayList;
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

    @Test
    void generatesValidNumbers() {
        for (int i = 0; i < 500; i++) {
            String value = Cpf.generate();
            assertTrue(value.matches("[0-9]{11}"), value);
            assertTrue(Cpf.isValid(value), value);
        }
    }

    @Test
    void honorsTheFormattedFlag() {
        for (int i = 0; i < 50; i++) {
            String value = Cpf.generate(true);
            assertTrue(value.matches("[0-9]{3}\\.[0-9]{3}\\.[0-9]{3}-[0-9]{2}"), value);
            assertTrue(Cpf.isValid(value), value);
            assertTrue(Cpf.generate(false).matches("[0-9]{11}"));
        }
    }

    @Test
    void buildsTheCheckDigitsFromTheRandomBase() {
        List<List<Integer>> calls = draw(5, 2, 9, 9, 8, 2, 2, 4, 7);
        assertEquals("52998224725", Cpf.generate());
        assertEquals(java.util.Collections.nCopies(9, List.of(0, 9)), calls);
    }

    @Test
    void formatsTheGeneratedNumberWhenAsked() {
        draw(5, 2, 9, 9, 8, 2, 2, 4, 7);
        assertEquals("529.982.247-25", Cpf.generate(true));
    }

    @Test
    void drawsAgainWhenTheBaseIsOneDigitRepeated() {
        List<List<Integer>> calls = draw(concat(repeat(1, 9), 5, 2, 9, 9, 8, 2, 2, 4, 7));
        assertEquals("52998224725", Cpf.generate());
        assertEquals(18, calls.size());
    }

    @Test
    void keepsABaseWhereOnlySomeDigitsRepeat() {
        List<List<Integer>> calls = draw(concat(repeat(1, 8), 2));
        String value = Cpf.generate();
        assertEquals("111111112", value.substring(0, 9));
        assertTrue(Cpf.isValid(value));
        assertEquals(9, calls.size());
    }

    @Test
    void aSeededSourceRepeatsTheSameNumbers() {
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        List<String> first = IntStream.range(0, 5).mapToObj(i -> Cpf.generate()).toList();
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        assertEquals(first, IntStream.range(0, 5).mapToObj(i -> Cpf.generate()).toList());
    }
}
