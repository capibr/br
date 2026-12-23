package io.github.capibr.cnh;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationException;
import io.github.capibr.core.ValidationResult;
import java.util.List;
import org.junit.jupiter.api.Test;

class CnhTest {
    private static ReasonCode reason(String value) {
        return new Cnh(value).validate().reason();
    }

    @Test
    void acceptsMaskedAndUnmasked() {
        for (String value :
                List.of("22522791508", "225.227.915-08", "  225227915-08 ", "CNH 225227915/08")) {
            assertTrue(new Cnh(value).isValid(), value);
        }
    }

    @Test
    void richResultHasNoMeta() {
        assertEquals(
                new ValidationResult(true, null, "22522791508", null),
                new Cnh("225.227.915-08").validate());
    }

    @Test
    void handlesTheOverflowOfBothCheckDigits() {
        assertNull(reason("10005500000")); // DV1 overflows (sum1 % 11 == 10)
        assertNull(reason("00000000994")); // DV1 overflows and DV2 wraps to 9
        assertNull(reason("90000000049"));
        assertNull(reason("00000001460"));
        assertNull(reason("73000000000")); // DV2 of 10 gives 0
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("10005500009"));
    }

    @Test
    void rejectsBadCheckDigits() {
        for (String value : List.of("22522791509", "22522791518", "22522791500", "92079525000")) {
            assertSame(ReasonCode.BAD_CHECK_DIGIT, reason(value), value);
        }
    }

    @Test
    void validatesDiverseNumbersToKillWeightMutations() {
        for (String value :
                List.of(
                        "12345678900",
                        "98765432100",
                        "31415926535",
                        "27182818284",
                        "16180339887")) {
            String base = value.substring(0, 9);
            boolean found = false;
            for (int dv = 0; dv < 100; dv++) {
                String candidate = base + String.format("%02d", dv);
                if (Cnh.isValid(candidate)) {
                    assertFalse(found, candidate);
                    found = true;
                }
            }
            assertTrue(found, base);
        }
    }

    @Test
    void rejectsTheWrongLength() {
        for (String value : List.of("2252279150", "225227915080", "", "CNH", "1111111111")) {
            assertSame(ReasonCode.WRONG_LENGTH, reason(value), value);
        }
    }

    @Test
    void rejectsEveryAllSameDigitSequence() {
        for (char d = '0'; d <= '9'; d++) {
            assertSame(ReasonCode.KNOWN_INVALID, reason(String.valueOf(d).repeat(11)));
        }
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("00000000001"));
    }

    @Test
    void listsOverrideTheCheckAndIgnoreTheMask() {
        assertTrue(new Cnh("22522791509").allowList(List.of("225.227.915-09")).isValid());
        assertSame(
                ReasonCode.DENIED,
                new Cnh("225.227.915-08").denyList(List.of("22522791508")).validate().reason());
    }

    @Test
    void listMethodsReturnTheCnhForChaining() {
        Cnh doc = new Cnh("22522791508");
        assertSame(
                doc,
                doc.denyList("1").denyList(List.of("2")).allowList("3").allowList(List.of("4")));
        assertSame(doc, doc.denyList("225.227.915-08"));
        assertSame(ReasonCode.DENIED, doc.validate().reason());
    }

    @Test
    void validateOrFail() {
        assertDoesNotThrow(() -> new Cnh("22522791508").validateOrFail());
        ValidationException e =
                assertThrows(
                        ValidationException.class,
                        () -> new Cnh("225.227.915-09").validateOrFail());
        assertEquals("cnh", e.document());
        assertSame(ReasonCode.BAD_CHECK_DIGIT, e.reason());
        assertEquals("22522791509", e.normalized());
        assertEquals("cnh: bad_check_digit", e.getMessage());
    }

    @Test
    void rawStripAndFormat() {
        Cnh doc = new Cnh(" 225.227.915-08 ");
        assertEquals(" 225.227.915-08 ", doc.raw());
        assertEquals("22522791508", doc.strip());
        assertEquals("22522791508", doc.format());
    }

    @Test
    void onlyAsciiDigitsCount() {
        assertSame(ReasonCode.WRONG_LENGTH, reason("2252279150\u0668"));
    }

    @Test
    void aNullValueIsInvalidFormat() {
        assertEquals(
                new ValidationResult(false, ReasonCode.INVALID_FORMAT, "", null),
                Cnh.validate(null));
        assertFalse(Cnh.isValid(null));
        assertEquals("", Cnh.strip(null));
        assertEquals("", Cnh.format(null));
    }

    @Test
    void staticHelpers() {
        assertEquals(
                new ValidationResult(true, null, "22522791508", null), Cnh.validate("22522791508"));
        assertTrue(Cnh.isValid("22522791508"));
        assertFalse(Cnh.isValid("22522791509"));
        assertEquals("22522791508", Cnh.format("225.227.915-08"));
        assertEquals("22522791508", Cnh.strip("225.227.915-08"));
    }
}
