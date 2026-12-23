package io.github.capibr.ie;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class RulesTest {
    @Test
    void weights() {
        assertArrayEquals(new int[] {9, 8, 7, 6, 5, 4, 3, 2}, Rules.descending(8));
        assertArrayEquals(new int[] {2}, Rules.descending(1));
        assertArrayEquals(new int[] {4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2}, Rules.cyclic(11, 9));
        assertArrayEquals(new int[] {3, 2, 11, 10, 9, 8, 7, 6, 5, 4, 3, 2}, Rules.cyclic(12, 11));
        assertArrayEquals(new int[] {3, 2, 7, 6, 5, 4, 3, 2}, Rules.cyclic(8, 7));
    }

    @Test
    void sums() {
        assertEquals(7, Rules.weightedSum("123", new int[] {3, 2}));
        assertEquals(162, Rules.weightedSum("99", new int[] {9, 9}));
        assertEquals(1 + 8 + 1 + 2, Rules.weightedDigitSum("96", new int[] {2, 2}));
        assertEquals(5, Rules.weightedDigitSum("5", new int[] {1}));
    }

    @Test
    void modules() {
        assertEquals(
                List.of(0, 0, 9, 8, 7, 6, 5, 4, 3, 2, 1, 0),
                IntStream.range(0, 12).map(Rules::mod11).boxed().toList());
        assertEquals(
                List.of(1, 0, 9, 8, 7, 6, 5, 4, 3, 2, 1, 1),
                IntStream.range(0, 12).map(Rules::mod11DropTen).boxed().toList());
        assertEquals(
                List.of(0, 9, 8, 7, 6, 5, 4, 3, 2, 1, 0),
                IntStream.range(0, 11).map(Rules::mod10).boxed().toList());
        assertEquals(
                List.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 0, 0),
                IntStream.range(0, 12).map(Rules::spDigit).boxed().toList());
    }

    @Test
    void endsWith() {
        assertTrue(Rules.endsWith("12345", 4, 5));
        assertFalse(Rules.endsWith("12345", 5, 4));
        assertTrue(Rules.endsWith("12345", 5));
    }

    @Test
    void lengthsAndPrefixes() {
        assertEquals(EnumSet.allOf(StateEnum.class), Rules.RULES.keySet());
        Map<String, String> actual = new LinkedHashMap<>();
        Rules.RULES.forEach(
                (state, rule) -> actual.put(state.name(), rule.lengths() + rule.prefix()));
        Map<String, String> expected = new LinkedHashMap<>();
        String[][] table = {
            {"RO", "[9, 14]"}, {"AC", "[13]01"}, {"AM", "[9]04"}, {"RR", "[9]"}, {"PA", "[9]15"},
            {"AP", "[9]03"}, {"TO", "[9, 11]"}, {"MA", "[9]12"}, {"PI", "[9]"}, {"CE", "[9]"},
            {"RN", "[9, 10]20"}, {"PB", "[9]"}, {"PE", "[9, 14]"}, {"AL", "[9]24"}, {"SE", "[9]"},
            {"BA", "[8, 9]"}, {"MG", "[13]"}, {"ES", "[9]"}, {"RJ", "[8]"}, {"SP", "[12]"},
            {"PR", "[10]"}, {"SC", "[9]"}, {"RS", "[10]"}, {"MS", "[9]28"}, {"MT", "[11]"},
            {"GO", "[9]"}, {"DF", "[13]07"}
        };
        for (String[] row : table) {
            expected.put(row[0], row[1]);
        }
        assertEquals(expected, actual);
    }
}
