package io.github.capibr.pix;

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

class PixTest {
    private static ReasonCode reason(String value) {
        return new Pix(value).validate().reason();
    }

    private static DocumentMeta meta() {
        return DocumentMeta.builder().keyType("email").build();
    }

    @Test
    void richResultOnSuccess() {
        assertEquals(
                new ValidationResult(true, null, "pix@bcb.gov.br", meta()),
                new Pix(" pix@bcb.gov.br ").validate());
        assertNull(reason(" pix@bcb.gov.br "));
    }

    @Test
    void allowListedValuesCarryNoMeta() {
        assertEquals(
                new ValidationResult(true, null, "52998224724", null),
                new Pix("52998224724").allowList("52998224724").validate());
    }

    @Test
    void listMethodsReturnThePixForChaining() {
        Pix doc = new Pix(" pix@bcb.gov.br ");
        assertSame(
                doc,
                doc.denyList("1").denyList(List.of("2")).allowList("3").allowList(List.of("4")));
        assertNull(doc.validate().reason());
        assertSame(doc, doc.denyList(List.of(" pix@bcb.gov.br ")));
        assertSame(ReasonCode.DENIED, doc.validate().reason());
        assertSame(doc, doc.allowList("pix@bcb.gov.br"));
        assertEquals(new ValidationResult(true, null, "pix@bcb.gov.br", null), doc.validate());
    }

    @Test
    void validateOrFail() {
        assertDoesNotThrow(() -> new Pix(" pix@bcb.gov.br ").validateOrFail());
        ValidationException e =
                assertThrows(
                        ValidationException.class, () -> new Pix("52998224724").validateOrFail());
        assertEquals("pix", e.document());
        assertSame(ReasonCode.BAD_CHECK_DIGIT, e.reason());
        assertEquals("52998224724", e.normalized());
        assertEquals("pix: bad_check_digit", e.getMessage());
    }

    @Test
    void rawStripAndFormat() {
        Pix doc = new Pix(" pix@bcb.gov.br ");
        assertEquals(" pix@bcb.gov.br ", doc.raw());
        assertEquals("pix@bcb.gov.br", doc.strip());
        assertEquals("pix@bcb.gov.br", doc.format());
    }

    @Test
    void aNullValueIsInvalidFormat() {
        assertEquals(
                new ValidationResult(false, ReasonCode.INVALID_FORMAT, "", null),
                Pix.validate(null));
        assertFalse(Pix.isValid(null));
        assertFalse(new Pix(null).allowList("").isValid());
        assertEquals("", Pix.strip(null));
        assertEquals("", Pix.format(null));
        assertEquals("", new Pix(null).raw());
    }

    @Test
    void staticHelpers() {
        assertEquals(new Pix(" pix@bcb.gov.br ").validate(), Pix.validate(" pix@bcb.gov.br "));
        assertTrue(Pix.isValid(" pix@bcb.gov.br "));
        assertFalse(Pix.isValid("52998224724"));
        assertSame(ReasonCode.BAD_CHECK_DIGIT, Pix.validate("52998224724").reason());
        assertEquals("pix@bcb.gov.br", Pix.format(" pix@bcb.gov.br "));
        assertEquals("pix@bcb.gov.br", Pix.strip(" pix@bcb.gov.br "));
    }

    private static String keyType(String value) {
        return new Pix(value).validate().meta().keyType();
    }

    @Test
    void detectsEachKeyType() {
        assertEquals("cpf", keyType("52998224725"));
        assertEquals("cnpj", keyType("84773274000103"));
        assertEquals("email", keyType("pix@bcb.gov.br"));
        assertEquals("phone", keyType("+5511987654321"));
        assertEquals("evp", keyType("550e8400-e29b-41d4-a716-446655440000"));
    }

