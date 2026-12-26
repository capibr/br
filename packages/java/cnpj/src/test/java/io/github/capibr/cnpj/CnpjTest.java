package io.github.capibr.cnpj;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationException;
import io.github.capibr.core.ValidationResult;
import java.util.List;
import org.junit.jupiter.api.Test;

class CnpjTest {
    private static ReasonCode reason(String value) {
        return new Cnpj(value).validate().reason();
    }

    private static DocumentMeta meta(boolean headOffice, boolean alphanumeric) {
        return DocumentMeta.builder().isHeadOffice(headOffice).isAlphanumeric(alphanumeric).build();
    }

    @Test
    void acceptsNumericCnpj() {
        for (String value :
                List.of(
                        "84.773.274/0001-03",
                        "31.605.328/0001-65",
                        "52838678000141",
                        "40.670.922/0001-20")) {
            assertTrue(new Cnpj(value).isValid(), value);
        }
    }

    @Test
    void acceptsAlphanumericCnpj() {
        for (String value :
                List.of(
                        "A0000000000032",
                        "a0.000.000/0000-32",
                        "12.ABC.345/01DE-35",
                        "ABCDEFGHIJKL80")) {
            assertTrue(new Cnpj(value).isValid(), value);
        }
    }

    @Test
    void acceptsDigitsAndLettersInEveryBodyPosition() {
        assertNull(reason("AB12CD34EF5602"));
        assertNull(reason("84773274000103"));
    }

    @Test
    void rejectsBadCheckDigits() {
        for (String value : List.of("46.543.423/0001-22", "09387424300012", "A0000000000033")) {
            assertSame(ReasonCode.BAD_CHECK_DIGIT, reason(value), value);
        }
        // DV1 certo com DV2 errado, e o contrário.
        for (String value : List.of("84773274000102", "84773274000113", "84773274000111")) {
            assertSame(ReasonCode.BAD_CHECK_DIGIT, reason(value), value);
        }
    }

    @Test
    void rejectsTheWrongLength() {
        for (String value :
                List.of(
                        "9999999999999",
                        "123456789012345",
                        "",
                        "847732740001030",
                        "A@0000000000032")) {
            assertSame(ReasonCode.WRONG_LENGTH, reason(value), value);
        }
    }

    @Test
    void rejectsEveryAllSameDigitSequence() {
        for (char d = '0'; d <= '9'; d++) {
            assertSame(ReasonCode.KNOWN_INVALID, reason(String.valueOf(d).repeat(14)));
        }
        assertSame(ReasonCode.KNOWN_INVALID, reason("22.222.222/2222-22"));
    }

