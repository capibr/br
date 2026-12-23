package io.github.capibr.licenseplate;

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

class PlacaTest {
    private static ReasonCode reason(String value) {
        return new Placa(value).validate().reason();
    }

    private static DocumentMeta meta() {
        return DocumentMeta.builder().pattern("old").build();
    }

    @Test
    void richResultOnSuccess() {
        assertEquals(
                new ValidationResult(true, null, "ABC1234", meta()),
                new Placa(" abc-1234 ").validate());
        assertNull(reason(" abc-1234 "));
    }

    @Test
    void allowListedValuesCarryNoMeta() {
        assertEquals(
                new ValidationResult(true, null, "AB1CD23", null),
                new Placa("ab1-cd23").allowList("ab1-cd23").validate());
    }

    @Test
    void listMethodsReturnThePlacaForChaining() {
        Placa doc = new Placa(" abc-1234 ");
        assertSame(
                doc,
                doc.denyList("1").denyList(List.of("2")).allowList("3").allowList(List.of("4")));
        assertNull(doc.validate().reason());
        assertSame(doc, doc.denyList(List.of(" abc-1234 ")));
        assertSame(ReasonCode.DENIED, doc.validate().reason());
        assertSame(doc, doc.allowList("ABC1234"));
        assertEquals(new ValidationResult(true, null, "ABC1234", null), doc.validate());
    }

    @Test
    void validateOrFail() {
        assertDoesNotThrow(() -> new Placa(" abc-1234 ").validateOrFail());
        ValidationException e =
                assertThrows(
                        ValidationException.class, () -> new Placa("ab1-cd23").validateOrFail());
        assertEquals("license-plate", e.document());
        assertSame(ReasonCode.INVALID_FORMAT, e.reason());
        assertEquals("AB1CD23", e.normalized());
        assertEquals("license-plate: invalid_format", e.getMessage());
    }

    @Test
    void rawStripAndFormat() {
        Placa doc = new Placa(" abc-1234 ");
        assertEquals(" abc-1234 ", doc.raw());
        assertEquals("ABC1234", doc.strip());
        assertEquals("ABC-1234", doc.format());
    }

    @Test
    void aNullValueIsInvalidFormat() {
        assertEquals(
                new ValidationResult(false, ReasonCode.INVALID_FORMAT, "", null),
                Placa.validate(null));
        assertFalse(Placa.isValid(null));
        assertFalse(new Placa(null).allowList("").isValid());
        assertEquals("", Placa.strip(null));
        assertEquals("", Placa.format(null));
        assertEquals("", new Placa(null).raw());
    }

    @Test
    void staticHelpers() {
        assertEquals(new Placa(" abc-1234 ").validate(), Placa.validate(" abc-1234 "));
        assertTrue(Placa.isValid(" abc-1234 "));
        assertFalse(Placa.isValid("ab1-cd23"));
        assertSame(ReasonCode.INVALID_FORMAT, Placa.validate("ab1-cd23").reason());
        assertEquals("ABC-1234", Placa.format(" abc-1234 "));
        assertEquals("ABC1234", Placa.strip(" abc-1234 "));
    }

    private static String pattern(String value) {
        return new Placa(value).validate().meta().pattern();
    }

    @Test
    void acceptsBothLayouts() {
        assertEquals("mercosul", pattern("BRA1A23"));
        assertEquals("mercosul", pattern("bra-1a23"));
        assertEquals("old", pattern("ABC-1234"));
        assertEquals("old", pattern(" abc 1234 "));
        assertEquals("mercosul", pattern("AZZ9Z99"));
        assertEquals("old", pattern("ZZA9099"));
        assertEquals(
                new ValidationResult(
                        true, null, "BRA1A23", DocumentMeta.builder().pattern("mercosul").build()),
                Placa.validate("BRA1A23"));
    }

    @Test
    void rejectsTheWrongLength() {
        for (String value : List.of("BRA1A2", "BRA1A234", "", "BR", "ABC-12345", "ABC-123")) {
            assertSame(ReasonCode.WRONG_LENGTH, reason(value), value);
        }
    }

    @Test
    void rejectsALayoutThatIsNeither() {
        for (String value :
                List.of(
                        "AB1CD23", "ABCD123", "1234567", "BRA1AA3", "BRA11A3", "BRAAA23", "1RA1A23",
                        "1BC1234", "AB11234", "ABC123A", "ABC12A4")) {
            assertSame(ReasonCode.INVALID_FORMAT, reason(value), value);
        }
    }

    @Test
    void uppercasesAsciiLettersOnlyAndRemovesEverythingElse() {
        assertEquals("BRA1A23", new Placa("b.r.a-1.a.2.3").strip());
        assertEquals(
                "BRA1A23", new Placa("\u00df\u0131\u00c1\uff21\u0663\u00e9\u00a0BRA1A23").strip());
        assertEquals("AZ09", new Placa("@[`{az/:09").strip());
        assertSame(ReasonCode.WRONG_LENGTH, reason("\u00dfB1C23"));
        assertSame(ReasonCode.WRONG_LENGTH, reason("\u0131BC1D23")); // i sem ponto
    }

    @Test
    void formatAddsTheHyphenToAnOldPlateOnly() {
        assertEquals("ABC-1234", new Placa("abc1234").format());
        assertEquals("ABC-1234", new Placa("ABC-1234").format());
        assertEquals("BRA1A23", new Placa("bra-1a23").format());
        for (String value : List.of("ABC123", "ABC12345", "AB11234", "ABCD234")) {
            assertEquals(value, new Placa(value).format());
        }
    }

    @Test
    void answersA1MbInputInLinearTime() {
        String value = "a".repeat(1024 * 1024);
        assertSame(ReasonCode.WRONG_LENGTH, reason(value));
        assertEquals("A".repeat(1024 * 1024), new Placa(value).format());
    }
}
