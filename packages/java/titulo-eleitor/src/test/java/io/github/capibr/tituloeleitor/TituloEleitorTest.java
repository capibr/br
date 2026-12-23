package io.github.capibr.tituloeleitor;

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

class TituloEleitorTest {
    private static ReasonCode reason(String value) {
        return new TituloEleitor(value).validate().reason();
    }

    private static DocumentMeta meta() {
        return null;
    }

    @Test
    void richResultOnSuccess() {
        assertEquals(
                new ValidationResult(true, null, "123456781295", meta()),
                new TituloEleitor(" 1234 5678 1295 ").validate());
        assertNull(reason(" 1234 5678 1295 "));
    }

    @Test
    void allowListedValuesCarryNoMeta() {
        assertEquals(
                new ValidationResult(true, null, "123456780094", null),
                new TituloEleitor("1234 5678 0094").allowList("1234 5678 0094").validate());
    }

    @Test
    void listMethodsReturnTheTituloEleitorForChaining() {
        TituloEleitor doc = new TituloEleitor(" 1234 5678 1295 ");
        assertSame(
                doc,
                doc.denyList("1").denyList(List.of("2")).allowList("3").allowList(List.of("4")));
        assertNull(doc.validate().reason());
        assertSame(doc, doc.denyList(List.of(" 1234 5678 1295 ")));
        assertSame(ReasonCode.DENIED, doc.validate().reason());
        assertSame(doc, doc.allowList("123456781295"));
        assertEquals(new ValidationResult(true, null, "123456781295", null), doc.validate());
    }

    @Test
    void validateOrFail() {
        assertDoesNotThrow(() -> new TituloEleitor(" 1234 5678 1295 ").validateOrFail());
        ValidationException e =
                assertThrows(
                        ValidationException.class,
                        () -> new TituloEleitor("1234 5678 0094").validateOrFail());
        assertEquals("titulo-eleitor", e.document());
        assertSame(ReasonCode.UNKNOWN_UF, e.reason());
        assertEquals("123456780094", e.normalized());
        assertEquals("titulo-eleitor: unknown_uf", e.getMessage());
    }

    @Test
    void rawStripAndFormat() {
        TituloEleitor doc = new TituloEleitor(" 1234 5678 1295 ");
        assertEquals(" 1234 5678 1295 ", doc.raw());
        assertEquals("123456781295", doc.strip());
        assertEquals("123456781295", doc.format());
    }

    @Test
    void aNullValueIsInvalidFormat() {
        assertEquals(
                new ValidationResult(false, ReasonCode.INVALID_FORMAT, "", null),
                TituloEleitor.validate(null));
        assertFalse(TituloEleitor.isValid(null));
        assertFalse(new TituloEleitor(null).allowList("").isValid());
        assertEquals("", TituloEleitor.strip(null));
        assertEquals("", TituloEleitor.format(null));
        assertEquals("", new TituloEleitor(null).raw());
    }

    @Test
    void staticHelpers() {
        assertEquals(
                new TituloEleitor(" 1234 5678 1295 ").validate(),
                TituloEleitor.validate(" 1234 5678 1295 "));
        assertTrue(TituloEleitor.isValid(" 1234 5678 1295 "));
        assertFalse(TituloEleitor.isValid("1234 5678 0094"));
        assertSame(ReasonCode.UNKNOWN_UF, TituloEleitor.validate("1234 5678 0094").reason());
        assertEquals("123456781295", TituloEleitor.format(" 1234 5678 1295 "));
        assertEquals("123456781295", TituloEleitor.strip(" 1234 5678 1295 "));
    }

    @Test
    void acceptsMaskedAndUnmasked() {
        for (String value :
                List.of(
                        "123456781295",
                        "1234 5678 1295",
                        "3141.5926.12-60",
                        "T\u00edtulo 1234 5678 1295")) {
            assertTrue(new TituloEleitor(value).isValid(), value);
        }
    }

    @Test
    void computesBothCheckDigits() {
        assertNull(reason("000000060400")); // DV1: 6 * 8 = 48, 48 % 11 = 4
        assertNull(reason("100000000124"));
        assertNull(reason("100000002720")); // DV2 igual a 10 dá 0
        assertNull(reason("000000000108"));
        assertNull(reason("500000000108")); // DV1 igual a 10 dá 0
        assertNull(reason("123456780191"));
        assertNull(reason("123456782895"));
        assertNull(reason("999999992801"));
    }

    @Test
    void everyWeightCounts() {
        for (int i = 0; i < 8; i++) {
            char[] serial = "00000000".toCharArray();
            serial[i] = '1';
            int dv1 = (i + 2) % 11 % 10;
            int dv2 = (8 + dv1 * 9) % 11 % 10;
            String value = new String(serial) + "01" + dv1 + dv2;
            assertNull(reason(value), value);
        }
        assertNull(reason("000000001007")); // código de estado 10: 1 * 7 = 7
    }

    @Test
    void checksTheStateCodeAfterTheCheckDigits() {
        for (String value :
                List.of("123456780094", "000000009903", "123456782992", "123456783093")) {
            assertSame(ReasonCode.UNKNOWN_UF, reason(value), value);
        }
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("123456780095"));
    }

    @Test
    void rejectsBadCheckDigits() {
        for (String value :
                List.of("123456781294", "123456781290", "100000000037", "314159261261")) {
            assertSame(ReasonCode.BAD_CHECK_DIGIT, reason(value), value);
        }
    }

    @Test
    void rejectsTheWrongLength() {
        for (String value : List.of("12345678129", "1234567812950", "1234 5678 12", "", "   ")) {
            assertSame(ReasonCode.WRONG_LENGTH, reason(value), value);
        }
        assertSame(ReasonCode.WRONG_LENGTH, reason("12345678129\u0665"));
    }

    @Test
    void rejectsEveryAllSameDigitSequence() {
        for (char d = '0'; d <= '9'; d++) {
            assertSame(ReasonCode.KNOWN_INVALID, reason(String.valueOf(d).repeat(12)));
        }
    }
}
