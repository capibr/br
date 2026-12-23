package io.github.capibr.cpf;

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

class CpfTest {
    private static ReasonCode reason(String value) {
        return new Cpf(value).validate().reason();
    }

    private static DocumentMeta uf(String uf) {
        return DocumentMeta.builder().uf(uf).build();
    }

    @Test
    void acceptsMaskedAndUnmasked() {
        assertTrue(new Cpf("529.982.247-25").isValid());
        assertTrue(new Cpf("52998224725").isValid());
        assertTrue(new Cpf("12345678909").isValid());
    }

    @Test
    void richResultOnSuccess() {
        assertEquals(
                new ValidationResult(true, null, "52998224725", uf("ES-RJ")),
                new Cpf("529.982.247-25").validate());
    }

    @Test
    void mapsEveryNinthDigitToItsFiscalRegion() {
        List<String> expected =
                List.of(
                        "RS",
                        "DF-GO-MS-MT-TO",
                        "AC-AM-AP-PA-RO-RR",
                        "CE-MA-PI",
                        "AL-PB-PE-RN",
                        "BA-SE",
                        "MG",
                        "ES-RJ",
                        "SP",
                        "PR-SC");
        List<String> cpfs =
                List.of(
                        "12345678062",
                        "12345678143",
                        "12345678224",
                        "12345678305",
                        "12345678496",
                        "12345678577",
                        "12345678658",
                        "12345678739",
                        "12345678810",
                        "12345678909");
        for (int i = 0; i < cpfs.size(); i++) {
            assertEquals(uf(expected.get(i)), new Cpf(cpfs.get(i)).validate().meta());
        }
    }

    @Test
    void allowListedValuesCarryNoMeta() {
        assertEquals(
                new ValidationResult(true, null, "52998224724", null),
                new Cpf("52998224724").allowList("529.982.247-24").validate());
    }