    @Test
    void keepsAValueWhereOnlySomeDigitsRepeat() {
        assertNull(reason("00000000000191"));
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("11111111111112"));
    }

    @Test
    void rejectsLettersInTheCheckDigitPositions() {
        for (String value : List.of("A00000000000AA", "0000000000000A", "000000000000A0")) {
            assertSame(ReasonCode.INVALID_FORMAT, reason(value), value);
        }
    }

    @Test
    void rejectsAnInvalidCharacterInTheBody() {
        for (String value :
                List.of(
                        "A@000000000032",
                        "AA00#000000032",
                        "84773274000_03",
                        "_4773274000103",
                        "[4773274000103",
                        "`4773274000103",
                        "{4773274000103",
                        ":4773274000103")) {
            assertSame(ReasonCode.INVALID_FORMAT, reason(value), value);
        }
    }

    @Test
    void removesEachSeparator() {
        for (String sep : List.of("\t", "\n", "\u000B", "\f", "\r", " ", ".", "/", "-")) {
            String value = "84" + sep + "773274" + sep + "0001" + sep + "03";
            assertEquals("84773274000103", new Cnpj(value).strip());
            assertTrue(new Cnpj(value).isValid());
        }
        assertTrue(new Cnpj("  84 773.274//0001-03 \n\t").isValid());
    }

    @Test
    void keepsAnyOtherCharacterSoItIsInvalidFormat() {
        for (String other :
                List.of(
                        "_", ",", "\\", "\0", "\u00a0", "\u2028", "\ufeff", "\u001c", "\u0085",
                        "\u0008", "\u000E", "\u001f", "!", "0x2C")) {
            String value = "8477327400010" + other;
            assertEquals(value.toUpperCase(java.util.Locale.ROOT), new Cnpj(value).strip());
        }
        assertSame(ReasonCode.INVALID_FORMAT, reason("8477327400010_"));
    }

    @Test
    void uppercasesAsciiLettersOnly() {
        assertEquals("ABCDEFGHIJKL80", new Cnpj("ab.cde.fgh/ijkl-80").strip());
        assertTrue(new Cnpj("ab.cde.fgh/ijkl-80").isValid());
        assertEquals("AZ`{", new Cnpj("az`{").strip());
        assertEquals("é", new Cnpj("é").strip());
        assertEquals("ß", new Cnpj("ß").strip());
        assertEquals("\u0131", new Cnpj("\u0131").strip()); // i sem ponto: toUpperCase() dá "I"
    }

    @Test
    void countsTheLengthInUtf8Bytes() {
        // 'é' tem dois bytes em UTF-8.
        assertSame(ReasonCode.INVALID_FORMAT, reason("é" + "1".repeat(12)));
        assertSame(ReasonCode.WRONG_LENGTH, reason("é" + "1".repeat(13)));
        assertSame(ReasonCode.WRONG_LENGTH, reason("8477327400010é"));
        assertSame(ReasonCode.INVALID_FORMAT, reason("847732740001é"));
        // Um surrogate sozinho tem três bytes, como o U+FFFD do TextEncoder.
        assertSame(ReasonCode.INVALID_FORMAT, reason("84773274000\ud800"));
        assertSame(ReasonCode.WRONG_LENGTH, reason("847732740001\ud800"));
    }

    @Test
    void utf8LengthCountsEachCodePoint() {
        assertEquals(0, Cnpj.utf8Length(""));
        assertEquals(1, Cnpj.utf8Length("\u007f"));
        assertEquals(2, Cnpj.utf8Length("\u0080"));
        assertEquals(2, Cnpj.utf8Length("\u07ff"));
        assertEquals(3, Cnpj.utf8Length("\u0800"));
        assertEquals(3, Cnpj.utf8Length("\uffff"));
        assertEquals(4, Cnpj.utf8Length("\ud83d\ude00")); // um par: um code point de 4 bytes
        assertEquals(3, Cnpj.utf8Length("\ud83d")); // high surrogate sozinho no fim
        assertEquals(4, Cnpj.utf8Length("\ud83dA")); // high surrogate sozinho, depois 'A'
        assertEquals(6, Cnpj.utf8Length("\ud83d\u0800")); // high surrogate sozinho, depois U+0800
        assertEquals(6, Cnpj.utf8Length("\u0800\ude00")); // U+0800, depois um low surrogate sozinho
        assertEquals(3, Cnpj.utf8Length("\ude00")); // low surrogate sozinho
        assertEquals(6, Cnpj.utf8Length("\ude00\ud83d")); // low e depois high: dois sozinhos
        assertEquals(5, Cnpj.utf8Length("A\ud83d\ude00"));
    }

    @Test
    void richResultWithTheCnpjMetadata() {
        assertEquals(
                new ValidationResult(true, null, "84773274000103", meta(true, false)),
                new Cnpj("84.773.274/0001-03").validate());
        assertEquals(
                new ValidationResult(true, null, "12ABC34501DE35", meta(false, true)),
                new Cnpj("12.abc.345/01de-35").validate());
    }

    @Test
    void isHeadOfficeOnlyForTheOrderNumber0001() {
        assertTrue(new Cnpj("84773274000103").validate().meta().isHeadOffice());
        assertFalse(new Cnpj("12ABC34501DE35").validate().meta().isHeadOffice());
        assertFalse(new Cnpj("10000765432131").validate().meta().isHeadOffice());
        assertTrue(new Cnpj("00000000000191").validate().meta().isHeadOffice());
        assertFalse(new Cnpj("00010000000253").validate().meta().isHeadOffice());
    }

    @Test
    void isAlphanumericWhenAnyLetterIsPresent() {
        assertFalse(new Cnpj("84773274000103").validate().meta().isAlphanumeric());
        assertTrue(new Cnpj("A0000000000032").validate().meta().isAlphanumeric());
        assertTrue(new Cnpj("12ABC34501DE35").validate().meta().isAlphanumeric());
        assertTrue(new Cnpj("00000000000A04").validate().meta().isAlphanumeric());
        assertTrue(new Cnpj("Z0000000000001").validate().meta().isAlphanumeric());
    }

    @Test
    void metaIsNullForAnInvalidOrAllowListedValue() {
        assertNull(new Cnpj("84773274000104").validate().meta());
        assertEquals(
                new ValidationResult(true, null, "123", null),
                new Cnpj("123").allowList("123").validate());
    }

    @Test
    void handlesTheRemainderEdgeCasesOfBothCheckDigits() {
        assertTrue(new Cnpj("00000000001406").isValid()); // rest1 == 0
        assertTrue(new Cnpj("00000000000604").isValid()); // rest1 == 1
        assertTrue(new Cnpj("00000000001910").isValid()); // rest2 == 0
        assertTrue(new Cnpj("00000000001830").isValid()); // rest2 == 1
        assertTrue(new Cnpj("00000000000191").isValid()); // rest1 == 2 (dv1 = 9)
        assertTrue(new Cnpj("00000000000949").isValid()); // rest2 == 2 (dv2 = 9)
    }

    @Test
    void listsOverrideTheCheckAndIgnoreMaskAndCase() {
        assertTrue(new Cnpj("46.543.423/0001-22").allowList(List.of("46543423000122")).isValid());
        assertSame(
                ReasonCode.DENIED,
                new Cnpj("a0000000000032")
                        .denyList(List.of("A0.000.000/0000-32"))
                        .validate()
                        .reason());
        String raw = "84.773.274/0001-03";
        assertTrue(new Cnpj(raw).denyList(raw).allowList(raw).isValid());
    }

    @Test
    void listMethodsReturnTheCnpjForChaining() {
        Cnpj doc = new Cnpj("11.111.111/1111-11");
        Cnpj chained =
                doc.denyList("1").denyList(List.of("2")).allowList("3").allowList(List.of("4"));
        assertSame(doc, chained);
        assertSame(doc, doc.denyList(List.of("11111111111111")));
        assertSame(ReasonCode.DENIED, doc.validate().reason());
        assertSame(doc, doc.allowList("11111111111111"));
        assertTrue(doc.isValid());
        assertSame(doc, doc.allowList(List.of()));
        assertSame(doc, doc.denyList());
        assertSame(ReasonCode.KNOWN_INVALID, doc.validate().reason());
    }

    @Test
    void validateOrFail() {
        assertDoesNotThrow(() -> new Cnpj("A0000000000032").validateOrFail());
        ValidationException e =
                assertThrows(
                        ValidationException.class,
                        () -> new Cnpj("09.387.424/3000-12").validateOrFail());
        assertEquals("cnpj", e.document());
        assertSame(ReasonCode.BAD_CHECK_DIGIT, e.reason());
        assertEquals("09387424300012", e.normalized());
        assertEquals("cnpj: bad_check_digit", e.getMessage());
    }

    @Test
    void rawStripAndFormat() {
        Cnpj doc = new Cnpj(" a0.000.000/0000-32 ");
        assertEquals(" a0.000.000/0000-32 ", doc.raw());
        assertEquals("A0000000000032", doc.strip());
        assertEquals("A0.000.000/0000-32", doc.format());
    }

    @Test
    void formatAppliesTheMask() {
        assertEquals("84.773.274/0001-03", new Cnpj("84773274000103").format());
        assertEquals("12.ABC.345/01DE-35", new Cnpj("12abc34501de35").format());
        assertEquals("AB.CDE.FGH/IJKL-80", new Cnpj("ABCDEFGHIJKL80").format());
        assertEquals("84.773.274/0001-03", new Cnpj("84.773.274/0001-03").format());
    }

    @Test
    void formatIsBestEffort() {
        for (String value :
                List.of(
                        "847",
                        "X84773274000103",
                        "847732740001030",
                        "8477327400010A",
                        "847732740001A3",
                        "8477327400_103",
                        "84773274_00103",
                        "84773_74000103",
                        "8_773274000103",
                        "84773274000\u0663\u0663",
                        "84773274000103\u0085",
                        "84773274000103\u2028")) {
            assertEquals(value, new Cnpj(value).format(), value);
        }
    }

    @Test
    void unicodeDigitsAreNotDigits() {
        assertSame(ReasonCode.WRONG_LENGTH, reason("84773274000\u0661\u0660\u0663"));
        assertSame(ReasonCode.WRONG_LENGTH, reason("847732740001\u0660\u0663"));
        assertSame(ReasonCode.WRONG_LENGTH, reason("847732740001\uff10\uff13"));
    }

    @Test
    void aNullValueIsInvalidFormat() {
        assertEquals(
                new ValidationResult(false, ReasonCode.INVALID_FORMAT, "", null),
                Cnpj.validate(null));
        assertFalse(Cnpj.isValid(null));
        assertEquals("", Cnpj.strip(null));
        assertEquals("", Cnpj.format(null));
    }

    @Test
    void answersA1MbInputInLinearTime() {
        int mb = 1024 * 1024;
        for (String value :
                List.of(
                        "1".repeat(mb),
                        "a".repeat(mb),
                        "1.".repeat(mb / 2),
                        " ".repeat(mb),
                        "\u00ff".repeat(mb))) {
            Cnpj doc = new Cnpj(value).denyList("0").allowList("1");
            ValidationResult result = doc.validate();
            assertSame(ReasonCode.WRONG_LENGTH, result.reason());
            assertEquals(doc.format(), result.normalized());
        }
    }

    @Test
    void staticHelpers() {
        assertEquals(
                new ValidationResult(true, null, "12ABC34501DE35", meta(false, true)),
                Cnpj.validate("12.ABC.345/01DE-35"));
        assertSame(ReasonCode.KNOWN_INVALID, Cnpj.validate("11.111.111/1111-11").reason());
        assertTrue(Cnpj.isValid("84.773.274/0001-03"));
        assertFalse(Cnpj.isValid("84.773.274/0001-04"));
        assertEquals("12.ABC.345/01DE-35", Cnpj.format("12abc34501de35"));
        assertEquals("12ABC34501DE35", Cnpj.strip("12.abc.345/01de-35"));
    }

    @Test
    void alphabet() {
        assertEquals("0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ", Cnpj.ALPHABET);
    }
}
