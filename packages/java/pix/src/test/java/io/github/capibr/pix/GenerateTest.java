package io.github.capibr.pix;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
    void generatesValidKeysOfEachType() {
        for (PixKeyType type : PixKeyType.values()) {
            for (int i = 0; i < 100; i++) {
                String value = Pix.generate(type);
                assertEquals(type.code(), Pix.validate(value).meta().keyType(), value);
            }
        }
    }

    @Test
    void theDefaultIsARandomKey() {
        for (int i = 0; i < 100; i++) {
            String value = Pix.generate();
            assertTrue(
                    value.matches(
                            "[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}"),
                    value);
            assertEquals("evp", Pix.validate(value).meta().keyType());
        }
    }

    @Test
    void cpfAndCnpjKeysComeFromTheirGenerators() {
        draw(5, 2, 9, 9, 8, 2, 2, 4, 7);
        assertEquals("52998224725", Pix.generate(PixKeyType.CPF));
        draw(8, 4, 7, 7, 3, 2, 7, 4, 0, 0, 0, 1);
        assertEquals("84773274000103", Pix.generate(PixKeyType.CNPJ));
    }

    @Test
    void emailKey() {
        List<List<Integer>> calls = draw(1, 2, 3, 4, 5, 6, 7, 8);
        assertEquals("pix12345678@example.com", Pix.generate(PixKeyType.EMAIL));
        assertEquals(digits(8), calls);
    }

    @Test
    void phoneKeyDrawsTheAreaCodeThenEightDigits() {
        List<List<Integer>> calls = draw(0, 8, 7, 6, 5, 4, 3, 2, 1);
        assertEquals("+5511987654321", Pix.generate(PixKeyType.PHONE));
        List<List<Integer>> expected = new ArrayList<>(List.of(List.of(0, 66)));
        expected.addAll(digits(8));
        assertEquals(expected, calls);
        draw(66, 0, 0, 0, 0, 0, 0, 0, 0);
        assertEquals("+5599900000000", Pix.generate(PixKeyType.PHONE));
        draw(33, 0, 0, 0, 0, 0, 0, 0, 0);
        assertEquals("+5555900000000", Pix.generate(PixKeyType.PHONE));
    }

    @Test
    void randomKeyDrawsTheVariantFirst() {
        int[] numbers = concat(new int[] {3}, IntStream.range(0, 16).toArray());
        List<List<Integer>> calls = draw(concat(numbers, IntStream.range(0, 14).toArray()));
        assertEquals("01234567-89ab-4cde-bf01-23456789abcd", Pix.generate(PixKeyType.EVP));
        List<List<Integer>> expected = new ArrayList<>(List.of(List.of(0, 3)));
        expected.addAll(Collections.nCopies(30, List.of(0, 15)));
        assertEquals(expected, calls);
        draw(concat(new int[] {0}, repeat(15, 30)));
        assertEquals("ffffffff-ffff-4fff-8fff-ffffffffffff", Pix.generate());
    }

    @Test
    void rejectsANullType() {
        IllegalArgumentException e =
                assertThrows(IllegalArgumentException.class, () -> Pix.generate(null));
        assertEquals("Unknown PIX key type: null", e.getMessage());
    }

    @Test
    void aSeededSourceRepeatsTheSameKeys() {
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        List<String> first =
                java.util.Arrays.stream(PixKeyType.values()).map(Pix::generate).toList();
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        assertEquals(
                first, java.util.Arrays.stream(PixKeyType.values()).map(Pix::generate).toList());
    }
}
