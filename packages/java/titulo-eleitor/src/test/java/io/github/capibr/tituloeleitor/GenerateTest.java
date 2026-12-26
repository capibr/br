package io.github.capibr.tituloeleitor;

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

    @Test
    void generatesValidNumbers() {
        for (int i = 0; i < 500; i++) {
            String value = TituloEleitor.generate();
            assertTrue(value.matches("[0-9]{12}"), value);
            assertTrue(TituloEleitor.isValid(value), value);
            int uf = Integer.parseInt(value.substring(8, 10));
            assertTrue(uf >= 1 && uf <= 28, value);
        }
    }

    @Test
    void drawsTheSerialThenTheStateCode() {
        List<List<Integer>> calls = draw(12345678, 1);
        assertEquals("123456780191", TituloEleitor.generate());
        assertEquals(List.of(List.of(1, 99999999), List.of(1, 28)), calls);
        draw(1, 4);
        assertEquals("000000010493", TituloEleitor.generate());
        draw(99999999, 28);
        assertEquals("999999992801", TituloEleitor.generate());
    }

    @Test
    void aSeededSourceRepeatsTheSameNumbers() {
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        List<String> first = IntStream.range(0, 5).mapToObj(i -> TituloEleitor.generate()).toList();
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        assertEquals(first, IntStream.range(0, 5).mapToObj(i -> TituloEleitor.generate()).toList());
    }
}