    @Test
    void cpfAndCnpjKeysGoThroughTheirValidators() {
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("52998224724"));
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("11111111111"));
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("84773274000104"));
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("00000000000000"));
    }

    @Test
    void cpfAndCnpjKeysAreUnmaskedDigits() {
        for (String value :
                List.of(
                        "529.982.247-25",
                        "84.773.274/0001-03",
                        "12ABC34501DE35",
                        "5299822472\u0665",
                        "847732740001030",
                        "5299822472",
                        "529982247250")) {
            assertSame(ReasonCode.INVALID_FORMAT, reason(value), value);
        }
    }

    @Test
    void emailShapeAndLength() {
        assertNull(reason("a.b+c@d-e.f.g"));
        assertNull(reason("jo\u00e3o@exemplo.com.br"));
        for (String value :
                List.of(
                        "notanemail@",
                        "@bcb.gov.br",
                        "pix@bcb",
                        "pix@bcb.",
                        "a@b@c.d",
                        "pix @bcb.gov.br")) {
            assertSame(ReasonCode.INVALID_FORMAT, reason(value), value);
        }
        for (String space : List.of("\t", "\n", "\u000B", "\f", "\r")) {
            assertSame(ReasonCode.INVALID_FORMAT, reason("pix@bcb" + space + "gov.br"), space);
            assertSame(ReasonCode.INVALID_FORMAT, reason("p" + space + "x@bcb.gov.br"), space);
            assertSame(ReasonCode.INVALID_FORMAT, reason("pix@b" + space + "b.gov.br"), space);
        }
        // Só os espaços em branco ASCII são recusados; os outros espaços verticais do \v de Java
        // são aceitos.
        for (String space : List.of("\u00a0", "\u0085", "\u2028", "\u2029")) {
            assertNull(reason("pix@bcb.gov" + space + "br"), space);
            assertNull(reason("p" + space + "x@bcb.gov.br"), space);
        }
        assertNull(reason("a".repeat(71) + "@x.com"));
        assertSame(ReasonCode.INVALID_FORMAT, reason("a".repeat(72) + "@x.com"));
    }

    @Test
    void countsTheEmailLengthInUtf8Bytes() {
        assertNull(reason("\u00e9" + "a".repeat(69) + "@x.com"));
        assertSame(ReasonCode.INVALID_FORMAT, reason("\u00e9\u00e9" + "a".repeat(68) + "@x.com"));
        assertNull(reason("\u0800" + "a".repeat(68) + "@x.com"));
        assertSame(ReasonCode.INVALID_FORMAT, reason("\u0800" + "a".repeat(69) + "@x.com"));
        assertNull(reason("\ud800" + "a".repeat(68) + "@x.com"));
        assertSame(ReasonCode.INVALID_FORMAT, reason("\ud800" + "a".repeat(69) + "@x.com"));
        assertNull(reason("a".repeat(67) + "\udc00@x.com"));
        assertNull(reason("\ud83d\ude00" + "a".repeat(67) + "@x.com"));
        assertSame(ReasonCode.INVALID_FORMAT, reason("\ud83d\ude00" + "a".repeat(68) + "@x.com"));
        assertNull(reason("\u07ff" + "a".repeat(69) + "@x.com"));
        assertNull(reason("\u007f" + "a".repeat(70) + "@x.com"));
        assertSame(ReasonCode.INVALID_FORMAT, reason("\u007f" + "a".repeat(71) + "@x.com"));
    }

    @Test
    void utf8LengthCountsEachCodePoint() {
        assertEquals(0, Pix.utf8Length(""));
        assertEquals(1, Pix.utf8Length("\u007f"));
        assertEquals(2, Pix.utf8Length("\u0080"));
        assertEquals(2, Pix.utf8Length("\u07ff"));
        assertEquals(3, Pix.utf8Length("\u0800"));
        assertEquals(3, Pix.utf8Length("\uffff"));
        assertEquals(4, Pix.utf8Length("\ud83d\ude00")); // um par: um code point de 4 bytes
        assertEquals(3, Pix.utf8Length("\ud83d")); // high surrogate sozinho no fim
        assertEquals(4, Pix.utf8Length("\ud83dA")); // high surrogate sozinho, depois 'A'
        assertEquals(6, Pix.utf8Length("\ud83d\u0800")); // high surrogate sozinho, depois U+0800
        assertEquals(6, Pix.utf8Length("\u0800\ude00")); // U+0800, depois um low surrogate sozinho
        assertEquals(3, Pix.utf8Length("\ude00")); // low surrogate sozinho
        assertEquals(6, Pix.utf8Length("\ude00\ud83d")); // low e depois high: dois sozinhos
        assertEquals(5, Pix.utf8Length("A\ud83d\ude00"));
    }

    @Test
    void phoneInE164() {
        for (String value : List.of("+5511987654321", "+12025550123", "+551", "+111111111111111")) {
            assertNull(reason(value), value);
        }
        for (String value :
                List.of(
                        "+55",
                        "+1111111111111111",
                        "+0511987654321",
                        "++55119",
                        "+55 11 98765-4321")) {
            assertSame(ReasonCode.INVALID_FORMAT, reason(value), value);
        }
        assertSame(ReasonCode.INVALID_FORMAT, reason("+5511\u0669"));
        assertSame(ReasonCode.INVALID_FORMAT, reason("5511987654321"));
    }

    @Test
    void randomKeyIsAUuidInAnyCase() {
        assertNull(reason("F81D4FAE-7DEC-11D0-A765-00A0C91E6BF6"));
        assertNull(reason("f81d4fae-7dec-11d0-a765-00a0c91e6bf6"));
        for (String value :
                List.of(
                        "550e8400-e29b-41d4-a716-44665544000g",
                        "550e8400e29b41d4a716446655440000",
                        "550e8400-e29b-41d4-a716-4466554400000",
                        "not-a-uuid-value")) {
            assertSame(ReasonCode.INVALID_FORMAT, reason(value), value);
        }
    }

    @Test
    void trimsWhatPhpTrimsAndNothingElse() {
        assertEquals("52998224725", new Pix("\0\u000B 52998224725 \t\n\r").strip());
        assertEquals("52998224725", new Pix("52998224725\0").strip());
        assertEquals("\f52998224725", new Pix("\f52998224725").strip());
        assertEquals("\u00a052998224725", new Pix("\u00a052998224725").strip());
        assertEquals("a \t b", new Pix(" a \t b ").strip());
        assertEquals("", new Pix(" \t\n\r\0\u000B").strip());
        assertSame(ReasonCode.INVALID_FORMAT, reason("   "));
        assertSame(ReasonCode.INVALID_FORMAT, reason(""));
    }

    @Test
    void theKeyTypeCodes() {
        assertEquals(
                List.of("cpf", "cnpj", "email", "phone", "evp"),
                java.util.Arrays.stream(PixKeyType.values()).map(PixKeyType::code).toList());
        assertEquals("evp", PixKeyType.EVP.toString());
    }
}
