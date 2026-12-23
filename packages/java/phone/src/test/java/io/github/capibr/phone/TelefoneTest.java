package io.github.capibr.telefone;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationException;
import io.github.capibr.ddd.Ddd;
import io.github.capibr.ddd.DddInfo;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TelefoneTest {
    private static ReasonCode reason(String value) {
        return new Telefone(value).validate().reason();
    }

    private static TelefoneType type(String value) {
        return Telefone.info(value).orElseThrow().type();
    }

    @Test
    void acceptsEveryAreaCodeInForceLandlineAndMobile() {
        for (DddInfo entry : Ddd.all()) {
            assertEquals(
                    Optional.of(new TelefoneInfo(TelefoneType.LANDLINE, entry.ddd(), entry.uf())),
                    Telefone.info(entry.ddd() + "23456789"));
            assertEquals(
                    Optional.of(new TelefoneInfo(TelefoneType.MOBILE, entry.ddd(), entry.uf())),
                    Telefone.info(entry.ddd() + "987654321"));
        }
    }

    @Test
    void checksTheFirstDigitOfTheUserCode() {
        for (char d = '0'; d <= '9'; d++) {
            ReasonCode landline = d >= '2' && d <= '6' ? null : ReasonCode.INVALID_FORMAT;
            ReasonCode mobile = d >= '7' ? null : ReasonCode.INVALID_FORMAT;
            assertEquals(landline, reason("11" + d + "2345678"), "landline " + d);
            assertEquals(mobile, reason("11" + d + "23456789"), "mobile " + d);
        }
        assertEquals(ReasonCode.INVALID_FORMAT, reason("1112345678"));
        assertEquals(ReasonCode.INVALID_FORMAT, reason("1172345678"));
        assertEquals(ReasonCode.INVALID_FORMAT, reason("11612345789"));
        assertEquals(ReasonCode.INVALID_FORMAT, reason("11198765432"));
    }

    @Test
    void tellsSatelliteFromMobile() {
        assertEquals(TelefoneType.SATELLITE, type("11700123456"));
        assertEquals(TelefoneType.MOBILE, type("11701234567"));
        assertEquals(TelefoneType.MOBILE, type("11770012345"));
        assertEquals(TelefoneType.MOBILE, type("11970012345"));
        assertEquals(Optional.empty(), Telefone.info("70700123456"));
    }

    @Test
    void reportsAnAreaCodeThatIsNotInForceAsUnknownUf() {
        for (String ddd : List.of("10", "20", "23", "30", "52", "56", "90")) {
            assertEquals(ReasonCode.UNKNOWN_UF, reason(ddd + "987654321"), ddd);
        }
        assertEquals(ReasonCode.INVALID_FORMAT, reason("20187654321"));
    }

    @Test
    void acceptsTheNonGeographicSeriesOnlyAfterZeroWithSevenMoreDigits() {
        assertEquals(TelefoneType.TOLL_FREE, type("08001234567"));
        assertEquals(TelefoneType.SHARED_COST, type("03001234567"));
        assertEquals(TelefoneType.SHARED_COST, type("03031234567"));
        assertEquals(TelefoneType.DONATION, type("05001234567"));
        assertEquals(TelefoneType.PREMIUM_RATE, type("09001234567"));
        assertEquals(ReasonCode.WRONG_LENGTH, reason("0800123456"));
        assertEquals(ReasonCode.INVALID_FORMAT, reason("080012345678"));
        assertEquals(ReasonCode.WRONG_LENGTH, reason("0800123456789"));
        assertEquals(ReasonCode.INVALID_FORMAT, reason("0800"));
        assertEquals(ReasonCode.WRONG_LENGTH, reason("0123456789"));
        assertEquals("3011234567", Telefone.strip("03011234567"));
        assertEquals("8011234567", Telefone.strip("08011234567"));
    }

    @Test
    void acceptsEveryDesignatedShortCodeAndNothingElseOfThreeToFiveDigits() {
        ShortCodes.SHORT_CODES.forEach((code, kind) ->
                assertEquals(
                        Optional.of(new TelefoneInfo(kind, null, null)),
                        Telefone.info(code),
                        code));
        for (String code : List.of("120", "1031", "10399", "999", "0100", "01331")) {
            assertEquals(ReasonCode.INVALID_FORMAT, reason(code), code);
        }
        assertEquals(ReasonCode.WRONG_LENGTH, reason("12"));
        assertTrue(Telefone.isValid("190"));
        assertEquals(false, Telefone.isValid("120"));
        assertEquals(ReasonCode.WRONG_LENGTH, reason("199999"));
        assertEquals(TelefoneType.EMERGENCY, type("190"));
        assertEquals(TelefoneType.PUBLIC_UTILITY, type("10312"));
    }

    @Test
    void rejectsOtherLengths() {
        for (String value :
                List.of("", "23456789", "987654321", "119876543210", "1198765432101", "1")) {
            assertEquals(ReasonCode.WRONG_LENGTH, reason(value), value);
        }
    }

    @Test
    void rejectsAnyCharacterItDoesNotDrop() {
        for (String other :
                List.of("_", "/", ",", "+", "#", "*", "\0", "\u00a0", "\u2028", "\uff15")) {
            assertEquals(ReasonCode.INVALID_FORMAT, reason("11987654321" + other), other);
        }
        assertEquals(ReasonCode.INVALID_FORMAT, reason("+1 202 555 0100"));
        assertEquals(ReasonCode.INVALID_FORMAT, reason("+055 11 98765-4321"));
        assertEquals(ReasonCode.INVALID_FORMAT, reason(null));
        assertEquals(Optional.empty(), Telefone.info(null));
    }

    @Test
    void stripDropsAsciiWhitespaceDotsHyphensAndParentheses() {
        for (String sep : List.of("\t", "\n", "\u000B", "\f", "\r", " ", ".", "-", "(", ")")) {
            assertEquals("11987654321", Telefone.strip("11" + sep + "98765" + sep + "4321"), sep);
        }
    }

    @Test
    void stripDropsTheCountryCode() {
        assertEquals("11987654321", Telefone.strip("+5511987654321"));
        assertEquals("190", Telefone.strip("+55190"));
        assertEquals("", Telefone.strip("+55"));
        assertEquals("+5", Telefone.strip("+5"));
        assertEquals("+65511987654321", Telefone.strip("+65511987654321"));
        assertEquals("1123456789", Telefone.strip("551123456789"));
        assertEquals("11987654321", Telefone.strip("5511987654321"));
        assertEquals("55987654321", Telefone.strip("55987654321"));
        assertEquals("5523456789", Telefone.strip("5523456789"));
        assertEquals("55119876543210", Telefone.strip("55119876543210"));
        assertEquals("x5511987654321", Telefone.strip("x5511987654321"));
        assertEquals("5511987654321x", Telefone.strip("5511987654321x"));
    }

    @Test
    void stripDropsTheNationalPrefixAndACarrierCode() {
        assertEquals("1123456789", Telefone.strip("0211123456789"));
        assertEquals("11987654321", Telefone.strip("02111987654321"));
        assertEquals("1123456789", Telefone.strip("0991123456789"));
        assertEquals("0101123456789", Telefone.strip("0101123456789"));
        assertEquals("0011123456789", Telefone.strip("0011123456789"));
        assertEquals("021119876543210", Telefone.strip("021119876543210"));
        assertEquals("x0211123456789", Telefone.strip("x0211123456789"));
        assertEquals("0211123456789x", Telefone.strip("0211123456789x"));
        assertEquals("1123456789", Telefone.strip("01123456789"));
        assertEquals("11987654321", Telefone.strip("011987654321"));
        assertEquals("0123456789", Telefone.strip("0123456789"));
        assertEquals("x01123456789", Telefone.strip("x01123456789"));
        assertEquals("01123456789x", Telefone.strip("01123456789x"));
        assertEquals("08001234567", Telefone.strip("0800 123 4567"));
        assertEquals("03031234567", Telefone.strip("0303 123 4567"));
    }

    @Test
    void appliesTheNationalMasks() {
        assertEquals("(11) 2345-6789", Telefone.format("1123456789"));
        assertEquals("(91) 2345-6789", Telefone.format("9123456789"));
        assertEquals("(91) 98765-4321", Telefone.format("91987654321"));
        assertEquals("(11) 98765-4321", Telefone.format("11987654321"));
        assertEquals("0800 123 4567", Telefone.format("08001234567"));
        assertEquals("190", Telefone.format("190"));
        assertEquals("0123456789", Telefone.format("0123456789"));
        assertEquals("(11) 9876-5432", Telefone.format("1198765432"));
        assertEquals("(11) 23456-7890", Telefone.format("11234567890"));
        assertEquals("119876543210", Telefone.format("119876543210"));
        assertEquals("(80) 01234-5678", Telefone.format("080012345678"));
        assertEquals("0800123456789", Telefone.format("0800123456789"));
        assertEquals("x1123456789", Telefone.format("x1123456789"));
        assertEquals("1123456789x", Telefone.format("1123456789x"));
    }

    @Test
    void writesPlus55BeforeANumberWithAnAreaCodeOnly() {
        assertEquals("+551123456789", Telefone.formatE164("(11) 2345-6789"));
        assertEquals("+5511987654321", Telefone.formatE164("11987654321"));
        assertEquals("08001234567", Telefone.formatE164("0800 123 4567"));
        assertEquals("190", Telefone.formatE164("190"));
        assertEquals("987654321", Telefone.formatE164("987654321"));
        assertEquals("119876543210", Telefone.formatE164("119876543210"));
        assertEquals("x1123456789", Telefone.formatE164("x1123456789"));
        assertEquals("1123456789x", Telefone.formatE164("1123456789x"));
    }

    @Test
    void infoIsEmptyForAnInvalidNumberOrOneAllowListedOnly() {
        assertEquals(Optional.empty(), Telefone.info("2345-6789"));
        Telefone allowed = new Telefone("123").allowList("123");
        assertTrue(allowed.isValid());
        assertNull(allowed.validate().meta());
        assertEquals(Optional.empty(), allowed.info());
        assertEquals(Optional.empty(), new Telefone("11987654321").denyList("11987654321").info());
    }

    @Test
    void carriesTheTypeAndTheStateInMeta() {
        assertEquals(
                DocumentMeta.builder().type("landline").uf("DF").build(),
                Telefone.validate("(61) 3333-4444").meta());
        assertEquals(
                DocumentMeta.builder().type("toll_free").build(),
                Telefone.validate("0800 123 4567").meta());
        assertEquals(
                DocumentMeta.builder().type("satellite").uf("SP").build(),
                Telefone.validate("11700123456").meta());
    }

    @Test
    void infoAsAMap() {
        TelefoneInfo info = Telefone.info("11987654321").orElseThrow();
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", "mobile");
        map.put("ddd", "11");
        map.put("uf", "SP");
        assertEquals(map, info.toMap());
        assertEquals(List.copyOf(map.keySet()), List.copyOf(info.toMap().keySet()));
        assertThrows(UnsupportedOperationException.class, () -> info.toMap().put("x", 1));
    }

    @Test
    void listsCompareInNationalForm() {
        assertEquals(
                ReasonCode.DENIED,
                new Telefone("+55 11 98765-4321")
                        .denyList(List.of("11987654321"))
                        .validate()
                        .reason());
        assertTrue(new Telefone("(11) 1234-5678").allowList("011 1234 5678").isValid());
        Telefone telefone = new Telefone("11987654321");
        assertSame(telefone, telefone.denyList(List.of("1")));
        assertSame(telefone, telefone.denyList("1"));
        assertSame(telefone, telefone.allowList(List.of("1")));
        assertSame(telefone, telefone.allowList("1"));
    }

    @Test
    void validateOrFailThrowsWithTheDocumentNameAndTheReason() {
        assertDoesNotThrow(() -> new Telefone("11987654321").validateOrFail());
        ValidationException e =
                assertThrows(
                        ValidationException.class,
                        () -> new Telefone("(20) 98765-4321").validateOrFail());
        assertEquals("telefone", e.document());
        assertEquals(ReasonCode.UNKNOWN_UF, e.reason());
    }

    @Test
    void telefoneTypeCodes() {
        String[] codes = {
            "landline",
            "mobile",
            "satellite",
            "shared_cost",
            "donation",
            "toll_free",
            "premium_rate",
            "emergency",
            "public_utility"
        };
        TelefoneType[] types = TelefoneType.values();
        assertEquals(codes.length, types.length);
        for (int i = 0; i < codes.length; i++) {
            assertEquals(codes[i], types[i].code());
            assertEquals(codes[i], types[i].toString());
        }
    }
}
