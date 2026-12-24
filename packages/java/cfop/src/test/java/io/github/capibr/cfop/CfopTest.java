package io.github.capibr.cfop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CfopTest {
    private static final String TITLE_5102 =
            "Venda de mercadoria adquirida ou recebida de terceiros, ou qualquer venda de mercadoria"
                    + " efetuada pelo MEI com exceção das saídas classificadas nos códigos 5.501,"
                    + " 5.502, 5.504 e 5.505.";

    private static final List<String> SPACES = List.of("\t", "\n", "\u000B", "\f", "\r", " ");

    private static CfopInfo window(LocalDate start, LocalDate end) {
        return new CfopInfo(
                "5102",
                "5.102",
                "x",
                "y",
                start,
                end,
                CfopDirection.EXIT,
                CfopScope.STATE,
                true,
                false,
                false,
                false,
                false,
                false,
                false,
                false,
                0,
                false);
    }

    private static String code(Optional<CfopInfo> entry) {
        return entry.map(CfopInfo::code).orElse(null);
    }

    private static List<String> codes(List<CfopInfo> entries) {
        return entries.stream().map(CfopInfo::code).toList();
    }

    @Nested
    class Find {
        @Test
        void answersEveryField() {
            CfopInfo entry = Cfop.find("5102").orElseThrow();
            Map<String, Object> expected = new LinkedHashMap<>();
            expected.put("code", "5102");
            expected.put("formatted", "5.102");
            expected.put("title", TITLE_5102);
            expected.put("description", entry.description());
            expected.put("startDate", "2006-01-01");
            expected.put("endDate", null);
            expected.put("direction", "exit");
            expected.put("scope", "state");
            expected.put("allowedInNfe", true);
            expected.put("communication", false);
            expected.put("transport", false);
            expected.put("goodsReturn", false);
            expected.put("shipmentReturn", false);
            expected.put("annulment", false);
            expected.put("shipment", false);
            expected.put("fuel", false);
            expected.put("fuelIndicator", 0);
            expected.put("ibsCbsOnlyTaxpayer", false);
            assertEquals(expected, entry.toMap());
            assertTrue(entry.description().startsWith("Classificam-se neste código as vendas"));
            assertEquals(LocalDate.of(2006, 1, 1), entry.startDate());
            assertNull(entry.endDate());
        }

        @Test
        void readsDirectionAndScope() {
            String[][] cases = {
                {"1101", "entry", "state"},
                {"2102", "entry", "interstate"},
                {"3101", "entry", "foreign"},
                {"5101", "exit", "state"},
                {"6101", "exit", "interstate"},
                {"7101", "exit", "foreign"},
            };
            for (String[] c : cases) {
                CfopInfo entry = Cfop.find(c[0]).orElseThrow();
                assertEquals(c[1], entry.direction().code(), c[0]);
                assertEquals(c[2], entry.scope().code(), c[0]);
                assertEquals(c[1], entry.direction().toString(), c[0]);
                assertEquals(c[2], entry.scope().toString(), c[0]);
            }
        }

        @Test
        void takesADotAndAsciiWhitespaceAround() {
            assertEquals("5102", code(Cfop.find("5.102")));
            assertEquals("7949", code(Cfop.find("7.949")));
            for (String space : SPACES) {
                assertEquals("6108", code(Cfop.find(space + "6.108" + space)), space);
            }
            assertEquals("5102", code(Cfop.find("  \t5102\r\n ")));
        }

        @Test
        void takesAnInt() {
            assertEquals("5102", code(Cfop.find(5102)));
            assertEquals(Optional.empty(), Cfop.find(-5102));
            assertEquals(Optional.empty(), Cfop.find(0));
            assertEquals(Optional.empty(), Cfop.find(1000));
        }

        @ParameterizedTest
        @ValueSource(
                strings = {
                    "",
                    " ",
                    "4102",
                    "8102",
                    "0102",
                    "9102",
                    "510",
                    "51022",
                    "5.1023",
                    "5..102",
                    "5,102",
                    "5 102",
                    "5-102",
                    ".5102",
                    "5102.",
                    "x5102",
                    "5102x",
                    "+5102",
                    "5102\n.",
                    "\u00a05102",
                    "5102\u00a0",
                    "\u00855102",
                    "\u20285102",
                    "\uff15\uff11\uff10\uff12",
                    "\u0665\u0661\u0660\u0662",
                    "5100"
                })
        void rejectsAValueWithoutTheShapeOrOutOfTheTable(String value) {
            assertEquals(Optional.empty(), Cfop.find(value));
        }

        @Test
        void rejectsNull() {
            assertEquals(Optional.empty(), Cfop.find(null));
        }

        @Test
        void givesTheSharedEntry() {
            assertSame(Cfop.find("5102").orElseThrow(), Cfop.find(5102).orElseThrow());
        }
    }

    @Nested
    class InForce {
        @Test
        void holdsFromStartToEndBothIncluded() {
            CfopInfo entry = window(LocalDate.of(2020, 2, 1), LocalDate.of(2020, 12, 31));
            assertFalse(Cfop.inForce(entry, LocalDate.of(2020, 1, 31)));
            assertTrue(Cfop.inForce(entry, LocalDate.of(2020, 2, 1)));
            assertTrue(Cfop.inForce(entry, LocalDate.of(2020, 12, 31)));
            assertFalse(Cfop.inForce(entry, LocalDate.of(2021, 1, 1)));
        }

        @Test
        void holdsFromStartOnWithoutEnd() {
            CfopInfo entry = window(LocalDate.of(2020, 2, 1), null);
            assertFalse(Cfop.inForce(entry, LocalDate.of(2020, 1, 31)));
            assertTrue(Cfop.inForce(entry, LocalDate.of(2020, 2, 1)));
            assertTrue(Cfop.inForce(entry, LocalDate.of(9999, 12, 31)));
        }
    }

    @Nested
    class IsValid {
        @Test
        void checksTheTableAndTheWindow() {
            assertTrue(Cfop.isValid("5102", "2026-12-24"));
            assertTrue(Cfop.isValid("5.102", "2006-01-01"));
            assertFalse(Cfop.isValid("5102", "2005-12-31"));
            assertFalse(Cfop.isValid("5452", "2019-11-30"));
            assertTrue(Cfop.isValid("5452", "2019-12-01"));
            assertFalse(Cfop.isValid("5100", "2026-12-24"));
            assertFalse(Cfop.isValid(null, "2026-12-24"));
            assertTrue(Cfop.isValid(5102, "2026-12-24"));
            assertFalse(Cfop.isValid(5100, "2026-12-24"));
            assertFalse(Cfop.isValid(5102, "2005-12-31"));
        }

        @Test
        void takesALocalDate() {
            assertFalse(Cfop.isValid("5452", LocalDate.of(2019, 11, 30)));
            assertTrue(Cfop.isValid("5452", LocalDate.of(2019, 12, 1)));
            assertTrue(Cfop.isValid(5452, LocalDate.of(2019, 12, 1)));
            assertFalse(Cfop.isValid(5100, LocalDate.of(2019, 12, 1)));
            assertFalse(Cfop.isValid("5102", LocalDate.of(1, 1, 1)));
            assertTrue(Cfop.isValid("5102", LocalDate.of(9999, 12, 31)));
        }

        @Test
        void usesTodayWhenTheDateIsLeftOut() {
            assertTrue(Cfop.isValid("5102"));
            assertTrue(Cfop.isValid(5102));
            assertFalse(Cfop.isValid("5100"));
            assertFalse(Cfop.isValid(5100));
        }

        @Test
        void rejectsALocalDateOutOfTheYears1To9999() {
            IllegalArgumentException zero =
                    assertThrows(
                            IllegalArgumentException.class,
                            () -> Cfop.isValid("5102", LocalDate.of(0, 6, 1)));
            assertEquals("The year must be between 1 and 9999, got 0.", zero.getMessage());
            IllegalArgumentException big =
                    assertThrows(
                            IllegalArgumentException.class,
                            () -> Cfop.isValid("5100", LocalDate.of(10000, 1, 1)));
            assertEquals("The year must be between 1 and 9999, got 10000.", big.getMessage());
        }

        @Test
        void rejectsNullDates() {
            IllegalArgumentException local =
                    assertThrows(
                            IllegalArgumentException.class,
                            () -> Cfop.isValid("5102", (LocalDate) null));
            assertEquals("Expected a yyyy-mm-dd string or a LocalDate.", local.getMessage());
            IllegalArgumentException text =
                    assertThrows(
                            IllegalArgumentException.class,
                            () -> Cfop.isValid("5102", (String) null));
            assertEquals("Expected a yyyy-mm-dd string or a LocalDate.", text.getMessage());
        }

        @ParameterizedTest
        @ValueSource(
                strings = {
                    "0001-01-01",
                    "9999-12-31",
                    "0909-09-09",
                    "2000-10-20",
                    "2024-02-29",
                    "2000-02-29",
                    "2026-01-31",
                    "2026-02-28",
                    "2026-04-30",
                    "2026-12-31"
                })
        void takesEveryCalendarDate(String day) {
            assertEquals(day.compareTo("2006-01-01") >= 0, Cfop.isValid("5102", day));
        }

        @ParameterizedTest
        @ValueSource(
                strings = {
                    "2026-02-29",
                    "2023-02-29",
                    "1900-02-29",
                    "2100-02-29",
                    "2024-02-30",
                    "2026-04-31",
                    "2026-06-31",
                    "2026-09-31",
                    "2026-11-31",
                    "2026-01-32",
                    "2026-13-01",
                    "2026-00-10",
                    "2026-01-00",
                    "0000-01-01"
                })
        void rejectsADayOutOfTheCalendar(String day) {
            IllegalArgumentException e =
                    assertThrows(IllegalArgumentException.class, () -> Cfop.isValid("5100", day));
            assertEquals(day + " is not a calendar date.", e.getMessage());
        }

        @ParameterizedTest
        @ValueSource(
                strings = {
                    "",
                    "24/12/2026",
                    "2026-12-24 ",
                    " 2026-12-24",
                    "x2026-12-24",
                    "2026-12-24x",
                    "2026-1-05",
                    "2026-01-5",
                    "026-01-01",
                    "20261-01-01",
                    "2026-001-01",
                    "2026-01-001",
                    "2026/01/01",
                    "20260101",
                    "\uff12\uff10\uff12\uff16-12-24",
                    "2026-12-24\n"
                })
        void rejectsAStringThatIsNotYyyyMmDd(String day) {
            IllegalArgumentException e =
                    assertThrows(IllegalArgumentException.class, () -> Cfop.isValid(5102, day));
            assertEquals("Expected a date as yyyy-mm-dd, got \"" + day + "\".", e.getMessage());
        }
    }

    @Nested
    class Format {
        @Test
        void putsADotAfterTheFirstDigit() {
            assertEquals(Optional.of("5.102"), Cfop.format("5102"));
            assertEquals(Optional.of("5.102"), Cfop.format(5102));
            assertEquals(Optional.of("5.102"), Cfop.format("5.102"));
            assertEquals(Optional.of("7.949"), Cfop.format(" 7949\n"));
        }

        @Test
        void goesByTheShapeOnly() {
            assertEquals(Optional.of("5.100"), Cfop.format("5100"));
            assertEquals(Optional.empty(), Cfop.format("4102"));
            assertEquals(Optional.empty(), Cfop.format("51023"));
            assertEquals(Optional.empty(), Cfop.format(""));
            assertEquals(Optional.empty(), Cfop.format(null));
            assertEquals(Optional.empty(), Cfop.format(-5102));
        }
    }

    @Nested
    class Fold {
        @Test
        void mapsEveryAccentedLetter() {
            assertEquals(
                    "aaaaaaaaaaeeeeeeeeiiiiiiiioooooooooouuuuuuuuccnn",
                    Cfop.fold("ÁÀÂÃÄáàâãäÉÈÊËéèêëÍÌÎÏíìîïÓÒÔÕÖóòôõöÚÙÛÜúùûüÇçÑñ"));
        }

        @Test
        void lowercasesAsciiLettersOnly() {
            assertEquals("@az[`az{", Cfop.fold("@AZ[`az{"));
            assertEquals("ΩÅŒ", Cfop.fold("ΩÅŒ"));
        }

        @Test
        void dropsCombiningMarks() {
            assertEquals("eab", Cfop.fold("E\u0301\u0300a\u036fb"));
            assertEquals("\u02ff\u0370", Cfop.fold("\u02ff\u0370"));
        }

        @Test
        void keepsAnythingElse() {
            assertEquals("", Cfop.fold(""));
            assertEquals("5.102 “x” ß\u00a0n", Cfop.fold("5.102 “x” ß\u00a0ñ"));
            assertEquals("\ud83d\ude00", Cfop.fold("\ud83d\ude00"));
        }
    }

    @Nested
    class Search {
        @Test
        void keepsEntriesHoldingEveryTerm() {
            assertEquals(
                    List.of(
                            "1663", "1664", "2663", "2664", "5663", "5664", "5665", "5666", "6663",
                            "6664", "6665", "6666"),
                    codes(Cfop.search("combustiveis armazenagem")));
        }

        @Test
        void ignoresAccentsCaseAndWhitespace() {
            List<String> expected = List.of("1206", "2206", "3206", "5206", "6206", "7206");
            assertEquals(expected, codes(Cfop.search("anulacao transporte")));
            for (String space : SPACES) {
                String text = space + "ANULAÇÃO" + space + space + "Transporte" + space;
                assertEquals(expected, codes(Cfop.search(text)), space);
            }
            assertEquals(expected, codes(Cfop.search("ANULAC\u0327A\u0303O transporte")));
        }

        @Test
        void readsTitleAndDescriptionApart() {
            assertTrue(Cfop.search("Classificam-se").size() > 500);
            assertTrue(codes(Cfop.search("industrializacao")).contains("1408"));
            assertEquals(List.of(), Cfop.search("5.505.classificam-se"));
        }

        @Test
        void givesNothingWithoutTermsOrMatch() {
            assertEquals(List.of(), Cfop.search(""));
            assertEquals(List.of(), Cfop.search(" \t\n"));
            assertEquals(List.of(), Cfop.search("xyzzy"));
            assertEquals(List.of(), Cfop.search("5102"));
            assertEquals(List.of(), Cfop.search(null));
        }

        @Test
        void givesAnImmutableList() {
            List<CfopInfo> found = Cfop.search("comodato");
            assertThrows(UnsupportedOperationException.class, found::clear);
        }
    }

    @Nested
    class All {
        @Test
        void listsEveryEntryInOrder() {
            List<String> codes = codes(Cfop.all());
            assertEquals(619, codes.size());
            assertEquals("1101", codes.get(0));
            assertEquals("7949", codes.get(618));
            assertEquals(codes.stream().sorted().toList(), codes);
            assertThrows(UnsupportedOperationException.class, () -> Cfop.all().clear());
        }
    }

    @Nested
    class Info {
        @Test
        void toMapGivesTheTypeScriptKeys() {
            Map<String, Object> map =
                    window(LocalDate.of(2020, 2, 1), LocalDate.of(2020, 12, 31)).toMap();
            assertEquals("2020-02-01", map.get("startDate"));
            assertEquals("2020-12-31", map.get("endDate"));
            assertEquals(
                    List.of(
                            "code",
                            "formatted",
                            "title",
                            "description",
                            "startDate",
                            "endDate",
                            "direction",
                            "scope",
                            "allowedInNfe",
                            "communication",
                            "transport",
                            "goodsReturn",
                            "shipmentReturn",
                            "annulment",
                            "shipment",
                            "fuel",
                            "fuelIndicator",
                            "ibsCbsOnlyTaxpayer"),
                    List.copyOf(map.keySet()));
            assertThrows(UnsupportedOperationException.class, map::clear);
        }
    }
}
