package io.github.capibr.paymentcard;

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
    void generatesValidNumbersDetectedAsTheBrand() {
        for (CardBrand brand : CardBrand.values()) {
            for (int i = 0; i < 200; i++) {
                String value = PaymentCard.generate(brand);
                assertTrue(
                        value.matches("[0-9]{" + (brand == CardBrand.AMEX ? 15 : 16) + "}"), value);
                assertEquals(brand.code(), PaymentCard.validate(value).meta().brand(), value);
            }
        }
    }

    @Test
    void visaIsTheDefault() {
        List<List<Integer>> calls = draw(concat(new int[] {0}, repeat(1, 13)));
        assertEquals("4711111111111115", PaymentCard.generate());
        List<List<Integer>> expected = new ArrayList<>(List.of(List.of(0, 2)));
        expected.addAll(digits(13));
        assertEquals(expected, calls);
        draw(concat(new int[] {2}, repeat(9, 13)));
        assertEquals("4999999999999996", PaymentCard.generate(CardBrand.VISA));
    }

    @Test
    void drawsThePrefixThenTheBodyAndAppendsTheLuhnDigit() {
        List<List<Integer>> calls = draw(concat(new int[] {1}, repeat(0, 9)));
        assertEquals("5041750000000000", PaymentCard.generate(CardBrand.ELO));
        List<List<Integer>> expected = new ArrayList<>(List.of(List.of(0, 2)));
        expected.addAll(digits(9));
        assertEquals(expected, calls);
        draw(concat(new int[] {1}, repeat(0, 12)));
        assertEquals("370000000000002", PaymentCard.generate(CardBrand.AMEX));
        calls = draw(concat(new int[] {1}, repeat(0, 9)));
        assertEquals("6370950000000005", PaymentCard.generate(CardBrand.HIPERCARD));
        assertEquals(List.of(0, 1), calls.get(0));
    }

    @Test
    void reachesTheLastPrefix() {
        List<List<Integer>> calls = draw(concat(new int[] {3}, repeat(0, 13)));
        assertTrue(PaymentCard.generate(CardBrand.MASTERCARD).startsWith("54"));
        assertEquals(List.of(0, 3), calls.get(0));
    }

    @Test
    void honorsTheFormattedFlag() {
        draw(concat(new int[] {0}, repeat(1, 13)));
        assertEquals("4711 1111 1111 1115", PaymentCard.generate(CardBrand.VISA, true));
        draw(concat(new int[] {1}, repeat(0, 12)));
        assertEquals("3700 000000 00002", PaymentCard.generate(CardBrand.AMEX, true));
        draw(concat(new int[] {1}, repeat(0, 12)));
        assertEquals("370000000000002", PaymentCard.generate(CardBrand.AMEX, false));
        RandomSource.useSource(null);
        for (int i = 0; i < 50; i++) {
            assertTrue(PaymentCard.isValid(PaymentCard.generate(CardBrand.HIPERCARD, true)));
        }
    }

    @Test
    void rejectsANullBrand() {
        IllegalArgumentException e =
                assertThrows(IllegalArgumentException.class, () -> PaymentCard.generate(null));
        assertEquals("Unknown card brand: null", e.getMessage());
        assertThrows(IllegalArgumentException.class, () -> PaymentCard.generate(null, true));
    }

    @Test
    void aSeededSourceRepeatsTheSameNumbers() {
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        List<String> first =
                java.util.Arrays.stream(CardBrand.values()).map(PaymentCard::generate).toList();
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        assertEquals(
                first,
                java.util.Arrays.stream(CardBrand.values()).map(PaymentCard::generate).toList());
    }
}
