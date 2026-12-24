package io.github.capibr.licenseplate;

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

    private static final List<Integer> LETTER = List.of(0, 25);
    private static final List<Integer> DIGIT = List.of(0, 9);

    @Test
    void generatesValidMercosulPlates() {
        for (int i = 0; i < 500; i++) {
            String value = LicensePlate.generate();
            assertTrue(value.matches("[A-Z]{3}[0-9][A-Z][0-9]{2}"), value);
            assertEquals("mercosul", LicensePlate.validate(value).meta().pattern(), value);
        }
    }

    @Test
    void generatesValidOldPlates() {
        for (int i = 0; i < 500; i++) {
            String value = LicensePlate.generateOld();
            assertTrue(value.matches("[A-Z]{3}[0-9]{4}"), value);
            assertEquals("old", LicensePlate.validate(value).meta().pattern(), value);
            assertTrue(LicensePlate.generateOld(true).matches("[A-Z]{3}-[0-9]{4}"));
            assertTrue(LicensePlate.generateOld(false).matches("[A-Z]{3}[0-9]{4}"));
        }
    }

    @Test
    void drawsLettersAndDigitsInOrder() {
        List<List<Integer>> calls = draw(1, 17, 0, 1, 0, 2, 3);
        assertEquals("BRA1A23", LicensePlate.generate());
        assertEquals(List.of(LETTER, LETTER, LETTER, DIGIT, LETTER, DIGIT, DIGIT), calls);
        draw(25, 25, 25, 9, 25, 9, 9);
        assertEquals("ZZZ9Z99", LicensePlate.generate());
    }

    @Test
    void drawsADigitInTheFifthPositionOfAnOldPlate() {
        List<List<Integer>> calls = draw(0, 1, 2, 1, 2, 3, 4);
        assertEquals("ABC1234", LicensePlate.generateOld());
        assertEquals(List.of(LETTER, LETTER, LETTER, DIGIT, DIGIT, DIGIT, DIGIT), calls);
        draw(0, 1, 2, 1, 2, 3, 4);
        assertEquals("ABC-1234", LicensePlate.generateOld(true));
    }

    @Test
    void aSeededSourceRepeatsTheSameNumbers() {
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        List<String> first = IntStream.range(0, 5).mapToObj(i -> LicensePlate.generate()).toList();
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        assertEquals(first, IntStream.range(0, 5).mapToObj(i -> LicensePlate.generate()).toList());
    }
}
