package io.github.capibr.cep;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.capibr.core.RandomSource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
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
        for (int i = 0; i < 200; i++) {
            String value = Cep.generate();
            assertTrue(value.matches("[0-9]{8}"), value);
            assertTrue(Cep.isValid(value), value);
            String masked = Cep.generate(true);
            assertTrue(masked.matches("[0-9]{5}-[0-9]{3}"), masked);
            assertTrue(Cep.generate(false).matches("[0-9]{8}"));
        }
    }

    @Test
    void drawsEightDigits() {
        List<List<Integer>> calls = draw(7, 8, 0, 4, 8, 0, 1, 0);
        assertEquals("78048010", Cep.generate());
        assertEquals(Collections.nCopies(8, List.of(0, 9)), calls);
        draw(7, 8, 0, 4, 8, 0, 1, 0);
        assertEquals("78048-010", Cep.generate(true));
    }
}
