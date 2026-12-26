package io.github.capibr.cnpj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ValidationResult;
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

    /** Índice de cada caractere de {@code chars} em 0-9A-Z. */
    private static int[] indexes(String chars) {
        return chars.chars().map(Cnpj.ALPHABET::indexOf).toArray();
    }

    private static int[] repeat(int n, int times) {
        return IntStream.generate(() -> n).limit(times).toArray();
    }

    private static int[] concat(int[] a, int... b) {
        return IntStream.concat(IntStream.of(a), IntStream.of(b)).toArray();
    }

    @Test
    void generatesValidNumericNumbers() {
        for (int i = 0; i < 500; i++) {
            String value = Cnpj.generate();
            ValidationResult result = Cnpj.validate(value);
            assertTrue(value.matches("[0-9]{14}"), value);
            assertTrue(result.valid(), value);
            assertFalse(result.meta().isAlphanumeric());
        }
    }

    @Test
    void generatesValidAlphanumericNumbersWithALetter() {
        for (int i = 0; i < 500; i++) {
            String value = Cnpj.generateAlphanumeric();
            ValidationResult result = Cnpj.validate(value);
            assertTrue(value.matches("[0-9A-Z]{12}[0-9]{2}"), value);
            assertTrue(result.valid(), value);
            assertTrue(result.meta().isAlphanumeric());
        }
    }

    @Test
    void honorsTheFormattedFlag() {
        for (int i = 0; i < 50; i++) {
            String value = Cnpj.generate(true);
            assertTrue(value.matches("[0-9]{2}\\.[0-9]{3}\\.[0-9]{3}/[0-9]{4}-[0-9]{2}"), value);
            assertTrue(Cnpj.isValid(value));
            String alpha = Cnpj.generateAlphanumeric(true);
            assertTrue(
                    alpha.matches("[0-9A-Z]{2}\\.[0-9A-Z]{3}\\.[0-9A-Z]{3}/[0-9A-Z]{4}-[0-9]{2}"),
                    alpha);
            assertTrue(Cnpj.isValid(alpha));
            assertTrue(Cnpj.generate(false).matches("[0-9]{14}"));
            assertTrue(Cnpj.generateAlphanumeric(false).matches("[0-9A-Z]{12}[0-9]{2}"));
        }
    }

    @Test
    void buildsTheCheckDigitsFromTheRandomBase() {
        List<List<Integer>> calls = draw(8, 4, 7, 7, 3, 2, 7, 4, 0, 0, 0, 1);
        assertEquals("84773274000103", Cnpj.generate());
        assertEquals(Collections.nCopies(12, List.of(0, 9)), calls);
    }

    @Test
    void formatsTheGeneratedNumberWhenAsked() {
        draw(8, 4, 7, 7, 3, 2, 7, 4, 0, 0, 0, 1);
        assertEquals("84.773.274/0001-03", Cnpj.generate(true));
    }

    @Test
    void drawsAgainWhenTheNumericBaseIsOneDigitRepeated() {
        List<List<Integer>> calls = draw(concat(repeat(1, 12), 8, 4, 7, 7, 3, 2, 7, 4, 0, 0, 0, 1));
        assertEquals("84773274000103", Cnpj.generate());
        assertEquals(24, calls.size());
    }

    @Test
    void keepsANumericBaseWhereOnlySomeDigitsRepeat() {
        List<List<Integer>> calls = draw(concat(repeat(0, 11), 1));
        assertEquals("00000000000191", Cnpj.generate());
        assertEquals(12, calls.size());
    }

    @Test
    void drawsTheAlphanumericBodyFrom0To9AndAToZ() {
        List<List<Integer>> calls = draw(indexes("12ABC34501DE"));
        assertEquals("12ABC34501DE35", Cnpj.generateAlphanumeric());
        assertEquals(Collections.nCopies(12, List.of(0, 35)), calls);
    }

    @Test
    void formatsTheAlphanumericNumberWhenAsked() {
        draw(indexes("12ABC34501DE"));
        assertEquals("12.ABC.345/01DE-35", Cnpj.generateAlphanumeric(true));
    }

    @Test
    void reachesBothEndsOfTheAlphabet() {
        draw(indexes("Z00000000000"));
        assertEquals("Z0000000000001", Cnpj.generateAlphanumeric());
        draw(repeat(35, 12));
        assertEquals("ZZZZZZZZZZZZ62", Cnpj.generateAlphanumeric());
    }

    @Test
    void drawsAgainWhenTheAlphanumericBodyHasNoLetter() {
        List<List<Integer>> calls = draw(indexes("847732740001A00000000000"));
        assertEquals("A0000000000032", Cnpj.generateAlphanumeric());
        assertEquals(24, calls.size());
    }

    @Test
    void keepsAnAlphanumericBodyWithASingleLetterEvenLast() {
        List<List<Integer>> calls = draw(indexes("00000000000A"));
        String value = Cnpj.generateAlphanumeric();
        assertEquals("00000000000A", value.substring(0, 12));
        assertTrue(Cnpj.isValid(value));
        assertEquals(12, calls.size());
    }

    @Test
    void keepsAnAlphanumericBodyMadeOfOneLetterRepeated() {
        List<List<Integer>> calls = draw(indexes("AAAAAAAAAAAA"));
        assertEquals("AAAAAAAAAAAA45", Cnpj.generateAlphanumeric());
        assertEquals(12, calls.size());
    }

    @Test
    void aSeededSourceRepeatsTheSameNumbers() {
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        List<String> first =
                IntStream.range(0, 5).mapToObj(i -> Cnpj.generateAlphanumeric()).toList();
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        assertEquals(
                first, IntStream.range(0, 5).mapToObj(i -> Cnpj.generateAlphanumeric()).toList());
    }
}
