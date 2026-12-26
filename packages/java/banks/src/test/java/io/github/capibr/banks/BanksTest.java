package io.github.capibr.banks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BanksTest {
    private static final Bank BANCO_DO_BRASIL =
            new Bank(
                    "00000000",
                    "BCO DO BRASIL S.A.",
                    "001",
                    true,
                    "RSFN",
                    "Banco do Brasil S.A.",
                    LocalDate.of(2002, 4, 22));

    private static final List<String> SEPARATORS = List.of("\t", "\n", "\u000B", "\f", "\r", " ");

    @Test
    void findsByCodeEveryField() {
        assertEquals(Optional.of(BANCO_DO_BRASIL), Banks.findByCode("001"));
        assertEquals("ITAÚ UNIBANCO S.A.", Banks.findByCode("341").orElseThrow().shortName());
        assertEquals("RSFN", Banks.findByCode("260").orElseThrow().mainAccess());
    }

    @Test
    void findsByCodeFromAnIntPaddedWithZeros() {
        assertEquals(Optional.of(BANCO_DO_BRASIL), Banks.findByCode(1));
        assertEquals(Optional.of(BANCO_DO_BRASIL), Banks.findByCode("1"));
        assertEquals(Optional.of(BANCO_DO_BRASIL), Banks.findByCode("01"));
        assertEquals("90400888", Banks.findByCode(33).orElseThrow().ispb());
        assertEquals(Optional.empty(), Banks.findByCode(-1));
        assertEquals(Optional.empty(), Banks.findByCode(1000));
    }

    @Test
    void findsByCodeDroppingAsciiWhitespaceAnywhere() {
        for (String sep : SEPARATORS) {
            assertEquals(
                    Optional.of(BANCO_DO_BRASIL),
                    Banks.findByCode(sep + "0" + sep + "0" + sep + "1" + sep),
                    sep);
        }
    }

    @Test
    void findsByCodeNothingForAValueThatIsNotOneToThreeAsciiDigits() {
        for (String value :
                List.of(
                        "",
                        " ",
                        "0001",
                        "0011",
                        "x001",
                        "1234",
                        "a01",
                        "01a",
                        "1-1",
                        "+1",
                        "1.0",
                        "\u00A0001",
                        "\u0085001",
                        "001\u2003",
                        "001\u0000",
                        "\uFF13\uFF14\uFF11",
                        "\u0663\u0664\u0661")) {
            assertEquals(Optional.empty(), Banks.findByCode(value), value);
        }
        assertEquals(Optional.empty(), Banks.findByCode(null));
    }

    @Test
    void findsByCodeNeverAParticipantWithoutACode() {
        for (String value : List.of("0", "000", "n/a", "null")) {
            assertEquals(Optional.empty(), Banks.findByCode(value), value);
        }
        assertEquals(Optional.empty(), Banks.findByCode(0));
        assertNull(Banks.findByIspb("00038121").orElseThrow().code());
    }

    @Test
    void findsByCodeNothingForACodeNoParticipantHas() {
        assertEquals(Optional.empty(), Banks.findByCode("999"));
        assertEquals(Optional.empty(), Banks.findByCode(2));
    }

    @Test
    void findsByIspbEveryField() {
        assertEquals(Optional.of(BANCO_DO_BRASIL), Banks.findByIspb("00000000"));
        assertEquals("341", Banks.findByIspb("60701190").orElseThrow().code());
        assertEquals(
                Optional.of(
                        new Bank(
                                "00038121",
                                "Selic",
                                null,
                                false,
                                "RSFN",
                                "Banco Central do Brasil - Selic",
                                LocalDate.of(2002, 4, 22))),
                Banks.findByIspb("00038121"));
    }

    @Test
    void findsByIspbFromAnIntPaddedWithZeros() {
        assertEquals(Optional.of(BANCO_DO_BRASIL), Banks.findByIspb(0));
        assertEquals(Optional.of(BANCO_DO_BRASIL), Banks.findByIspb("0"));
        assertEquals("070", Banks.findByIspb(208).orElseThrow().code());
        assertEquals("341", Banks.findByIspb(60701190).orElseThrow().code());
        assertEquals(Optional.empty(), Banks.findByIspb(123456789));
        assertEquals(Optional.empty(), Banks.findByIspb(-1));
    }

    @Test
    void findsByIspbDroppingAsciiWhitespaceAnywhere() {
        for (String sep : SEPARATORS) {
            assertEquals(
                    "341",
                    Banks.findByIspb(sep + "6070" + sep + "1190" + sep).orElseThrow().code());
        }
    }

    @Test
    void findsByIspbNothingForAValueThatIsNotOneToEightAsciiDigits() {
        for (String value :
                List.of(
                        "",
                        "123456789",
                        "000000000",
                        "000000001",
                        "x00000000",
                        "6070119a",
                        "a6070119",
                        "60.701.190",
                        "\u00A060701190",
                        "null",
                        "99999999")) {
            assertEquals(Optional.empty(), Banks.findByIspb(value), value);
        }
        assertEquals(Optional.empty(), Banks.findByIspb(null));
        assertEquals(Optional.empty(), Banks.findByIspb(1));
    }

    @Test
    void listsEveryParticipantInAscendingIspbOrder() {
        List<Bank> all = Banks.all();
        assertEquals(473, all.size());
        assertEquals(BANCO_DO_BRASIL, all.get(0));
        for (int i = 1; i < all.size(); i++) {
            assertTrue(all.get(i - 1).ispb().compareTo(all.get(i).ispb()) < 0);
        }
        List<String> withoutCode = new ArrayList<>();
        for (Bank bank : all) {
            if (bank.code() == null) {
                withoutCode.add(bank.shortName());
            }
        }
        assertEquals(
                List.of(
                        "Selic",
                        "Bacen",
                        "CIP SA Siloc",
                        "CIP SA Sitraf",
                        "CERC S.A.",
                        "Balcão B3",
                        "CIP SA C3",
                        "CSDBR",
                        "Câmara B3",
                        "Câmbio B3"),
                withoutCode);
        assertThrows(UnsupportedOperationException.class, () -> all.remove(0));
    }

    @Test
    void toMapGivesTheTypeScriptKeys() {
        Map<String, Object> expected = new LinkedHashMap<>();
        expected.put("ispb", "00000000");
        expected.put("shortName", "BCO DO BRASIL S.A.");
        expected.put("code", "001");
        expected.put("compe", true);
        expected.put("mainAccess", "RSFN");
        expected.put("fullName", "Banco do Brasil S.A.");
        expected.put("startDate", "2002-04-22");
        Map<String, Object> map = BANCO_DO_BRASIL.toMap();
        assertEquals(expected, map);
        assertEquals(List.copyOf(expected.keySet()), List.copyOf(map.keySet()));
        assertThrows(UnsupportedOperationException.class, () -> map.put("x", 1));
    }

    @Test
    void bankRequiresEveryComponentButTheCode() {
        LocalDate day = LocalDate.of(2002, 4, 22);
        assertNull(new Bank("1", "a", null, false, "RSFN", "b", day).code());
        assertEquals(
                "ispb",
                assertThrows(
                                NullPointerException.class,
                                () -> new Bank(null, "a", "001", true, "RSFN", "b", day))
                        .getMessage());
        assertEquals(
                "shortName",
                assertThrows(
                                NullPointerException.class,
                                () -> new Bank("1", null, "001", true, "RSFN", "b", day))
                        .getMessage());
        assertEquals(
                "mainAccess",
                assertThrows(
                                NullPointerException.class,
                                () -> new Bank("1", "a", "001", true, null, "b", day))
                        .getMessage());
        assertEquals(
                "fullName",
                assertThrows(
                                NullPointerException.class,
                                () -> new Bank("1", "a", "001", true, "RSFN", null, day))
                        .getMessage());
        assertEquals(
                "startDate",
                assertThrows(
                                NullPointerException.class,
                                () -> new Bank("1", "a", "001", true, "RSFN", "b", null))
                        .getMessage());
    }
}
