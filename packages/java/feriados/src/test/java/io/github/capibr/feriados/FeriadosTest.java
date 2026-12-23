package io.github.capibr.feriados;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntFunction;
import org.junit.jupiter.api.Test;

class FeriadosTest {
    private static final LocalDate D2026_01_01 = LocalDate.of(2026, 1, 1);

    private static HolidayOptions uf(String uf) {
        return HolidayOptions.defaults().withUf(uf);
    }

    private static HolidayOptions optional() {
        return HolidayOptions.defaults().withOptional(true);
    }

    private static void assertMessage(String message, Runnable call) {
        assertEquals(message, assertThrows(IllegalArgumentException.class, call::run).getMessage());
    }

    @Test
    void constants() {
        assertEquals(1950, Feriados.MIN_YEAR);
        assertEquals(9999, Feriados.MAX_YEAR);
        assertEquals(27, Feriados.UFS.size());
        List<String> sorted = new ArrayList<>(Feriados.UFS);
        sorted.sort(null);
        assertEquals(sorted, Feriados.UFS);
        assertThrows(UnsupportedOperationException.class, () -> Feriados.UFS.add("XX"));
    }

    @Test
    void listsTheNationalHolidaysOfAYearSorted() {
        List<Holiday> days = Feriados.holidays(2026);
        assertEquals(13, days.size());
        Holiday first =
                new Holiday(
                        D2026_01_01,
                        "Confraternização Universal",
                        HolidayType.NATIONAL,
                        null,
                        "Lei nº 662/1949, art. 1º (redação da Lei nº 10.607/2002)");
        assertEquals(first, days.get(0));
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("date", "2026-01-01");
        map.put("name", "Confraternização Universal");
        map.put("type", "national");
        map.put("uf", null);
        map.put("law", "Lei nº 662/1949, art. 1º (redação da Lei nº 10.607/2002)");
        assertEquals(map, first.toMap());
        assertEquals(List.copyOf(map.keySet()), List.copyOf(first.toMap().keySet()));
        assertThrows(UnsupportedOperationException.class, () -> first.toMap().put("x", 1));
        for (int i = 1; i < days.size(); i++) {
            assertTrue(days.get(i - 1).date().isBefore(days.get(i).date()));
        }
        assertThrows(UnsupportedOperationException.class, () -> days.add(first));
    }

    @Test
    void addsTheHolidaysOfOneStateOnly() {
        List<String> states = new ArrayList<>();
        for (Holiday holiday : Feriados.holidays(2026, "SP")) {
            if (holiday.type() == HolidayType.STATE) {
                states.add(holiday.uf());
            }
        }
        assertEquals(List.of("SP"), states);
        assertEquals(Feriados.holidays(2026), Feriados.holidays(2026, null));
    }

    @Test
    void readsTheUfIgnoringCaseAndWhatTrimRemoves() {
        assertEquals(
                Feriados.holidays(2026, "SP"),
                Feriados.holidays(2026, "\t\n\r\0\u000B sp \u000B\0\r\n\t"));
        assertEquals(Feriados.holidays(2026, "SP"), Feriados.holidays(2026, "Sp"));
        assertEquals(Feriados.holidays(2026, "AC"), Feriados.holidays(2026, "ac"));
        for (String uf : Feriados.UFS) {
            assertEquals(
                    Feriados.holidays(2026, uf),
                    Feriados.holidays(2026, uf.toLowerCase(Locale.ROOT)),
                    uf);
        }
        // GO, MG, PR e SC não têm feriado estadual próprio.
        for (String uf : List.of("GO", "MG", "PR", "SC")) {
            assertEquals(Feriados.holidays(2026), Feriados.holidays(2026, uf));
        }
        assertNotEquals(Feriados.holidays(2026), Feriados.holidays(2026, "AC"));
    }

    @Test
    void rejectsAnUnknownUf() {
        assertMessage("Unknown UF \"XX\".", () -> Feriados.holidays(2026, "XX"));
        for (String uf :
                List.of(
                        " ",
                        "",
                        "S P",
                        "\u00dfP",
                        "\uff33\uff30",
                        "\fSP",
                        "SP\u00a0",
                        "sp\u001c",
                        "\u017fp",
                        "z")) {
            assertThrows(IllegalArgumentException.class, () -> Feriados.holidays(2026, uf), uf);
        }
    }

