package io.github.capibr.core;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AbstractValidatableDocumentTest {
    /**
     * Um documento cuja verificação própria sempre responde {@code reason}; sanitize é a
     * identidade.
     */
    static final class FixedDoc extends AbstractValidatableDocument {
        private final ReasonCode reason;
        int checked;

        FixedDoc(String value, ReasonCode reason) {
            super(value);
            this.reason = reason;
        }

        @Override
        protected String documentName() {
            return "test";
        }

        @Override
        protected String sanitize(String value) {
            return value;
        }

        @Override
        protected Optional<ReasonCode> doValidate() {
            checked++;
            return Optional.ofNullable(reason);
        }
    }

    /** Mantém o sanitize, o mask e o extractMeta padrão. */
    static class DigitsDoc extends AbstractValidatableDocument {
        private final ReasonCode reason;

        DigitsDoc(String value, ReasonCode reason) {
            super(value);
            this.reason = reason;
        }

        DigitsDoc(String value) {
            this(value, null);
        }

        @Override
        protected String documentName() {
            return "digits";
        }

        @Override
        protected Optional<ReasonCode> doValidate() {
            return Optional.ofNullable(reason);
        }
    }

    static final class MetaDoc extends DigitsDoc {
        MetaDoc(String value, ReasonCode reason) {
            super(value, reason);
        }

        @Override
        protected DocumentMeta extractMeta(String normalized) {
            return DocumentMeta.builder().type("len-" + normalized.length()).build();
        }

        @Override
        protected String mask(String stripped) {
            return "<" + stripped + ">";
        }
    }

    @Test
    void rawIsKeptUnchanged() {
        assertEquals("  X-123  ", new FixedDoc("  X-123  ", null).raw());
    }

    @Test
    void validateRunsTheDocumentCheckWhenTheListsAreEmpty() {
        assertEquals(
                new ValidationResult(true, null, "ok", null), new FixedDoc("ok", null).validate());
        assertEquals(
                new ValidationResult(false, ReasonCode.WRONG_LENGTH, "no", null),
                new FixedDoc("no", ReasonCode.WRONG_LENGTH).validate());
    }

    @Test
    void aValidValueCarriesTheExtractedMeta() {
        assertEquals(
                new ValidationResult(
                        true, null, "12", DocumentMeta.builder().type("len-2").build()),
                new MetaDoc("1-2", null).validate());
        assertEquals("<12>", new MetaDoc("1-2", null).format());
    }

    @Test
    void isValidIsTheBooleanShortcut() {
        assertTrue(new FixedDoc("ok", null).isValid());
        assertFalse(new FixedDoc("no", ReasonCode.BAD_CHECK_DIGIT).isValid());
    }

    @Test
    void anAllowListedValueIsValidWithoutMetaOrCheck() {
        FixedDoc doc = new FixedDoc("x", ReasonCode.BAD_CHECK_DIGIT);
        doc.allowList("x");
        assertEquals(new ValidationResult(true, null, "x", null), doc.validate());
        assertEquals(0, doc.checked);
        assertEquals(
                new ValidationResult(true, null, "12", null),
                new MetaDoc("12", ReasonCode.BAD_CHECK_DIGIT).allowList("12").validate());
    }

    @Test
    void aDenyListedValueIsDeniedWithoutTheCheck() {
        FixedDoc doc = new FixedDoc("y", null);
        doc.denyList("y");
        assertEquals(new ValidationResult(false, ReasonCode.DENIED, "y", null), doc.validate());
        assertEquals(0, doc.checked);
    }

    @Test
    void theAllowListWinsOverTheDenyList() {
        assertTrue(
                new FixedDoc("z", ReasonCode.BAD_CHECK_DIGIT)
                        .denyList("z")
                        .allowList("z")
                        .isValid());
    }

    @Test
    void listsCompareAfterSanitizingBothSides() {
        assertTrue(
                new DigitsDoc("529.982.247-25", ReasonCode.BAD_CHECK_DIGIT)
                        .allowList("52998224725")
                        .isValid());
        assertSame(
                ReasonCode.DENIED,
                new DigitsDoc("52998224725").denyList("529.982.247-25").validate().reason());
    }

    @Test
    void listsThatDoNotHoldTheValueChangeNothing() {
        assertTrue(new FixedDoc("a", null).denyList("b").isValid());
        assertFalse(new FixedDoc("a", ReasonCode.BAD_CHECK_DIGIT).allowList("b").isValid());
    }

    @Test
    void listsCompareStringsExactly() {
        assertFalse(new FixedDoc("1", ReasonCode.BAD_CHECK_DIGIT).allowList("01", "1.0").isValid());
        assertTrue(new FixedDoc("1", null).denyList("01", "1.0").isValid());
    }

    @Test
    void nullListEntriesAreIgnored() {
        assertFalse(
                new FixedDoc("1", ReasonCode.BAD_CHECK_DIGIT)
                        .allowList(Arrays.asList((String) null))
                        .isValid());
        assertTrue(new FixedDoc("1", null).denyList(Arrays.asList((String) null)).isValid());
        assertTrue(
                new FixedDoc("1", ReasonCode.BAD_CHECK_DIGIT)
                        .allowList(Arrays.asList(null, "1"))
                        .isValid());
    }

    @Test
    void listsTakeAnyIterableAndAreChainableAndReplaced() {
        FixedDoc doc = new FixedDoc("foo", ReasonCode.BAD_CHECK_DIGIT);
        Iterable<String> deny = () -> List.of("a", "b").iterator();
        assertSame(doc, doc.denyList(deny).allowList(List.of("foo")));
        assertTrue(doc.validate().valid());

        doc.allowList(List.of());
        assertSame(ReasonCode.BAD_CHECK_DIGIT, doc.validate().reason());

        doc.denyList(List.of("foo"));
        assertSame(ReasonCode.DENIED, doc.validate().reason());
    }

    @Test
    void aNullValueIsInvalidFormatWhateverTheLists() {
        FixedDoc doc = new FixedDoc(null, null);
        doc.allowList("");
        assertEquals("", doc.raw());
        assertEquals(
                new ValidationResult(false, ReasonCode.INVALID_FORMAT, "", null), doc.validate());
        assertEquals(0, doc.checked);
        assertEquals("", new DigitsDoc(null).strip());
        assertEquals("", new DigitsDoc(null).format());
    }

    @Test
    void validateOrFailReturnsWhenValid() {
        assertDoesNotThrow(() -> new FixedDoc("ok", null).validateOrFail());
        assertDoesNotThrow(() ->
                new FixedDoc("white", ReasonCode.BAD_CHECK_DIGIT)
                        .allowList("white")
                        .validateOrFail());
    }

    @Test
    void validateOrFailThrowsWithTheContext() {
        ValidationException e =
                assertThrows(
                        ValidationException.class,
                        () -> new FixedDoc("bad", ReasonCode.BAD_CHECK_DIGIT).validateOrFail());
        assertEquals("test", e.document());
        assertSame(ReasonCode.BAD_CHECK_DIGIT, e.reason());
        assertEquals("bad", e.normalized());
        assertEquals("test: bad_check_digit", e.getMessage());
    }

    @Test
    void validateOrFailThrowsWhenDenyListed() {
        ValidationException e =
                assertThrows(
                        ValidationException.class,
                        () -> new FixedDoc("black", null).denyList("black").validateOrFail());
        assertEquals("test: denied", e.getMessage());
    }

    @Test
    void defaultSanitizeKeepsAsciiDigitsOnlyAndMaskIsTheIdentity() {
        DigitsDoc doc = new DigitsDoc(" 52a9.98-2 /:0");
        assertEquals("5299820", doc.strip());
        assertEquals("5299820", doc.format());
        assertEquals(new ValidationResult(true, null, "5299820", null), doc.validate());
    }

    @Test
    void defaultSanitizeRemovesOtherUnicodeDigits() {
        // Dígitos arábico-índicos e de largura total: Character.isDigit() os manteria.
        assertEquals("12", new DigitsDoc("1\u0663\uff122").strip());
    }
}