    @Test
    void rejectsBadCheckDigits() {
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("529.982.247-24"));
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("529.982.247-35"));
        // Right DV1 with a wrong DV2, and the other way round.
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("86460012023"));
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("86460012008"));
    }

    @Test
    void rejectsTheWrongLength() {
        for (String value : List.of("5299822472", "529982247250", "", "   ", "abc", ".-")) {
            assertSame(ReasonCode.WRONG_LENGTH, reason(value), value);
        }
    }

    @Test
    void rejectsEveryAllSameDigitSequence() {
        for (char d = '0'; d <= '9'; d++) {
            assertSame(ReasonCode.KNOWN_INVALID, reason(String.valueOf(d).repeat(11)));
        }
    }

    @Test
    void keepsAValueWhereOnlySomeDigitsRepeat() {
        assertSame(ReasonCode.BAD_CHECK_DIGIT, reason("11111111112"));
        assertNull(reason("00000000191"));
    }

    @Test
    void ignoresNonDigitsBeforeValidating() {
        assertTrue(new Cpf(" 529 982 247 25 ").isValid());
        assertTrue(new Cpf("529-982-247/25").isValid());
        assertTrue(new Cpf("5a2b9c9d8e2f2g4h7i2j5").isValid());
    }

    @Test
    void unicodeDigitsAreNotDigits() {
        assertSame(ReasonCode.WRONG_LENGTH, reason("5299822472\u0665"));
        assertSame(ReasonCode.WRONG_LENGTH, reason("5299822472\uff15"));
        assertEquals("5299822472", Cpf.strip("5299822472\u0665"));
    }

    @Test
    void handlesTheRemainderEdgeCasesOfBothCheckDigits() {
        assertTrue(new Cpf("00000001406").isValid()); // rest1 == 0
        assertTrue(new Cpf("00000000604").isValid()); // rest1 == 1
        assertTrue(new Cpf("00000001910").isValid()); // rest2 == 0
        assertTrue(new Cpf("00000001830").isValid()); // rest2 == 1
        assertTrue(new Cpf("00000000191").isValid()); // rest1 == 2 (dv1 = 9)
        assertTrue(new Cpf("00000000949").isValid()); // rest2 == 2 (dv2 = 9)
    }

    @Test
    void validatesDiverseCpfsToKillWeightMutations() {
        for (String number :
                List.of(
                        "10000000019",
                        "10087654300",
                        "10175308667",
                        "10262962934",
                        "10350617244",
                        "10438271530")) {
            assertTrue(new Cpf(number).isValid(), number);
        }
    }

    @Test
    void listsOverrideTheCheckAndCompareWithoutMask() {
        assertTrue(new Cpf("111.111.111-11").allowList(List.of("11111111111")).isValid());
        assertEquals(
                new ValidationResult(false, ReasonCode.DENIED, "52998224725", null),
                new Cpf("529.982.247-25").denyList(List.of("52998224725")).validate());
    }

    @Test
    void listMethodsReturnTheCpfForChaining() {
        Cpf doc = new Cpf("111.111.111-11");
        Cpf chained =
                doc.denyList("1").denyList(List.of("2")).allowList("3").allowList(List.of("4"));
        assertSame(doc, chained);
        assertSame(doc, doc.denyList(List.of("11111111111")));
        assertSame(ReasonCode.DENIED, doc.validate().reason());
        assertSame(doc, doc.allowList("11111111111"));
        assertTrue(doc.isValid());
        assertSame(doc, doc.allowList(List.of()));
        assertSame(doc, doc.denyList());
        assertSame(ReasonCode.KNOWN_INVALID, doc.validate().reason());
    }

    @Test
    void validateOrFail() {
        assertDoesNotThrow(() -> new Cpf("52998224725").validateOrFail());
        ValidationException e =
                assertThrows(
                        ValidationException.class,
                        () -> new Cpf("111.111.111-11").validateOrFail());
        assertEquals("cpf", e.document());
        assertSame(ReasonCode.KNOWN_INVALID, e.reason());
        assertEquals("11111111111", e.normalized());
        assertEquals("cpf: known_invalid", e.getMessage());
    }

    @Test
    void rawStripAndFormat() {
        Cpf doc = new Cpf(" 529.982.247-25 ");
        assertEquals(" 529.982.247-25 ", doc.raw());
        assertEquals("52998224725", doc.strip());
        assertEquals("529.982.247-25", doc.format());
    }

    @Test
    void formatIsBestEffort() {
        assertEquals("529", new Cpf("529").format());
        assertEquals("529982247250000", new Cpf("529982247250000").format());
        assertEquals("5299822472", new Cpf("5299822472").format());
        assertEquals("52998224725", Cpf.format("52998224725\n").replace(".", "").replace("-", ""));
    }

    @Test
    void aNullValueIsInvalidFormat() {
        assertEquals(
                new ValidationResult(false, ReasonCode.INVALID_FORMAT, "", null),
                Cpf.validate(null));
        assertFalse(Cpf.isValid(null));
        assertEquals("", Cpf.strip(null));
        assertEquals("", Cpf.format(null));
    }

    @Test
    void answersA1MbInputInLinearTime() {
        int mb = 1024 * 1024;
        for (String value :
                List.of("1".repeat(mb), "a".repeat(mb), "1.".repeat(mb / 2), "\u00ff".repeat(mb))) {
            Cpf doc = new Cpf(value).denyList("0").allowList("1");
            String digits = value.replaceAll("[^0-9]", "");
            assertSame(ReasonCode.WRONG_LENGTH, doc.validate().reason());
            assertEquals(digits, doc.validate().normalized());
            assertEquals(digits, doc.format());
        }
    }

    @Test
    void staticHelpers() {
        assertSame(ReasonCode.BAD_CHECK_DIGIT, Cpf.validate("529.982.247-24").reason());
        assertTrue(Cpf.isValid("529.982.247-25"));
        assertFalse(Cpf.isValid("529.982.247-24"));
        assertEquals("529.982.247-25", Cpf.format("52998224725"));
        assertEquals("52998224725", Cpf.strip("529.982.247-25"));
    }
}
