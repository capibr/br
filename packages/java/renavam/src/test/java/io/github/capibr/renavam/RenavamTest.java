package io.github.capibr.renavam;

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

class RenavamTest {
    private static ReasonCode reason(String value) {
        return new Renavam(value).validate().reason();
    }

    private static DocumentMeta meta() {
        return null;
    }

    @Test
    void richResultOnSuccess() {
        assertEquals(
                new ValidationResult(true, null, "60390908553", meta()),
                new Renavam(" 6039 0908-553 ").validate());
        assertNull(reason(" 6039 0908-553 "));
    }

    @Test
    void allowListedValuesCarryNoMeta() {
        assertEquals(
                new ValidationResult(true, null, "60390908550", null),
                new Renavam("6039 0908-550").allowList("6039 0908-550").validate());
    }

    @Test
    void listMethodsReturnTheRenavamForChaining() {
        Renavam doc = new Renavam(" 6039 0908-553 ");
        assertSame(
                doc,
                doc.denyList("1").denyList(List.of("2")).allowList("3").allowList(List.of("4")));
        assertNull(doc.validate().reason());
        assertSame(doc, doc.denyList(List.of(" 6039 0908-553 ")));
        assertSame(ReasonCode.DENIED, doc.validate().reason());
        assertSame(doc, doc.allowList("60390908553"));
        assertEquals(new ValidationResult(true, null, "60390908553", null), doc.validate());
    }

    @Test
    void validateOrFail() {
        assertDoesNotThrow(() -> new Renavam(" 6039 0908-553 ").validateOrFail());
        ValidationException e =
                assertThrows(
                        ValidationException.class,
                        () -> new Renavam("6039 0908-550").validateOrFail());
        assertEquals("renavam", e.document());
        assertSame(ReasonCode.BAD_CHECK_DIGIT, e.reason());
        assertEquals("60390908550", e.normalized());
        assertEquals("renavam: bad_check_digit", e.getMessage());
    }

    @Test
    void rawStripAndFormat() {
        Renavam doc = new Renavam(" 6039 0908-553 ");
        assertEquals(" 6039 0908-553 ", doc.raw());
        assertEquals("60390908553", doc.strip());
        assertEquals("60390908553", doc.format());
    }

    @Test
    void aNullValueIsInvalidFormat() {
        assertEquals(
                new ValidationResult(false, ReasonCode.INVALID_FORMAT, "", null),
                Renavam.validate(null));
        assertFalse(Renavam.isValid(null));
        assertFalse(new Renavam(null).allowList("").isValid());
        assertEquals("", Renavam.strip(null));
        assertEquals("", Renavam.format(null));
        assertEquals("", new Renavam(null).raw());
    }

    @Test
    void staticHelpers() {
        assertEquals(
                new Renavam(" 6039 0908-553 ").validate(), Renavam.validate(" 6039 0908-553 "));
        assertTrue(Renavam.isValid(" 6039 0908-553 "));
        assertFalse(Renavam.isValid("6039 0908-550"));
        assertSame(ReasonCode.BAD_CHECK_DIGIT, Renavam.validate("6039 0908-550").reason());
        assertEquals("60390908553", Renavam.format(" 6039 0908-553 "));
        assertEquals("60390908553", Renavam.strip(" 6039 0908-553 "));
    }

    @Test
    void acceptsMaskedAndUnmasked() {
        for (String value :
                List.of(
                        "60390908553",
                        " 6039 0908-553 ",
                        "34.118.026-873",
                        "RENAVAM 60390908553")) {
            assertTrue(new Renavam(value).isValid(), value);
        }
    }

    @Test
    void aResultOf10Or11Gives0() {
        assertNull(reason("10000000008")); // 11 - 3 = 8
        assertNull(reason("12629629637")); // 11 - 4 = 7
        assertNull(reason("10876543210")); // 11 - 1 = 10 dá 0
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("10876543211"));
        assertNull(reason("00100000010")); // 11 - 0 = 11 dá 0
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("00100000011"));
        assertNull(reason("00000000019")); // 11 - 2 = 9
    }

    @Test
    void everyWeightCounts() {
        // Um dígito diferente de zero por posição: só o peso dele decide o dígito verificador.
        int[] weights = {3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
        for (int i = 0; i < 10; i++) {
            char[] base = "0000000000".toCharArray();
            base[i] = '1';
            int dv = 11 - weights[i] % 11;
            String value = new String(base) + (dv >= 10 ? 0 : dv);
            assertNull(reason(value), value);
        }
    }

    @Test
    void rejectsBadCheckDigits() {
        for (String value : List.of("60390908550", "34118026870", "60390908554", "10000000000")) {
            assertSame(ReasonCode.BAD_CHECK_DIGIT, reason(value), value);
        }
    }

    @Test
    void rejectsTheWrongLength() {
        for (String value : List.of("6039090855", "603909085530", "", "RENAVAM", "390908553")) {
            assertSame(ReasonCode.WRONG_LENGTH, reason(value), value);
        }
        assertSame(ReasonCode.WRONG_LENGTH, reason("6039090855\u0663"));
    }

    @Test
    void rejectsEveryAllSameDigitSequence() {
        for (char d = '0'; d <= '9'; d++) {
            assertSame(ReasonCode.KNOWN_INVALID, reason(String.valueOf(d).repeat(11)));
        }
    }
}
