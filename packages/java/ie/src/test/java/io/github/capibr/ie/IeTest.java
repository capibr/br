package io.github.capibr.ie;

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

class IeTest {
    private static ReasonCode reason(String value) {
        return new Ie(value, "SP").validate().reason();
    }

    private static DocumentMeta meta() {
        return DocumentMeta.builder().uf("SP").build();
    }

    @Test
    void richResultOnSuccess() {
        assertEquals(
                new ValidationResult(true, null, "343173196450", meta()),
                new Ie(" 343.173.196.450 ", "SP").validate());
        assertNull(reason(" 343.173.196.450 "));
    }

    @Test
    void allowListedValuesCarryNoMeta() {
        assertEquals(
                new ValidationResult(true, null, "343173196451", null),
                new Ie("343.173.196.451", "SP").allowList("343.173.196.451").validate());
    }

    @Test
    void listMethodsReturnTheIeForChaining() {
        Ie doc = new Ie(" 343.173.196.450 ", "SP");
        assertSame(
                doc,
                doc.denyList("1").denyList(List.of("2")).allowList("3").allowList(List.of("4")));
        assertNull(doc.validate().reason());
        assertSame(doc, doc.denyList(List.of(" 343.173.196.450 ")));
        assertSame(ReasonCode.DENIED, doc.validate().reason());
        assertSame(doc, doc.allowList("343173196450"));
        assertEquals(new ValidationResult(true, null, "343173196450", null), doc.validate());
    }

    @Test
    void validateOrFail() {
        assertDoesNotThrow(() -> new Ie(" 343.173.196.450 ", "SP").validateOrFail());
        ValidationException e =
                assertThrows(
                        ValidationException.class,
                        () -> new Ie("343.173.196.451", "SP").validateOrFail());
        assertEquals("ie", e.document());
        assertSame(ReasonCode.BAD_CHECK_DIGIT, e.reason());
        assertEquals("343173196451", e.normalized());
        assertEquals("ie: bad_check_digit", e.getMessage());
    }

    @Test
    void rawStripAndFormat() {
        Ie doc = new Ie(" 343.173.196.450 ", "SP");
        assertEquals(" 343.173.196.450 ", doc.raw());
        assertEquals("343173196450", doc.strip());
        assertEquals("343173196450", doc.format());
    }

    @Test
    void aNullValueIsInvalidFormat() {
        assertEquals(
                new ValidationResult(false, ReasonCode.INVALID_FORMAT, "", null),
                Ie.validate(null, "SP"));
        assertFalse(Ie.isValid(null, "SP"));
        assertFalse(new Ie(null, "SP").allowList("").isValid());
        assertEquals("", Ie.strip(null));
        assertEquals("", Ie.format(null, "SP"));
        assertEquals("", new Ie(null, "SP").raw());
    }

    @Test
    void staticHelpers() {
        assertEquals(
                new Ie(" 343.173.196.450 ", "SP").validate(),
                Ie.validate(" 343.173.196.450 ", "SP"));
        assertTrue(Ie.isValid(" 343.173.196.450 ", "SP"));
        assertFalse(Ie.isValid("343.173.196.451", "SP"));
        assertSame(ReasonCode.BAD_CHECK_DIGIT, Ie.validate("343.173.196.451", "SP").reason());
        assertEquals("343173196450", Ie.format(" 343.173.196.450 ", "SP"));
        assertEquals("343173196450", Ie.strip(" 343.173.196.450 "));
    }

    private static ReasonCode reason(String value, String state) {
        return new Ie(value, state).validate().reason();
    }

    @Test
    void anUnknownStateThrowsWithTheNormalizedValue() {
        InvalidStateRuleException e =
                assertThrows(
                        InvalidStateRuleException.class, () -> new Ie("343.173.196-450", "XX"));
        assertEquals("ie", e.document());
        assertSame(ReasonCode.UNKNOWN_UF, e.reason());
        assertEquals("343173196450", e.normalized());
        assertEquals("ie: unknown_uf", e.getMessage());
        assertEquals(
                "343173196450",
                assertThrows(InvalidStateRuleException.class, () -> new Ie("343173196450", 99))
                        .normalized());
        assertEquals(
                "343173196450",
                assertThrows(
                                InvalidStateRuleException.class,
                                () -> new Ie("343173196450", (StateEnum) null))
                        .normalized());
        assertThrows(InvalidStateRuleException.class, () -> new Ie("343173196450", (String) null));
    }

