package io.github.capibr.certidao;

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

class CertidaoTest {
    private static ReasonCode reason(String value) {
        return new Certidao(value).validate().reason();
    }

    private static DocumentMeta meta() {
        return DocumentMeta.builder().type("birth").build();
    }

    @Test
    void richResultOnSuccess() {
        assertEquals(
                new ValidationResult(true, null, "00188301551987100018050000056665", meta()),
                new Certidao("001883 01 55 1987 1 00018 050 0000566 65").validate());
        assertNull(reason("001883 01 55 1987 1 00018 050 0000566 65"));
    }

    @Test
    void allowListedValuesCarryNoMeta() {
        assertEquals(
                new ValidationResult(true, null, "123", null),
                new Certidao("1.2.3").allowList("1.2.3").validate());
    }

    @Test
    void listMethodsReturnTheCertidaoForChaining() {
        Certidao doc = new Certidao("001883 01 55 1987 1 00018 050 0000566 65");
        assertSame(
                doc,
                doc.denyList("1").denyList(List.of("2")).allowList("3").allowList(List.of("4")));
        assertNull(doc.validate().reason());
        assertSame(doc, doc.denyList(List.of("001883 01 55 1987 1 00018 050 0000566 65")));
        assertSame(ReasonCode.DENIED, doc.validate().reason());
        assertSame(doc, doc.allowList("00188301551987100018050000056665"));
        assertEquals(
                new ValidationResult(true, null, "00188301551987100018050000056665", null),
                doc.validate());
    }

    @Test
    void validateOrFail() {
        assertDoesNotThrow(
                () -> new Certidao("001883 01 55 1987 1 00018 050 0000566 65").validateOrFail());
        ValidationException e =
                assertThrows(
                        ValidationException.class, () -> new Certidao("1.2.3").validateOrFail());
        assertEquals("certidao", e.document());
        assertSame(ReasonCode.WRONG_LENGTH, e.reason());
        assertEquals("123", e.normalized());
        assertEquals("certidao: wrong_length", e.getMessage());
    }

    @Test
    void rawStripAndFormat() {
        Certidao doc = new Certidao("001883 01 55 1987 1 00018 050 0000566 65");
        assertEquals("001883 01 55 1987 1 00018 050 0000566 65", doc.raw());
        assertEquals("00188301551987100018050000056665", doc.strip());
        assertEquals("00188301551987100018050000056665", doc.format());
    }

    @Test
    void aNullValueIsInvalidFormat() {
        assertEquals(
                new ValidationResult(false, ReasonCode.INVALID_FORMAT, "", null),
                Certidao.validate(null));
        assertFalse(Certidao.isValid(null));
        assertFalse(new Certidao(null).allowList("").isValid());
        assertEquals("", Certidao.strip(null));
        assertEquals("", Certidao.format(null));
        assertEquals("", new Certidao(null).raw());
    }

    @Test
    void staticHelpers() {
        assertEquals(
                new Certidao("001883 01 55 1987 1 00018 050 0000566 65").validate(),
                Certidao.validate("001883 01 55 1987 1 00018 050 0000566 65"));
        assertTrue(Certidao.isValid("001883 01 55 1987 1 00018 050 0000566 65"));
        assertFalse(Certidao.isValid("1.2.3"));
        assertSame(ReasonCode.WRONG_LENGTH, Certidao.validate("1.2.3").reason());
        assertEquals(
                "00188301551987100018050000056665",
                Certidao.format("001883 01 55 1987 1 00018 050 0000566 65"));
        assertEquals(
                "00188301551987100018050000056665",
                Certidao.strip("001883 01 55 1987 1 00018 050 0000566 65"));
    }

    private static final String VALID = "00188301551987100018050000056665";

    private static String kind(String value) {
        return new Certidao(value).validate().meta().type();
    }

    @Test
    void acceptsMaskedAndUnmasked() {
        for (String value :
                List.of(
                        VALID,
                        "001883.01.55.1987.1.00018.050.0000566-65",
                        "Matr\u00edcula: " + VALID)) {
            assertTrue(new Certidao(value).isValid(), value);
        }
    }

    @Test
    void mapsTheBookTypeToTheCertificateKind() {
        assertEquals("birth", kind(VALID));
        assertEquals("marriage", kind("00188301551987200018050000056601"));
        assertEquals("marriage", kind("00188301551987300018050000056654"));
        assertEquals("death", kind("00188301551987400018050000056615"));
        assertEquals("stillbirth", kind("00188301551987500018050000056643"));
        assertEquals("other", kind("00188301551987700018050000056632"));
        assertEquals(
                DocumentMeta.builder().build(),
                new Certidao("00188301551987600018050000056698").validate().meta());
    }

    @Test
    void aRemainderOf10Gives1() {
        assertNull(reason("00000101551987100018050000056615"));
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("00000101551987100018050000056605"));
        assertNull(reason("00000501551987100018050000056651"));
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("00000501551987100018050000056650"));
    }

    @Test
    void rejectsBadCheckDigits() {
        for (String value :
                List.of(
                        "00188301551987100018050000056600",
                        "00188301551987100018050000056673",
                        "00188301551987100018050000056666",
                        "00188301551987100018050000065665")) {
            assertSame(ReasonCode.BAD_CHECK_DIGIT, reason(value), value);
        }
    }

    @Test
    void rejectsTheWrongLength() {
        for (String value :
                List.of(
                        "",
                        "123",
                        VALID.substring(0, 31),
                        VALID + "0",
                        "0018830155198710001805000005666A")) {
            assertSame(ReasonCode.WRONG_LENGTH, reason(value), value);
        }
    }
}
