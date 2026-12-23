package io.github.capibr.businessdays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class DiasUteisTest {
    private static LocalDate d(int year, int month, int day) {
        return LocalDate.of(year, month, day);
    }

    private static BusinessDayOptions uf(String uf) {
        return BusinessDayOptions.defaults().withUf(uf);
    }

    private static BusinessDayOptions optional() {
        return BusinessDayOptions.defaults().withOptional(true);
    }

    private static void assertMessage(String message, Runnable call) {
        assertEquals(message, assertThrows(IllegalArgumentException.class, call::run).getMessage());
    }

    @Test
    void constants() {
        assertEquals(1950, DiasUteis.MIN_YEAR);
        assertEquals(9999, DiasUteis.MAX_YEAR);
    }

    @Test
    void closesWeekendsAndHolidays() {
        assertTrue(DiasUteis.isBusinessDay("2026-12-23"));
        assertFalse(DiasUteis.isBusinessDay("2026-12-25"));
        assertFalse(DiasUteis.isBusinessDay("2026-12-26"));
        assertFalse(DiasUteis.isBusinessDay("2026-12-27"));
        assertTrue(DiasUteis.isBusinessDay("2026-12-28"));
        for (int day = 2; day <= 8; day++) {
            assertEquals(day < 7, DiasUteis.isBusinessDay(d(2026, 3, day)), "day " + day);
        }
    }

    @Test
    void closesOptionalDaysOffOnlyWhenAsked() {
        assertTrue(DiasUteis.isBusinessDay("2026-02-17"));
        assertTrue(DiasUteis.isBusinessDay("2026-02-17", BusinessDayOptions.defaults()));
        assertFalse(DiasUteis.isBusinessDay("2026-02-17", optional()));
        assertFalse(DiasUteis.isBusinessDay(d(2026, 2, 17), optional()));
    }

    @Test
    void closesTheStateHolidaysOfTheUf() {
        assertFalse(DiasUteis.isBusinessDay("2026-07-09", uf("SP")));
        assertFalse(DiasUteis.isBusinessDay(d(2026, 7, 9), uf("sp")));
        assertTrue(DiasUteis.isBusinessDay("2026-07-09", uf(null)));
        assertTrue(DiasUteis.isBusinessDay("2026-07-09"));
        assertThrows(
                IllegalArgumentException.class,
                () -> DiasUteis.isBusinessDay("2026-07-09", uf("ZZ")));
        // Um fim de semana fecha antes de o estado ser lido.
        assertFalse(DiasUteis.isBusinessDay("2026-07-11", uf("ZZ")));
    }

    @Test
    void takesALocalDate() {
        assertFalse(DiasUteis.isBusinessDay(d(2026, 12, 25)));
        assertTrue(DiasUteis.isBusinessDay(d(2026, 12, 24)));
    }

    @Test
    void movesForwardAndBackward() {
        assertEquals(d(2026, 12, 24), DiasUteis.addBusinessDays("2026-12-23", 1));
        assertEquals(d(2026, 12, 28), DiasUteis.addBusinessDays("2026-12-23", 2));
        assertEquals(d(2026, 12, 24), DiasUteis.addBusinessDays("2026-12-28", -1));
        assertEquals(d(2026, 12, 23), DiasUteis.addBusinessDays("2026-12-28", -2));
        assertEquals(d(2026, 12, 26), DiasUteis.addBusinessDays("2026-12-26", 0));
        assertEquals(d(2026, 12, 24), DiasUteis.addBusinessDays(d(2026, 12, 23), 1));
        assertEquals(d(2026, 12, 22), DiasUteis.addBusinessDays(d(2026, 12, 23), -1));
    }

    @Test
    void addClosesWhatTheOptionsClose() {
        assertEquals(d(2026, 7, 10), DiasUteis.addBusinessDays("2026-07-08", 1, uf("SP")));
        assertEquals(d(2026, 7, 10), DiasUteis.addBusinessDays(d(2026, 7, 8), 1, uf("SP")));
        assertEquals(d(2026, 2, 18), DiasUteis.addBusinessDays("2026-02-13", 1, optional()));
    }

    @Test
    void stopsAtTheEndsOfTheCalendar() {
        assertEquals(d(9999, 12, 31), DiasUteis.addBusinessDays("9999-12-30", 1));
        assertMessage(
                "The year must be between 1950 and 9999, got 10000.",
                () -> DiasUteis.addBusinessDays("9999-12-30", 2));
        assertEquals(d(1950, 1, 2), DiasUteis.addBusinessDays("1950-01-03", -1));
        assertMessage(
                "The year must be between 1950 and 9999, got 1949.",
                () -> DiasUteis.addBusinessDays("1950-01-02", -1));
        assertMessage(
                "The year must be between 1950 and 9999, got 10000.",
                () -> DiasUteis.addBusinessDays("9999-12-30", Integer.MAX_VALUE));
        assertMessage(
                "The year must be between 1950 and 9999, got 1949.",
                () -> DiasUteis.addBusinessDays("1950-01-02", Integer.MIN_VALUE));
    }

    @Test
    void businessDaysBetween() {
        assertEquals(1, DiasUteis.businessDaysBetween("2026-12-23", "2026-12-24"));
        assertEquals(2, DiasUteis.businessDaysBetween("2026-12-23", "2026-12-28"));
        assertEquals(-2, DiasUteis.businessDaysBetween("2026-12-28", "2026-12-23"));
        assertEquals(-1, DiasUteis.businessDaysBetween("2026-12-26", "2026-12-24"));
        assertEquals(0, DiasUteis.businessDaysBetween("2026-12-24", "2026-12-26"));
        assertEquals(0, DiasUteis.businessDaysBetween("2026-12-23", "2026-12-23"));
        assertEquals(0, DiasUteis.businessDaysBetween("2026-12-27", "2026-12-26"));
        assertEquals(1, DiasUteis.businessDaysBetween("2026-07-08", "2026-07-10", uf("SP")));
        assertEquals(1, DiasUteis.businessDaysBetween("2026-02-13", "2026-02-18", optional()));
        assertEquals(2, DiasUteis.businessDaysBetween(d(2026, 12, 23), d(2026, 12, 28)));
        assertEquals(1, DiasUteis.businessDaysBetween(d(2026, 7, 8), d(2026, 7, 10), uf("SP")));
    }

    @Test
    void betweenUndoesAdd() {
        LocalDate start = d(2026, 12, 20);
        for (int n = -30; n <= 30; n++) {
            LocalDate end = DiasUteis.addBusinessDays(start, n, uf("RJ").withOptional(true));
            assertEquals(n, DiasUteis.businessDaysBetween(start, end, uf("RJ").withOptional(true)));
        }
    }

    @Test
    void defaultsKeepOptionalDaysOffOpen() {
        assertEquals(d(2026, 2, 16), DiasUteis.addBusinessDays("2026-02-13", 1));
        assertEquals(3, DiasUteis.businessDaysBetween("2026-02-13", "2026-02-18"));
        assertEquals(d(2026, 2, 16), DiasUteis.nextBusinessDay("2026-02-13"));
    }

    @Test
    void nextBusinessDay() {
        assertEquals(d(2026, 12, 24), DiasUteis.nextBusinessDay("2026-12-23"));
        assertEquals(d(2026, 12, 28), DiasUteis.nextBusinessDay("2026-12-24"));
        assertEquals(d(2026, 12, 28), DiasUteis.nextBusinessDay(d(2026, 12, 24)));
        assertEquals(d(2026, 7, 10), DiasUteis.nextBusinessDay("2026-07-08", uf("SP")));
        assertEquals(d(2026, 7, 10), DiasUteis.nextBusinessDay(d(2026, 7, 8), uf("SP")));
        assertEquals(d(2026, 2, 18), DiasUteis.nextBusinessDay("2026-02-13", optional()));
    }

    @Test
    void parsesDates() {
        assertTrue(DiasUteis.isBusinessDay("1950-01-02"));
        assertFalse(DiasUteis.isBusinessDay("9999-12-25"));
        assertTrue(DiasUteis.isBusinessDay("9999-12-31"));
        assertTrue(DiasUteis.isBusinessDay("2024-02-29"));
        assertMessage(
                "Expected a date as yyyy-mm-dd, got \"2026-4-21\".",
                () -> DiasUteis.isBusinessDay("2026-4-21"));
        for (String value :
                List.of(
                        "x2026-04-21",
                        "2026-04-21x",
                        "2026-04-21\n",
                        "2026-04-2\u0661",
                        "2026/04/21")) {
            assertThrows(
                    IllegalArgumentException.class, () -> DiasUteis.isBusinessDay(value), value);
        }
        for (String value :
                List.of(
                        "2026-02-29",
                        "2026-00-01",
                        "2026-13-01",
                        "2026-01-00",
                        "2026-01-32",
                        "2026-04-31")) {
            assertMessage(value + " is not a calendar date.", () -> DiasUteis.isBusinessDay(value));
        }
        assertTrue(DiasUteis.isBusinessDay("2026-01-30"));
        assertTrue(DiasUteis.isBusinessDay("2026-12-31"));
        assertTrue(DiasUteis.isBusinessDay("2026-04-30"));
        for (String value : List.of("1949-12-30", "0000-01-03")) {
            assertMessage(
                    "The year must be between 1950 and 9999, got "
                            + Integer.parseInt(value.substring(0, 4))
                            + ".",
                    () -> DiasUteis.isBusinessDay(value));
        }
        // O ano é conferido antes do fim de semana.
        assertMessage(
                "The year must be between 1950 and 9999, got 1949.",
                () -> DiasUteis.isBusinessDay("1949-12-31"));
        assertMessage(
                "The year must be between 1950 and 9999, got 1949.",
                () -> DiasUteis.isBusinessDay(d(1949, 12, 31)));
        assertMessage(
                "The year must be between 1950 and 9999, got 10000.",
                () -> DiasUteis.isBusinessDay(d(10000, 1, 1)));
        assertMessage(
                "The year must be between 1950 and 9999, got 1949.",
                () -> DiasUteis.businessDaysBetween(d(2026, 1, 1), d(1949, 12, 31)));
        assertMessage(
                "The year must be between 1950 and 9999, got 1949.",
                () -> DiasUteis.businessDaysBetween("1949-12-31", "2026-01-01"));
        for (Runnable call :
                List.<Runnable>of(
                        () -> DiasUteis.isBusinessDay((String) null),
                        () -> DiasUteis.isBusinessDay((LocalDate) null),
                        () -> DiasUteis.addBusinessDays((String) null, 1),
                        () -> DiasUteis.addBusinessDays((LocalDate) null, 1),
                        () -> DiasUteis.businessDaysBetween(null, d(2026, 1, 1)),
                        () -> DiasUteis.businessDaysBetween(d(2026, 1, 1), null),
                        () -> DiasUteis.nextBusinessDay((String) null),
                        () -> DiasUteis.nextBusinessDay((LocalDate) null))) {
            assertMessage("Expected a yyyy-mm-dd string or a LocalDate.", call);
        }
    }

    @Test
    void optionsAreRequired() {
        assertThrows(
                NullPointerException.class, () -> DiasUteis.addBusinessDays("2026-01-02", 1, null));
        assertThrows(
                NullPointerException.class,
                () -> DiasUteis.businessDaysBetween("2026-01-02", "2026-01-02", null));
    }

    @Test
    void options() {
        assertEquals(new BusinessDayOptions(null, false), BusinessDayOptions.defaults());
        assertEquals(new BusinessDayOptions("SP", true), uf("SP").withOptional(true));
        assertEquals(
                new BusinessDayOptions("SP", false),
                new BusinessDayOptions("SP", true).withOptional(false));
        assertEquals(
                new BusinessDayOptions(null, true),
                new BusinessDayOptions("SP", true).withUf(null));
    }
}
