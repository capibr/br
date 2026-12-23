package io.github.capibr.pis;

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

class PisTest {
    private static ReasonCode reason(String value) {
        return new Pis(value).validate().reason();
    }

    private static DocumentMeta meta() {
        return null;
    }

    @Test
    void richResultOnSuccess() {
        assertEquals(
                new ValidationResult(true, null, "32995061589", meta()),
                new Pis(" 329.95061.58-9 ").validate());
        assertNull(reason(" 329.95061.58-9 "));
    }

    @Test
    void allowListedValuesCarryNoMeta() {
        assertEquals(
                new ValidationResult(true, null, "32995061580", null),
                new Pis("329.95061.58-0").allowList("329.95061.58-0").validate());
    }

    @Test
    void listMethodsReturnThePisForChaining() {
        Pis doc = new Pis(" 329.95061.58-9 ");
        assertSame(
                doc,
                doc.denyList("1").denyList(List.of("2")).allowList("3").allowList(List.of("4")));
        assertNull(doc.validate().reason());
        assertSame(doc, doc.denyList(List.of(" 329.95061.58-9 ")));
        assertSame(ReasonCode.DENIED, doc.validate().reason());
        assertSame(doc, doc.allowList("32995061589"));
        assertEquals(new ValidationResult(true, null, "32995061589", null), doc.validate());
    }

    @Test
    void validateOrFail() {
        assertDoesNotThrow(() -> new Pis(" 329.95061.58-9 ").validateOrFail());
        ValidationException e =
                assertThrows(
                        ValidationException.class,
                        () -> new Pis("329.95061.58-0").validateOrFail());
        assertEquals("pis", e.document());
        assertSame(ReasonCode.BAD_CHECK_DIGIT, e.reason());
        assertEquals("32995061580", e.normalized());
        assertEquals("pis: bad_check_digit", e.getMessage());
    }

    @Test
    void rawStripAndFormat() {
        Pis doc = new Pis(" 329.95061.58-9 ");
        assertEquals(" 329.95061.58-9 ", doc.raw());
        assertEquals("32995061589", doc.strip());
        assertEquals("329.95061.58-9", doc.format());
    }

    @Test
    void aNullValueIsInvalidFormat() {
        assertEquals(
                new ValidationResult(false, ReasonCode.INVALID_FORMAT, "", null),
                Pis.validate(null));
        assertFalse(Pis.isValid(null));
        assertFalse(new Pis(null).allowList("").isValid());
        assertEquals("", Pis.strip(null));
        assertEquals("", Pis.format(null));
        assertEquals("", new Pis(null).raw());
    }

    @Test
    void staticHelpers() {
        assertEquals(new Pis(" 329.95061.58-9 ").validate(), Pis.validate(" 329.95061.58-9 "));
        assertTrue(Pis.isValid(" 329.95061.58-9 "));
        assertFalse(Pis.isValid("329.95061.58-0"));
        assertSame(ReasonCode.BAD_CHECK_DIGIT, Pis.validate("329.95061.58-0").reason());
        assertEquals("329.95061.58-9", Pis.format(" 329.95061.58-9 "));
        assertEquals("32995061589", Pis.strip(" 329.95061.58-9 "));
    }

    @Test
    void acceptsMaskedAndUnmasked() {
        for (String value :
                List.of(
                        "329.95061.58-9",
                        "32995061589",
                        "  329 9506..158-9 \n\t",
                        "PIS 329.95061.58-9")) {
            assertTrue(new Pis(value).isValid(), value);
        }
    }

    @Test
    void aResultOf10Or11Gives0() {
        assertNull(reason("10000000008")); // 11 - 3 = 8
        assertNull(reason("40000000000")); // 11 - 1 = 10 gives 0
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("40000000001"));
        assertNull(reason("76000000000")); // 11 - 0 = 11 gives 0
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("76000000001"));
        assertNull(reason("00000000019")); // 11 - 2 = 9
    }

    @Test
    void everyWeightCounts() {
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
        for (String value : List.of("329.95061.58-0", "19121693120", "923.95061.58-9")) {
            assertSame(ReasonCode.BAD_CHECK_DIGIT, reason(value), value);
        }
    }

    @Test
    void rejectsTheWrongLength() {
        for (String value :
                List.of("3299506158", "329950615890", "329.95061.58", "", "   ", ".-.-")) {
            assertSame(ReasonCode.WRONG_LENGTH, reason(value), value);
        }
    }

    @Test
    void rejectsEveryAllSameDigitSequence() {
        for (char d = '0'; d <= '9'; d++) {
            assertSame(ReasonCode.KNOWN_INVALID, reason(String.valueOf(d).repeat(11)));
        }
        assertNull(reason("11111111116"));
    }

    @Test
    void formatIsBestEffort() {
        for (String value : List.of("3299506158", "329950615890", "")) {
            assertEquals(value, new Pis(value).format());
        }
        assertEquals("3299506158", new Pis("3299506158\u0669").format());
    }
}