    private static List<String> on(LocalDate day, String uf) {
        List<String> out = new ArrayList<>();
        for (Holiday holiday : Feriados.holidays(day.getYear(), uf)) {
            if (holiday.date().equals(day)) {
                out.add(holiday.type() + " " + holiday.uf() + " " + holiday.name());
            }
        }
        return out;
    }

    @Test
    void keepsOneEntryPerDate() {
        // Um feriado estadual vence um ponto facultativo (Carnaval em 8 de março de 2011).
        assertEquals(
                List.of("state AC Dia Internacional da Mulher"),
                on(LocalDate.of(2011, 3, 8), "AC"));
        // Um feriado nacional vence outro nacional listado depois (Tiradentes em 2000).
        assertEquals(
                List.of("national null Paixão de Cristo (Sexta-feira Santa)"),
                on(LocalDate.of(2000, 4, 21), null));
        // Um feriado nacional vence um estadual.
        assertEquals(
                List.of("national null Dia Nacional de Zumbi e da Consciência Negra"),
                on(LocalDate.of(2024, 11, 20), "AP"));
        assertTrue(on(LocalDate.of(2023, 11, 20), "AP").get(0).startsWith("state "));
    }

    @Test
    void appliesEachRuleFromTheDateItsLawTookEffect() {
        assertTrue(Feriados.holidays(2019, "ES").stream().noneMatch(h -> "ES".equals(h.uf())));
        assertEquals(
                List.of(LocalDate.of(2020, 4, 20)),
                Feriados.holidays(2020, "ES").stream()
                        .filter(h -> "ES".equals(h.uf()))
                        .map(Holiday::date)
                        .toList());
        assertTrue(
                Feriados.holidays(2008, "RJ").stream()
                        .anyMatch(h -> h.date().equals(LocalDate.of(2008, 4, 23))));
        assertTrue(
                Feriados.holidays(2007, "RJ").stream()
                        .noneMatch(h -> h.date().equals(LocalDate.of(2007, 4, 23))));
    }

    @Test
    void appliesEveryRuleFromItsFirstYearAndNotTheYearBefore() {
        for (Rule rule : Rules.RULES) {
            IntFunction<Boolean> has =
                    year ->
                            Feriados.holidays(year, rule.uf()).stream()
                                    .anyMatch(h ->
                                            h.name().equals(rule.name())
                                                    && java.util.Objects.equals(h.uf(), rule.uf()));
            if (rule.since() > Feriados.MIN_YEAR) {
                assertFalse(has.apply(rule.since() - 1), rule.id());
            }
            int first = Math.max(rule.since(), Feriados.MIN_YEAR);
            // A Consciência Negra de AP e MT dá lugar à nacional a partir de 2024.
            if (first < 2024
                    || rule.id().equals("consciencia-negra")
                    || rule.month() != 11
                    || rule.day() != 20) {
                assertTrue(has.apply(first), rule.id());
            }
        }
    }

    @Test
    void checksTheYear() {
        assertMessage(
                "The year must be between 1950 and 9999, got 1949.", () -> Feriados.holidays(1949));
        assertMessage(
                "The year must be between 1950 and 9999, got 10000.",
                () -> Feriados.holidays(10000));
        assertMessage(
                "The year must be between 1950 and 9999, got 1949.", () -> Feriados.easter(1949));
        assertMessage(
                "The year must be between 1950 and 9999, got 10000.", () -> Feriados.easter(10000));
        assertEquals(LocalDate.of(1950, 1, 1), Feriados.holidays(1950).get(0).date());
        List<Holiday> last = Feriados.holidays(9999);
        assertEquals(LocalDate.of(9999, 12, 25), last.get(last.size() - 1).date());
        assertEquals(LocalDate.of(1950, 4, 9), Feriados.easter(1950));
        assertEquals(LocalDate.of(9999, 3, 28), Feriados.easter(9999));
    }

