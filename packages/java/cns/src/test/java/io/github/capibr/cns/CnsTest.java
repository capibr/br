package io.github.capibr.cns;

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

class CnsTest {
    private static ReasonCode reason(String value) {
        return new Cns(value).validate().reason();
    }

    private static DocumentMeta meta() {
        return DocumentMeta.builder().type("provisional").build();
    }

    @Test
    void richResultOnSuccess() {
        assertEquals(
                new ValidationResult(true, null, "700000000000005", meta()),
                new Cns(" 7000-0000-0000-005 ").validate());
        assertNull(reason(" 7000-0000-0000-005 "));
    }

    @Test
    void allowListedValuesCarryNoMeta() {
        assertEquals(
                new ValidationResult(true, null, "300000000000000", null),
                new Cns("300 0000 0000 0000").allowList("300 0000 0000 0000").validate());
    }

    @Test
    void listMethodsReturnTheCnsForChaining() {
        Cns doc = new Cns(" 7000-0000-0000-005 ");
        assertSame(
                doc,
                doc.denyList("1").denyList(List.of("2")).allowList("3").allowList(List.of("4")));
        assertNull(doc.validate().reason());
        assertSame(doc, doc.denyList(List.of(" 7000-0000-0000-005 ")));
        assertSame(ReasonCode.DENIED, doc.validate().reason());
        assertSame(doc, doc.allowList("700000000000005"));
        assertEquals(new ValidationResult(true, null, "700000000000005", null), doc.validate());
    }

    @Test
    void validateOrFail() {
        assertDoesNotThrow(() -> new Cns(" 7000-0000-0000-005 ").validateOrFail());
        ValidationException e =
                assertThrows(
                        ValidationException.class,
                        () -> new Cns("300 0000 0000 0000").validateOrFail());
        assertEquals("cns", e.document());
        assertSame(ReasonCode.INVALID_FORMAT, e.reason());
        assertEquals("300000000000000", e.normalized());
        assertEquals("cns: invalid_format", e.getMessage());
    }

    @Test
    void rawStripAndFormat() {
        Cns doc = new Cns(" 7000-0000-0000-005 ");
        assertEquals(" 7000-0000-0000-005 ", doc.raw());
        assertEquals("700000000000005", doc.strip());
        assertEquals("700 0000 0000 0005", doc.format());
    }

    @Test
    void aNullValueIsInvalidFormat() {
        assertEquals(
                new ValidationResult(false, ReasonCode.INVALID_FORMAT, "", null),
                Cns.validate(null));
        assertFalse(Cns.isValid(null));
        assertFalse(new Cns(null).allowList("").isValid());
        assertEquals("", Cns.strip(null));
        assertEquals("", Cns.format(null));
        assertEquals("", new Cns(null).raw());
    }

    @Test
    void staticHelpers() {
        assertEquals(
                new Cns(" 7000-0000-0000-005 ").validate(), Cns.validate(" 7000-0000-0000-005 "));
        assertTrue(Cns.isValid(" 7000-0000-0000-005 "));
        assertFalse(Cns.isValid("300 0000 0000 0000"));
        assertSame(ReasonCode.INVALID_FORMAT, Cns.validate("300 0000 0000 0000").reason());
        assertEquals("700 0000 0000 0005", Cns.format(" 7000-0000-0000-005 "));
        assertEquals("700000000000005", Cns.strip(" 7000-0000-0000-005 "));
    }

    private static String kind(String value) {
        return new Cns(value).validate().meta().type();
    }

    @Test
    void definitiveCardsComeFromAPis() {
        assertEquals(
                new ValidationResult(
                        true,
                        null,
                        "100000000060018",
                        DocumentMeta.builder().type("definitive").build()),
                new Cns("100 0000 0006 0018").validate());
        for (String value : List.of("100000000000007", "200000000000003", "298765432100018")) {
            assertEquals("definitive", kind(value), value);
        }
        assertNull(reason("100000000080000")); // DV 11 gives 0, suffix 000
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("100000000080001"));
        assertNull(reason("100000000060018")); // DV 10: sum + 2, suffix 001
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("100000000060008"));
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("100000000060019"));
        assertNull(reason("100000000000007")); // suffix 000 and the DV
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("100000000000107"));
        assertNull(reason("200000000020004")); // 2 * 15 + 2 * 5 = 40, 40 % 11 = 7: DV 4
    }

    @Test
    void provisionalCardsNeedASumDivisibleBy11() {
        for (String value : List.of("800000000000001", "900000000000008", "799999999999994")) {
            assertEquals("provisional", kind(value), value);
        }
        for (String value : List.of("700000000000004", "800000000000002", "900000000000009")) {
            assertSame(ReasonCode.BAD_CHECK_DIGIT, reason(value), value);
        }
    }

    @Test
    void anyOtherLeadingDigitIsInvalidFormat() {
        for (char first : "03456".toCharArray()) {
            assertSame(ReasonCode.INVALID_FORMAT, reason(first + "0".repeat(14)));
        }
    }

    @Test
    void rejectsTheWrongLength() {
        for (String value : List.of("10000000006001", "1000000000600180", "", "   ")) {
            assertSame(ReasonCode.WRONG_LENGTH, reason(value), value);
        }
    }

    @Test
    void formatIsBestEffort() {
        for (String value : List.of("70000000000000", "7000000000000050", "")) {
            assertEquals(value, new Cns(value).format());
        }
    }
}
