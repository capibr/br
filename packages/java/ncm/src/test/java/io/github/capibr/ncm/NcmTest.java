package io.github.capibr.ncm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class NcmTest {
    private static final List<String> TRIMMED = List.of(" ", "\t", "\n", "\r", "\0", "\u000B");

    private static List<String> codes(List<NcmInfo> found) {
        return found.stream().map(NcmInfo::code).toList();
    }

    @Test
    void takesOffTheCharactersOfPhpTrimAtEitherEnd() {
        for (String edge : TRIMMED) {
            assertTrue(Ncm.isValid(edge + "01012100"), edge);
            assertTrue(Ncm.isValid("0101.21.00" + edge), edge);
            assertTrue(Ncm.isValid(edge + edge + "0101.21.00" + edge + edge), edge);
            assertFalse(Ncm.isValid("0101" + edge + "2100"), edge);
        }
    }

    @Test
    void keepsOtherCharactersAtTheEnds() {
        for (String edge :
                List.of("\f", "\u00a0", "\u2003", "\ufeff", "\u0085", "\u2028", "-", ".", "x")) {
            assertFalse(Ncm.isValid(edge + "01012100"), edge);
            assertFalse(Ncm.isValid("01012100" + edge), edge);
        }
        assertFalse(Ncm.isValid("01012100 \u0085"));
    }

    @Test
    void takesDigitsOnlyOrTheDottedMaskOfTheTable() {
        assertEquals(Optional.of("01"), Ncm.format("01"));
        assertEquals(Optional.of("0101"), Ncm.format("0101"));
        assertEquals(Optional.of("0101.2"), Ncm.format("01012"));
        assertEquals(Optional.of("0101.2"), Ncm.format("0101.2"));
        assertEquals(Optional.of("0101.21"), Ncm.format("010121"));
        assertEquals(Optional.of("0101.21"), Ncm.format("0101.21"));
        assertEquals(Optional.of("0101.21.1"), Ncm.format("0101211"));
        assertEquals(Optional.of("0101.21.1"), Ncm.format("0101.21.1"));
        assertEquals(Optional.of("0101.21.00"), Ncm.format("01012100"));
        assertEquals(Optional.of("0101.21.00"), Ncm.format("0101.21.00"));
        for (String bad :
                List.of(
                        "0",
                        "010",
                        "010121000",
                        "0101.",
                        "01.01",
                        "0101.21.",
                        "01012.100",
                        "0.101",
                        "01012100\n0",
                        "\u0660\u0661\u0660\u0661\u0662\u0661\u0660\u0660",
                        "\uff10\uff11\uff10\uff11\uff12\uff11\uff10\uff10")) {
            assertEquals(Optional.empty(), Ncm.format(bad), bad);
        }
    }

    @Test
    void answersNoForNull() {
        assertFalse(Ncm.isValid(null));
        assertEquals(Optional.empty(), Ncm.find(null));
        assertEquals(Optional.empty(), Ncm.format(null));
        assertEquals(Optional.empty(), Ncm.chapter(null));
        assertFalse(Ncm.isValidOn(null, "2024-01-01"));
        assertEquals(List.of(), Ncm.search(null));
    }

    @Test
    void isValidAcceptsAn8DigitCodeOfTheTableOnly() {
        assertTrue(Ncm.isValid("01012100"));
        assertTrue(Ncm.isValid("97069000"));
        assertFalse(Ncm.isValid("01012101"));
        assertFalse(Ncm.isValid("02071200"));
        for (String level : List.of("01", "0101", "01012", "010229", "0102291")) {
            assertTrue(Ncm.find(level).isPresent(), level);
            assertFalse(Ncm.isValid(level), level);
        }
    }

    @Test
    void findAnswersTheItemWithItsStartDateAndTheItemsAboveIt() {
        NcmInfo found = Ncm.find("0207.12.10").orElseThrow();
        assertEquals("02071210", found.code());
        assertEquals("0207.12.10", found.formatted());
        assertEquals("Com miudezas", found.description());
        assertEquals(LocalDate.of(2023, 4, 1), found.startDate());
        assertEquals(
                List.of("02", "0207", "02071", "020712"),
                found.hierarchy().stream().map(NcmItem::code).toList());
        assertEquals(
                new NcmItem("02071", "0207.1", "De aves da espécie Gallus domesticus:"),
                found.hierarchy().get(2));
        assertEquals(
                Map.of(
                        "code", "020712",
                        "formatted", "0207.12",
                        "description", "Não cortadas em pedaços, congeladas"),
                found.hierarchy().get(3).toMap());
        assertEquals(
                List.of("code", "formatted", "description"),
                List.copyOf(found.hierarchy().get(3).toMap().keySet()));
        Map<String, Object> chapter = Ncm.find("01").orElseThrow().toMap();
        assertEquals(
                List.of("code", "formatted", "description", "startDate", "hierarchy"),
                List.copyOf(chapter.keySet()));
        assertEquals("2022-04-01", chapter.get("startDate"));
        assertEquals(List.of(), chapter.get("hierarchy"));
        assertEquals(
                List.of(Map.of("code", "01", "formatted", "01", "description", "Animais vivos.")),
                Ncm.find("0101").orElseThrow().toMap().get("hierarchy"));
    }

    @Test
    void valueObjectsAreImmutable() {
        NcmInfo found = Ncm.find("01012100").orElseThrow();
        assertThrows(UnsupportedOperationException.class, () -> found.hierarchy().clear());
        assertThrows(UnsupportedOperationException.class, () -> found.toMap().clear());
        assertThrows(
                UnsupportedOperationException.class,
                () -> found.hierarchy().get(0).toMap().clear());
        assertThrows(UnsupportedOperationException.class, () -> Ncm.search("cavalos").clear());
        assertThrows(NullPointerException.class, () -> new NcmInfo("01", "01", "x", null, null));
    }

    @Test
    void chapterAnswersTheChapterOfAWellFormedCode() {
        assertEquals(
                Optional.of(new NcmItem("01", "01", "Animais vivos.")), Ncm.chapter("0101.21.99"));
        assertEquals("97", Ncm.chapter("97").orElseThrow().code());
        assertEquals(Optional.empty(), Ncm.chapter("7701.00.00"));
        assertEquals(Optional.empty(), Ncm.chapter("9999"));
        assertEquals(Optional.empty(), Ncm.chapter("0"));
        assertEquals(Optional.empty(), Ncm.chapter(""));
    }

    @Test
    void searchMatchesEveryWordInCodeOrder() {
        assertEquals(
                List.of("01012100", "01012900", "01013000", "01019000"),
                codes(Ncm.search("cavalos")));
        assertEquals(List.of("01012100"), codes(Ncm.search("cavalos raca pura")));
        assertEquals(List.of("01012100", "01012900"), codes(Ncm.search("cavalos", 2)));
        assertEquals(List.of(Ncm.find("01012100").orElseThrow()), Ncm.search("cavalos", 1));
    }

    @Test
    void searchSplitsWordsOnEachAsciiWhitespaceCharacter() {
        for (String space : List.of("\t", "\n", "\u000B", "\f", "\r", " ", "  ")) {
            assertEquals(List.of("01012100"), codes(Ncm.search("cavalos" + space + "pura")), space);
        }
        assertEquals(List.of(), Ncm.search("cavalos\u00a0pura"));
    }

    @Test
    void searchIgnoresCaseAndAccents() {
        List<String> coffee = codes(Ncm.search("cafe torrado", 50));
        assertEquals(12, coffee.size());
        assertEquals(coffee, codes(Ncm.search("CAFÉ TORRADO", 50)));
        assertEquals(coffee, codes(Ncm.search("cafe\u0301 torrado", 50)));
    }

    @Test
    void searchLeavesTheChapterOut() {
        assertEquals(List.of(), Ncm.search("floricultura"));
    }

    @Test
    void searchReturns20CodesByDefaultAndStopsAtTheLimit() {
        assertEquals(20, Ncm.search("outros").size());
        assertEquals(21, Ncm.search("outros", 21).size());
        assertEquals(9, Ncm.search("reprodutores raca pura", 50).size());
        assertEquals(9, Ncm.search("reprodutores raca pura", 9).size());
    }

    @Test
    void searchAnswersNothingForATextWithNoWordsOrNoMatch() {
        for (String text : List.of("", " ", " \t\n", "\u0301", "zzzz", "cavalos zzzz")) {
            assertEquals(List.of(), Ncm.search(text), text);
        }
    }

    @Test
    void searchRejectsALimitBelow1() {
        for (int limit : new int[] {0, -1, Integer.MIN_VALUE}) {
            IllegalArgumentException error =
                    assertThrows(
                            IllegalArgumentException.class, () -> Ncm.search("cavalos", limit));
            assertEquals(
                    "The limit must be a positive integer, got " + limit + ".", error.getMessage());
        }
        assertEquals(1, Ncm.search("cavalos", 1).size());
    }

    @Test
    void isValidOnReadsTheCurrentTableFromTheStartDate() {
        assertFalse(Ncm.isValidOn("02071210", "2023-03-31"));
        assertTrue(Ncm.isValidOn("02071210", "2023-04-01"));
        assertTrue(Ncm.isValidOn("01012100", "2022-04-01"));
        assertTrue(Ncm.isValidOn("01012100", "9999-12-31"));
    }

    @Test
    void isValidOnReadsTheEndedPeriodsBothEndsIncluded() {
        assertTrue(Ncm.isValidOn("02071200", "2022-04-01"));
        assertTrue(Ncm.isValidOn("02071200", "2023-03-31"));
        assertFalse(Ncm.isValidOn("02071200", "2023-04-01"));
        assertTrue(Ncm.isValidOn("0207.12.00", "2022-12-31"));
    }

    @Test
    void isValidOnAnswersFalseForACodeThatIsNotAn8DigitCode() {
        for (String code : List.of("0101", "01", "0101.21", "")) {
            assertFalse(Ncm.isValidOn(code, "2024-01-01"), code);
        }
    }

    @Test
    void isValidOnTakesALocalDate() {
        assertTrue(Ncm.isValidOn("02071210", LocalDate.of(2023, 4, 1)));
        assertFalse(Ncm.isValidOn("02071210", LocalDate.of(2023, 3, 31)));
        assertTrue(Ncm.isValidOn("02071200", LocalDate.of(2023, 3, 31)));
    }

    @Test
    void isValidOnRejectsADateBefore20220401() {
        assertMessage("The history starts on 2022-04-01, got 2022-03-31.", "2022-03-31");
        IllegalArgumentException error =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> Ncm.isValidOn("01012100", LocalDate.of(999, 1, 1)));
        assertEquals("The history starts on 2022-04-01, got 0999-01-01.", error.getMessage());
    }

    @Test
    void isValidOnRejectsAStringThatIsNotACalendarDate() {
        assertMessage("Expected a date as yyyy-mm-dd, got \"2024-1-01\".", "2024-1-01");
        assertMessage("Expected a date as yyyy-mm-dd, got \"2024-01-01\n\".", "2024-01-01\n");
        for (String text :
                List.of("2023-02-29", "2024-04-31", "2024-13-01", "2024-00-10", "2024-01-00")) {
            assertMessage(text + " is not a calendar date.", text);
        }
        for (String text : List.of("2024-02-29", "2024-04-30", "2024-12-31", "2024-01-01")) {
            assertTrue(Ncm.isValidOn("01012100", text), text);
        }
    }

    @Test
    void isValidOnRejectsNullAndAYearPast9999() {
        assertMessage("Expected a yyyy-mm-dd string or a LocalDate.", null);
        IllegalArgumentException error =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> Ncm.isValidOn("01012100", (LocalDate) null));
        assertEquals("Expected a yyyy-mm-dd string or a LocalDate.", error.getMessage());
        error =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> Ncm.isValidOn("01012100", LocalDate.of(10000, 1, 1)));
        assertEquals("Expected a date as yyyy-mm-dd, got \"+10000-01-01\".", error.getMessage());
    }

    @Test
    void isValidOnChecksTheDateBeforeTheCode() {
        assertThrows(IllegalArgumentException.class, () -> Ncm.isValidOn("abc", "2021-01-01"));
    }

    private static void assertMessage(String message, String date) {
        IllegalArgumentException error =
                assertThrows(IllegalArgumentException.class, () -> Ncm.isValidOn("01012100", date));
        assertEquals(message, error.getMessage());
    }
}
