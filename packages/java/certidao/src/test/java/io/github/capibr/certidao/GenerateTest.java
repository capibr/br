package io.github.capibr.certidao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.capibr.core.RandomSource;
import java.time.Year;
import java.time.ZoneOffset;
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

    private static List<List<Integer>> digits(int count) {
        return Collections.nCopies(count, List.of(0, 9));
    }

    /** Os dígitos de {@code value}, um sorteio cada. */
    private static int[] digitsOf(String value) {
        return value.chars().map(c -> c - '0').toArray();
    }

    private static int[] parts(int year, int book) {
        return IntStream.concat(
                        IntStream.concat(
                                IntStream.of(digitsOf("001883")), IntStream.of(year, book)),
                        IntStream.of(digitsOf("000180500000566")))
                .toArray();
    }

    @Test
    void generatesValidNumbers() {
        for (int i = 0; i < 500; i++) {
            String value = Certidao.generate();
            assertTrue(value.matches("[0-9]{32}"), value);
            assertTrue(Certidao.validate(value).meta().type() != null, value);
            int year = Integer.parseInt(value.substring(10, 14));
            assertTrue(year >= 1976 && year <= Year.now(ZoneOffset.UTC).getValue(), value);
        }
    }

    @Test
    void drawsEachPartInOrder() {
        List<List<Integer>> calls = draw(parts(1987, 0));
        assertEquals("00188301551987100018050000056665", Certidao.generate());
        List<List<Integer>> expected = new ArrayList<>(digits(6));
        expected.add(List.of(1976, Year.now(ZoneOffset.UTC).getValue()));
        expected.add(List.of(0, 5));
        expected.addAll(digits(15));
        assertEquals(expected, calls);
    }

    @Test
    void drawsEveryBookType() {
        String books = "123457";
        for (int i = 0; i < books.length(); i++) {
            draw(parts(1987, i));
            assertEquals(books.charAt(i), Certidao.generate().charAt(14));
        }
    }

    @Test
    void aSeededSourceRepeatsTheSameNumbers() {
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        List<String> first = IntStream.range(0, 5).mapToObj(i -> Certidao.generate()).toList();
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        assertEquals(first, IntStream.range(0, 5).mapToObj(i -> Certidao.generate()).toList());
    }
}