    @Test
    void isHoliday() {
        assertTrue(Feriados.isHoliday("2026-04-21"));
        assertFalse(Feriados.isHoliday("2026-04-22"));
        assertFalse(Feriados.isHoliday("2026-02-16"));
        assertFalse(Feriados.isHoliday("2026-02-16", HolidayOptions.defaults()));
        assertTrue(Feriados.isHoliday("2026-02-16", optional()));
        assertTrue(Feriados.isHoliday("2026-04-21", optional()));
        assertTrue(Feriados.isHoliday("2026-07-09", uf("SP")));
        assertFalse(Feriados.isHoliday("2026-07-09"));
        assertTrue(Feriados.isHoliday(LocalDate.of(2026, 12, 25)));
        assertFalse(Feriados.isHoliday(LocalDate.of(2026, 12, 26)));
        assertTrue(Feriados.isHoliday(LocalDate.of(2026, 2, 16), optional()));
        assertFalse(Feriados.isHoliday(LocalDate.of(2026, 2, 16)));
        assertThrows(
                NullPointerException.class,
                () -> Feriados.isHoliday(LocalDate.of(2026, 1, 1), null));
        assertThrows(NullPointerException.class, () -> Feriados.isHoliday("2026-01-01", null));
    }

    @Test
    void nextHoliday() {
        assertEquals(LocalDate.of(2026, 4, 21), Feriados.nextHoliday("2026-04-20").date());
        assertEquals(LocalDate.of(2026, 5, 1), Feriados.nextHoliday("2026-04-21").date());
        assertEquals(LocalDate.of(2027, 1, 1), Feriados.nextHoliday("2026-12-25").date());
        assertEquals(
                LocalDate.of(2026, 12, 25),
                Feriados.nextHoliday(LocalDate.of(2026, 12, 24)).date());
        assertEquals(LocalDate.of(2026, 4, 3), Feriados.nextHoliday("2026-02-01").date());
        assertEquals(
                LocalDate.of(2026, 2, 16), Feriados.nextHoliday("2026-02-01", optional()).date());
        assertEquals(
                LocalDate.of(2026, 2, 16),
                Feriados.nextHoliday(LocalDate.of(2026, 2, 1), optional()).date());
        Holiday sp = Feriados.nextHoliday("2026-07-01", uf("SP"));
        assertEquals(LocalDate.of(2026, 7, 9), sp.date());
        assertEquals(HolidayType.STATE, sp.type());
        assertEquals("SP", sp.uf());
        assertEquals(LocalDate.of(2026, 9, 7), Feriados.nextHoliday("2026-07-01").date());
        assertEquals(LocalDate.of(9999, 12, 25), Feriados.nextHoliday("9999-12-24").date());
        assertMessage(
                "No holiday after 9999-12-25 up to the year 9999.",
                () -> Feriados.nextHoliday("9999-12-25"));
        assertMessage(
                "No holiday after 9999-12-31 up to the year 9999.",
                () -> Feriados.nextHoliday(LocalDate.of(9999, 12, 31)));
        assertThrows(
                NullPointerException.class,
                () -> Feriados.nextHoliday(LocalDate.of(2026, 1, 1), null));
        assertThrows(NullPointerException.class, () -> Feriados.nextHoliday("2026-01-01", null));
    }

