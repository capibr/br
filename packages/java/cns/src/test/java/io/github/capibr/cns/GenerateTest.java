package io.github.capibr.cns;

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
    void generatesValidProvisionalNumbers() {
        for (int i = 0; i < 500; i++) {
            String value = Cns.generate();
            assertTrue(value.matches("[789][0-9]{14}"), value);
            assertEquals("provisional", Cns.validate(value).meta().type(), value);
            String masked = Cns.generate(true);
            assertTrue(masked.matches("[789][0-9]{2} [0-9]{4} [0-9]{4} [0-9]{4}"), masked);
            assertTrue(Cns.isValid(masked), masked);
            assertTrue(Cns.generate(false).matches("[0-9]{15}"));
        }
    }

    @Test
    void drawsTheLeadingDigitThenThirteenDigitsAndSolvesTheLast() {
        List<List<Integer>> calls = draw(concat(new int[] {7}, repeat(0, 13)));
        assertEquals("700000000000005", Cns.generate());
        List<List<Integer>> expected = new ArrayList<>(List.of(List.of(7, 9)));
        expected.addAll(digits(13));
        assertEquals(expected, calls);
        draw(9, 0, 1, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0);
        assertEquals("901000000100000", Cns.generate());
        draw(concat(new int[] {7}, repeat(0, 13)));
        assertEquals("700 0000 0000 0005", Cns.generate(true));
    }

    @Test
    void drawsAgainWhenTheLastDigitWouldBe10() {
        // 8 * 15 + 1 * 13 = 133, 133 % 11 = 1: o último dígito seria 10, então sorteia de novo.
        List<List<Integer>> calls =
                draw(
                        concat(
                                concat(new int[] {8, 0, 1}, repeat(0, 11)),
                                concat(new int[] {7}, repeat(0, 13))));
        assertEquals("700000000000005", Cns.generate());
        assertEquals(28, calls.size());
    }

    @Test
    void aSeededSourceRepeatsTheSameNumbers() {
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        List<String> first = IntStream.range(0, 5).mapToObj(i -> Cns.generate()).toList();
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        assertEquals(first, IntStream.range(0, 5).mapToObj(i -> Cns.generate()).toList());
    }
}
