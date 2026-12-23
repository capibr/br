package io.github.capibr.ie;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.capibr.core.RandomSource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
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

    @Test
    void generatesValidNumbersForEveryState() {
        for (StateEnum state : StateEnum.values()) {
            Rules.Rule rule = Rules.RULES.get(state);
            java.util.Set<Integer> lengths = new java.util.HashSet<>();
            for (int i = 0; i < 60; i++) {
                String value = Ie.generate(state);
                assertTrue(value.matches("[0-9]+"), value);
                assertTrue(value.startsWith(rule.prefix()), value);
                lengths.add(value.length());
                assertTrue(Ie.isValid(value, state.name()), state + " " + value);
            }
            assertTrue(rule.lengths().containsAll(lengths), state.name());
        }
    }

    @Test
    void drawsEveryLengthOfAStateWithTwo() {
        java.util.Set<Integer> lengths = new java.util.HashSet<>();
        for (int i = 0; i < 200; i++) {
            lengths.add(Ie.generate("RO").length());
        }
        assertEquals(java.util.Set.of(9, 14), lengths);
    }

    @Test
    void drawsTheLengthThenTheDigitsAfterThePrefix() {
        List<List<Integer>> calls = draw(0, 1, 1, 6, 2, 7, 6, 5);
        assertEquals("041162765", Ie.generate("AM"));
        List<List<Integer>> expected = new ArrayList<>(List.of(List.of(0, 0)));
        expected.addAll(digits(7));
        assertEquals(expected, calls);
    }

    @Test
    void drawsAgainUntilTheNumberIsValid() {
        List<List<Integer>> calls = draw(0, 1, 1, 6, 2, 7, 6, 4, 0, 1, 1, 6, 2, 7, 6, 5);
        assertEquals("041162765", Ie.generate(13));
        assertEquals(16, calls.size());
    }

    @Test
    void picksTheLengthFromTheStateLengths() {
        List<List<Integer>> calls = draw(1, 2, 7, 3, 0, 4, 4, 7, 7, 3, 5, 2, 4, 9, 8);
        assertEquals("27304477352498", Ie.generate("ro"));
        assertEquals(List.of(0, 1), calls.get(0));
        draw(0, 1, 1, 6, 2, 7, 6, 5);
        assertEquals("041162765", Ie.generate(StateEnum.AM));
    }

    @Test
    void rejectsAnUnknownState() {
        InvalidStateRuleException e =
                assertThrows(InvalidStateRuleException.class, () -> Ie.generate("XX"));
        assertEquals("ie", e.document());
        assertEquals("", e.normalized());
        assertEquals("ie: unknown_uf", e.getMessage());
    }

    @Test
    void aSeededSourceRepeatsTheSameNumbers() {
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        List<String> first = java.util.Arrays.stream(StateEnum.values()).map(Ie::generate).toList();
        RandomSource.useSource(RandomSource.fromUnitInterval(new Random(2026)::nextDouble));
        assertEquals(first, java.util.Arrays.stream(StateEnum.values()).map(Ie::generate).toList());
    }
}
