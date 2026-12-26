package io.github.capibr.phone;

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

class PhoneTest {
    private static ReasonCode reason(String value) {
        return new Phone(value).validate().reason();
    }

    private static PhoneType type(String value) {
        return Phone.info(value).orElseThrow().type();
    }

    @Test
    void acceptsEveryAreaCodeInForceLandlineAndMobile() {
        for (DddInfo entry : Ddd.all()) {
            assertEquals(
                    Optional.of(new PhoneInfo(PhoneType.LANDLINE, entry.ddd(), entry.uf())),
                    Phone.info(entry.ddd() + "23456789"));
            assertEquals(
                    Optional.of(new PhoneInfo(PhoneType.MOBILE, entry.ddd(), entry.uf())),
                    Phone.info(entry.ddd() + "987654321"));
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
        assertEquals(PhoneType.SATELLITE, type("11700123456"));
        assertEquals(PhoneType.MOBILE, type("11701234567"));
        assertEquals(PhoneType.MOBILE, type("11770012345"));
        assertEquals(PhoneType.MOBILE, type("11970012345"));
        assertEquals(Optional.empty(), Phone.info("70700123456"));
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
        assertEquals(PhoneType.TOLL_FREE, type("08001234567"));
        assertEquals(PhoneType.SHARED_COST, type("03001234567"));
        assertEquals(PhoneType.SHARED_COST, type("03031234567"));
        assertEquals(PhoneType.DONATION, type("05001234567"));
        assertEquals(PhoneType.PREMIUM_RATE, type("09001234567"));
        assertEquals(ReasonCode.WRONG_LENGTH, reason("0800123456"));
        assertEquals(ReasonCode.INVALID_FORMAT, reason("080012345678"));
        assertEquals(ReasonCode.WRONG_LENGTH, reason("0800123456789"));
        assertEquals(ReasonCode.INVALID_FORMAT, reason("0800"));
        assertEquals(ReasonCode.WRONG_LENGTH, reason("0123456789"));
        assertEquals("3011234567", Phone.strip("03011234567"));
        assertEquals("8011234567", Phone.strip("08011234567"));
    }

    @Test
    void acceptsEveryDesignatedShortCodeAndNothingElseOfThreeToFiveDigits() {
        ShortCodes.SHORT_CODES.forEach((code, kind) ->
                assertEquals(Optional.of(new PhoneInfo(kind, null, null)), Phone.info(code), code));
        for (String code : List.of("120", "1031", "10399", "999", "0100", "01331")) {
            assertEquals(ReasonCode.INVALID_FORMAT, reason(code), code);
        }
        assertEquals(ReasonCode.WRONG_LENGTH, reason("12"));
        assertTrue(Phone.isValid("190"));
        assertEquals(false, Phone.isValid("120"));
        assertEquals(ReasonCode.WRONG_LENGTH, reason("199999"));
        assertEquals(PhoneType.EMERGENCY, type("190"));
        assertEquals(PhoneType.PUBLIC_UTILITY, type("10312"));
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
        assertEquals(Optional.empty(), Phone.info(null));
    }

    @Test
    void stripDropsAsciiWhitespaceDotsHyphensAndParentheses() {
        for (String sep : List.of("\t", "\n", "\u000B", "\f", "\r", " ", ".", "-", "(", ")")) {
            assertEquals("11987654321", Phone.strip("11" + sep + "98765" + sep + "4321"), sep);
        }
    }

    @Test
    void stripDropsTheCountryCode() {
        assertEquals("11987654321", Phone.strip("+5511987654321"));
        assertEquals("190", Phone.strip("+55190"));
        assertEquals("", Phone.strip("+55"));
        assertEquals("+5", Phone.strip("+5"));
        assertEquals("+65511987654321", Phone.strip("+65511987654321"));
        assertEquals("1123456789", Phone.strip("551123456789"));
        assertEquals("11987654321", Phone.strip("5511987654321"));
        assertEquals("55987654321", Phone.strip("55987654321"));
        assertEquals("5523456789", Phone.strip("5523456789"));
        assertEquals("55119876543210", Phone.strip("55119876543210"));
        assertEquals("x5511987654321", Phone.strip("x5511987654321"));
        assertEquals("5511987654321x", Phone.strip("5511987654321x"));
    }

    @Test
    void stripDropsTheNationalPrefixAndACarrierCode() {
        assertEquals("1123456789", Phone.strip("0211123456789"));
        assertEquals("11987654321", Phone.strip("02111987654321"));
        assertEquals("1123456789", Phone.strip("0991123456789"));
        assertEquals("0101123456789", Phone.strip("0101123456789"));
        assertEquals("0011123456789", Phone.strip("0011123456789"));
        assertEquals("021119876543210", Phone.strip("021119876543210"));
        assertEquals("x0211123456789", Phone.strip("x0211123456789"));
        assertEquals("0211123456789x", Phone.strip("0211123456789x"));
        assertEquals("1123456789", Phone.strip("01123456789"));
        assertEquals("11987654321", Phone.strip("011987654321"));
        assertEquals("0123456789", Phone.strip("0123456789"));
        assertEquals("x01123456789", Phone.strip("x01123456789"));
        assertEquals("01123456789x", Phone.strip("01123456789x"));
        assertEquals("08001234567", Phone.strip("0800 123 4567"));
        assertEquals("03031234567", Phone.strip("0303 123 4567"));
    }

    @Test
    void appliesTheNationalMasks() {
        assertEquals("(11) 2345-6789", Phone.format("1123456789"));
        assertEquals("(91) 2345-6789", Phone.format("9123456789"));
        assertEquals("(91) 98765-4321", Phone.format("91987654321"));
        assertEquals("(11) 98765-4321", Phone.format("11987654321"));
        assertEquals("0800 123 4567", Phone.format("08001234567"));
        assertEquals("190", Phone.format("190"));
        assertEquals("0123456789", Phone.format("0123456789"));
        assertEquals("(11) 9876-5432", Phone.format("1198765432"));
        assertEquals("(11) 23456-7890", Phone.format("11234567890"));
        assertEquals("119876543210", Phone.format("119876543210"));
        assertEquals("(80) 01234-5678", Phone.format("080012345678"));
        assertEquals("0800123456789", Phone.format("0800123456789"));
        assertEquals("x1123456789", Phone.format("x1123456789"));
        assertEquals("1123456789x", Phone.format("1123456789x"));
    }

    @Test
    void writesPlus55BeforeANumberWithAnAreaCodeOnly() {
        assertEquals("+551123456789", Phone.formatE164("(11) 2345-6789"));
        assertEquals("+5511987654321", Phone.formatE164("11987654321"));
        assertEquals("08001234567", Phone.formatE164("0800 123 4567"));
        assertEquals("190", Phone.formatE164("190"));
        assertEquals("987654321", Phone.formatE164("987654321"));
        assertEquals("119876543210", Phone.formatE164("119876543210"));
        assertEquals("x1123456789", Phone.formatE164("x1123456789"));
        assertEquals("1123456789x", Phone.formatE164("1123456789x"));
    }

    @Test
    void infoIsEmptyForAnInvalidNumberOrOneAllowListedOnly() {
        assertEquals(Optional.empty(), Phone.info("2345-6789"));
        Phone allowed = new Phone("123").allowList("123");
        assertTrue(allowed.isValid());
        assertNull(allowed.validate().meta());
        assertEquals(Optional.empty(), allowed.info());
        assertEquals(Optional.empty(), new Phone("11987654321").denyList("11987654321").info());
    }

    @Test
    void carriesTheTypeAndTheStateInMeta() {
        assertEquals(
                DocumentMeta.builder().type("landline").uf("DF").build(),
                Phone.validate("(61) 3333-4444").meta());
        assertEquals(
                DocumentMeta.builder().type("toll_free").build(),
                Phone.validate("0800 123 4567").meta());
        assertEquals(
                DocumentMeta.builder().type("satellite").uf("SP").build(),
                Phone.validate("11700123456").meta());
    }

    @Test
    void infoAsAMap() {
        PhoneInfo info = Phone.info("11987654321").orElseThrow();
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
                new Phone("+55 11 98765-4321")
                        .denyList(List.of("11987654321"))
                        .validate()
                        .reason());
        assertTrue(new Phone("(11) 1234-5678").allowList("011 1234 5678").isValid());
        Phone phone = new Phone("11987654321");
        assertSame(phone, phone.denyList(List.of("1")));
        assertSame(phone, phone.denyList("1"));
        assertSame(phone, phone.allowList(List.of("1")));
        assertSame(phone, phone.allowList("1"));
    }

    @Test
    void validateOrFailThrowsWithTheDocumentNameAndTheReason() {
        assertDoesNotThrow(() -> new Phone("11987654321").validateOrFail());
        ValidationException e =
                assertThrows(
                        ValidationException.class,
                        () -> new Phone("(20) 98765-4321").validateOrFail());
        assertEquals("phone", e.document());
        assertEquals(ReasonCode.UNKNOWN_UF, e.reason());
    }

    @Test
    void phoneTypeCodes() {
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
        PhoneType[] types = PhoneType.values();
        assertEquals(codes.length, types.length);
        for (int i = 0; i < codes.length; i++) {
            assertEquals(codes[i], types[i].code());
            assertEquals(codes[i], types[i].toString());
        }
    }
}