    @Test
    void parsesDates() {
        assertTrue(Feriados.isHoliday("2024-02-13", optional()));
        assertFalse(Feriados.isHoliday("2024-02-29"));
        assertFalse(Feriados.isHoliday("2026-12-31"));
        assertTrue(Feriados.isHoliday("1950-01-01"));
        assertFalse(Feriados.isHoliday("9999-12-31"));
        assertMessage(
                "Expected a date as yyyy-mm-dd, got \"2026-4-21\".",
                () -> Feriados.isHoliday("2026-4-21"));
        for (String value :
                List.of(
                        "x2026-04-21",
                        "2026-04-21x",
                        "2026-04-21\n",
                        "2026-04-2\u0661",
                        " 2026-04-21")) {
            assertThrows(IllegalArgumentException.class, () -> Feriados.isHoliday(value), value);
        }
        assertMessage("2026-02-29 is not a calendar date.", () -> Feriados.isHoliday("2026-02-29"));
        for (String value :
                List.of("2026-00-01", "2026-13-01", "2026-01-00", "2026-01-32", "2026-04-31")) {
            assertMessage(value + " is not a calendar date.", () -> Feriados.isHoliday(value));
        }
        assertEquals(LocalDate.of(2026, 1, 1), Feriados.nextHoliday("2025-12-31").date());
        assertEquals(LocalDate.of(2026, 12, 25), Feriados.nextHoliday("2026-12-01").date());
        assertMessage(
                "The year must be between 1950 and 9999, got 0.",
                () -> Feriados.isHoliday("0000-01-01"));
        for (String value : List.of("1900-01-01", "1949-12-31")) {
            assertMessage(
                    "The year must be between 1950 and 9999, got " + value.substring(0, 4) + ".",
                    () -> Feriados.isHoliday(value));
        }
        assertMessage(
                "The year must be between 1950 and 9999, got 1900.",
                () -> Feriados.isHoliday(LocalDate.of(1900, 1, 1)));
        assertMessage(
                "The year must be between 1950 and 9999, got 10000.",
                () -> Feriados.nextHoliday(LocalDate.of(10000, 1, 1)));
        assertMessage(
                "Expected a yyyy-mm-dd string or a LocalDate.",
                () -> Feriados.isHoliday((String) null));
        assertMessage(
                "Expected a yyyy-mm-dd string or a LocalDate.",
                () -> Feriados.isHoliday((LocalDate) null));
        assertMessage(
                "Expected a yyyy-mm-dd string or a LocalDate.",
                () -> Feriados.nextHoliday((String) null));
        assertMessage(
                "Expected a yyyy-mm-dd string or a LocalDate.",
                () -> Feriados.nextHoliday((LocalDate) null));
    }

    @Test
    void easter() {
        assertEquals(LocalDate.of(2026, 4, 5), Feriados.easter(2026));
        assertEquals(LocalDate.of(2025, 4, 20), Feriados.easter(2025));
        assertEquals(LocalDate.of(2285, 3, 22), Feriados.easter(2285));
        assertEquals(LocalDate.of(2038, 4, 25), Feriados.easter(2038));
    }

    @Test
    void easterMatchesPythonDateutilFrom1950To9999() throws NoSuchAlgorithmException {
        StringBuilder dates = new StringBuilder();
        for (int year = 1950; year <= 9999; year++) {
            if (year > 1950) {
                dates.append(',');
            }
            dates.append(Feriados.easter(year));
        }
        // sha256 da mesma lista separada por vírgulas, montada com python-dateutil 2.9.0.
        assertEquals(
                "2a6394b4bf21b6add8d9aa6d891eb69895a6252e9fc7694a6ef44153c664a46b",
                HexFormat.of()
                        .formatHex(
                                MessageDigest.getInstance("SHA-256")
                                        .digest(
                                                dates.toString()
                                                        .getBytes(StandardCharsets.UTF_8))));
    }

    @Test
    void options() {
        assertEquals(new HolidayOptions(null, false), HolidayOptions.defaults());
        assertEquals(
                new HolidayOptions("SP", true),
                HolidayOptions.defaults().withUf("SP").withOptional(true));
        assertEquals(
                new HolidayOptions("SP", false),
                new HolidayOptions("SP", true).withOptional(false));
        assertEquals(new HolidayOptions(null, true), new HolidayOptions("SP", true).withUf(null));
    }

    @Test
    void holidayTypeCodes() {
        assertEquals("national", HolidayType.NATIONAL.code());
        assertEquals("state", HolidayType.STATE.code());
        assertEquals("optional", HolidayType.OPTIONAL.code());
        assertEquals("optional", HolidayType.OPTIONAL.toString());
        assertEquals(
                List.of(HolidayType.NATIONAL, HolidayType.STATE, HolidayType.OPTIONAL),
                List.of(HolidayType.values()));
    }
}
