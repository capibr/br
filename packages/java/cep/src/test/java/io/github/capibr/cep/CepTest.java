package io.github.capibr.cep;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationException;
import io.github.capibr.core.ValidationResult;
import java.util.List;
import org.junit.jupiter.api.Test;

class CepTest {
    private static ReasonCode reason(String value) {
        return new Cep(value).validate().reason();
    }

    @Test
    void acceptsMaskedAndUnmasked() {
        for (String value :
                List.of("78000-000", "78000000", "01001-000", "78.000-000", " 78000 000 ")) {
            assertTrue(new Cep(value).isValid(), value);
        }
    }

    @Test
    void richResultHasNoMeta() {
        assertEquals(
                new ValidationResult(true, null, "78000000", null),
                new Cep("78000-000").validate());
    }

    @Test
    void rejectsTheWrongLength() {
        for (String value : List.of("78000-00", "780000000", "", "   ", "abc", "1234567")) {
            assertSame(ReasonCode.WRONG_LENGTH, reason(value), value);
        }
    }

    @Test
    void onlyAsciiDigitsCount() {
        assertEquals("7800000", new Cep("7800000\u0663").strip());
        assertSame(ReasonCode.WRONG_LENGTH, reason("7800000\uff10"));
    }

    @Test
    void listsOverrideTheLengthAndIgnoreTheMask() {
        assertTrue(new Cep("123").allowList(List.of("123")).isValid());
        assertSame(
                ReasonCode.DENIED,
                new Cep("78000-000").denyList(List.of("78000000")).validate().reason());
    }

    @Test
    void listMethodsReturnTheCepForChaining() {
        Cep doc = new Cep("78000-000");
        assertSame(
                doc,
                doc.denyList("1").denyList(List.of("2")).allowList("3").allowList(List.of("4")));
        assertSame(doc, doc.denyList("78000000"));
        assertSame(ReasonCode.DENIED, doc.validate().reason());
    }

    @Test
    void validateOrFail() {
        assertDoesNotThrow(() -> new Cep("78000-000").validateOrFail());
        ValidationException e =
                assertThrows(ValidationException.class, () -> new Cep("78000-00").validateOrFail());
        assertEquals("cep", e.document());
        assertSame(ReasonCode.WRONG_LENGTH, e.reason());
        assertEquals("7800000", e.normalized());
        assertEquals("cep: wrong_length", e.getMessage());
    }

    @Test
    void rawStripAndFormat() {
        Cep doc = new Cep(" 78.000-000 ");
        assertEquals(" 78.000-000 ", doc.raw());
        assertEquals("78000000", doc.strip());
        assertEquals("78000-000", doc.format());
    }

    @Test
    void formatIsBestEffort() {
        for (String value : List.of("7800000", "780000000", "")) {
            assertEquals(value, new Cep(value).format());
        }
        assertEquals("7800000", new Cep("7800000\u0663\u0663").format());
    }

    @Test
    void aNullValueIsInvalidFormat() {
        assertEquals(
                new ValidationResult(false, ReasonCode.INVALID_FORMAT, "", null),
                Cep.validate(null));
        assertFalse(Cep.isValid(null));
        assertEquals("", Cep.strip(null));
        assertEquals("", Cep.format(null));
    }

    @Test
    void staticHelpers() {
        assertEquals(new ValidationResult(true, null, "78000000", null), Cep.validate("78000-000"));
        assertTrue(Cep.isValid("78000-000"));
        assertFalse(Cep.isValid("78000-00"));
        assertEquals("78000-000", Cep.format("78000000"));
        assertEquals("78000000", Cep.strip("78.000-000"));
    }
}