    @Test
    void theExceptionDefaults() {
        InvalidStateRuleException e = new InvalidStateRuleException();
        assertEquals("ie", e.document());
        assertEquals("", e.normalized());
        assertSame(ReasonCode.UNKNOWN_UF, e.reason());
        ValidationException asRoot = e;
        assertSame(e, asRoot);
    }

    @Test
    void richResultEchoesTheUf() {
        assertEquals(
                new ValidationResult(true, null, "343173196450", meta()),
                new Ie("343.173.196.450", 35).validate());
        assertEquals(meta(), new Ie("343173196450", StateEnum.SP).validate().meta());
        assertSame(StateEnum.SP, new Ie("343173196450", "sp").state());
        assertEquals(
                DocumentMeta.builder().uf("AM").build(), Ie.validate("041162765", "AM").meta());
    }

    @Test
    void checksLengthPrefixAndRepetitionBeforeTheRule() {
        assertNull(reason("041162765", "AM"));
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("04116276", "AM")); // tamanho
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("0411627650", "AM")); // tamanho
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("051162765", "AM")); // prefixo
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("000000000", "CE")); // um só dígito repetido
        assertNull(reason("060000015", "CE"));
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("", "CE"));
    }

    @Test
    void spRuralProducerHasOnlyTheFirstCheckDigit() {
        assertNull(reason("P-01100424.3/002", "SP"));
        assertNull(reason("p011004243002", "SP"));
        assertNull(reason(" \t\0P011004243002", "SP"));
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("011004243002", "SP"));
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("\fP011004243002", "SP"));
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("X011004243002", "SP"));
        assertNull(reason("110042490114", "SP"));
        assertNull(reason("P110042490114", "SP"));
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("P110042491114", "SP"));
        // Uma IE comercial cujo segundo dígito verificador combina com um primeiro errado.
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("110042491015", "SP"));
    }

    @Test
    void tocantinsHasTwoLayouts() {
        assertNull(reason("290102278", "TO"));
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("290102279", "TO"));
        assertNull(reason("29010227836", "TO"));
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("29040227836", "TO")); // código de tipo 04
    }

    @Test
    void checksTheFirstOfTwoCheckDigitsOnItsOwn() {
        // Só o primeiro dígito verificador está errado: o último ainda confere com o próprio
        // cálculo.
        String[][] cases = {
            {"AC", "0100806232010", "0100806232060"},
            {"DF", "0760562873480", "0760562873420"},
            {"MG", "4904659313320", "4904659313380"},
            {"PE", "205508120", "205508170"},
            {"PR", "3697121870", "3697121810"},
            {"BA", "150183787", "150183707"},
        };
        for (String[] c : cases) {
            assertNull(reason(c[1], c[0]), c[1]);
            assertSame(ReasonCode.BAD_CHECK_DIGIT, reason(c[2], c[0]), c[2]);
        }
    }

    @Test
    void everyOverloadTakesTheStateInEachForm() {
        String value = "343.173.196.450";
        for (ValidationResult result :
                List.of(
                        Ie.validate(value, StateEnum.SP),
                        Ie.validate(value, 35),
                        Ie.validate(value, " sp "))) {
            assertEquals(new ValidationResult(true, null, "343173196450", meta()), result);
        }
        assertTrue(Ie.isValid(value, StateEnum.SP));
        assertTrue(Ie.isValid(value, 35));
        assertTrue(Ie.isValid(value, "35"));
        assertFalse(Ie.isValid(value, StateEnum.MG));
        assertFalse(Ie.isValid(value, 31));
        assertFalse(Ie.isValid(value, "MG"));
        assertEquals("343173196450", Ie.format(value, StateEnum.SP));
        assertEquals("343173196450", Ie.format(value, 35));
        assertEquals("343173196450", Ie.format(value, "SP"));
        assertEquals("343173196450", Ie.strip(value + "\u0663"));
        assertEquals("", Ie.strip(null));
        for (org.junit.jupiter.api.function.Executable call :
                List.<org.junit.jupiter.api.function.Executable>of(
                        () -> Ie.validate(value, "XX"),
                        () -> Ie.validate(value, 99),
                        () -> Ie.validate(value, (StateEnum) null),
                        () -> Ie.isValid(value, "XX"),
                        () -> Ie.isValid(value, 0),
                        () -> Ie.isValid(value, (StateEnum) null),
                        () -> Ie.format(value, "XX"),
                        () -> Ie.format(value, 99),
                        () -> Ie.format(value, (StateEnum) null),
                        () -> Ie.generate("XX"),
                        () -> Ie.generate(99),
                        () -> Ie.generate((StateEnum) null))) {
            assertThrows(InvalidStateRuleException.class, call);
        }
    }
}
