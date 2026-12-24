package io.github.capibr.rg;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationException;
import io.github.capibr.core.ValidationResult;
import io.github.capibr.cpf.Cpf;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class RgTest {
    private static final RgOptions CIN = RgOptions.defaults().withCin(true);

    @AfterEach
    void restoreSource() {
        RandomSource.useSource(null);
    }

    private static ReasonCode reason(String value, RgOptions options) {
        return Rg.validate(value, options).reason();
    }

    private static RgOptions uf(String uf) {
        return RgOptions.defaults().withUf(uf);
    }

    @Test
    void checksTheShapeOfAnRg() {
        assertTrue(Rg.isValid("12.345.678-9"));
        assertTrue(Rg.isValid("12345"));
        assertTrue(Rg.isValid("1234X"));
        assertTrue(Rg.isValid("12345678901234"));
        assertTrue(Rg.isValid("1234567890123x"));
        assertFalse(Rg.isValid("1234"));
        assertFalse(Rg.isValid("123456789012345"));
        assertEquals(ReasonCode.WRONG_LENGTH, Rg.validate("123X").reason());
        assertEquals(ReasonCode.INVALID_FORMAT, Rg.validate("X1234").reason());
        assertEquals(ReasonCode.INVALID_FORMAT, Rg.validate("12345XX").reason());
        assertEquals(ReasonCode.INVALID_FORMAT, Rg.validate("12345Y").reason());
        assertEquals(ReasonCode.INVALID_FORMAT, Rg.validate("12345_6").reason());
        assertEquals(
                ReasonCode.INVALID_FORMAT, Rg.isValid(null) ? null : Rg.validate(null).reason());
    }

    @Test
    void stripsAnRg() {
        assertEquals("123456789", Rg.strip(" 12.345\t678/9\n"));
        assertEquals("12345678X", Rg.strip("12.345.678-x"));
        assertEquals("ABCZ", Rg.strip("abcz"));
        assertEquals("12_3\u00e9", Rg.strip("12_3\u00e9"));
        assertEquals("123", Rg.strip("1\u000B2\f3\r"));
        assertEquals("123456789", Rg.format("12.345.678-9"));
        assertEquals("123456789", Rg.format("12.345.678-9", RgOptions.defaults()));
    }

    @Test
    void echoesTheStateAndRejectsAnUnknownOne() {
        assertEquals(
                new ValidationResult(
                        true,
                        null,
                        "123456789",
                        DocumentMeta.builder().uf("SP").type("rg").build()),
                Rg.validate("12.345.678-9", uf("sp")));
        assertEquals("RS", Rg.validate("1234567", uf(" rs\t\0")).meta().uf());
        assertEquals(ReasonCode.UNKNOWN_UF, reason("1234567", uf("r s")));
        assertEquals(ReasonCode.UNKNOWN_UF, reason("1234567", uf("\fRS")));
        assertEquals("AC", Rg.validate("1234567", uf("ac")).meta().uf());
        assertEquals("TO", Rg.validate("1234567", uf("to")).meta().uf());
        for (String state : List.of("XX", "", "São Paulo", "S\u00a0P", "\u017fp", "z")) {
            assertEquals(ReasonCode.UNKNOWN_UF, reason("12345678", uf(state)), state);
        }
        // O formato vem primeiro.
        assertEquals(ReasonCode.WRONG_LENGTH, reason("1234", uf("XX")));
        assertEquals(
                new ValidationResult(
                        true, null, "123456789", DocumentMeta.builder().type("rg").build()),
                Rg.validate("123456789"));
    }

    @Test
    void readsACinAsACpf() {
        assertEquals(
                new ValidationResult(
                        true,
                        null,
                        "52998224725",
                        DocumentMeta.builder().uf("BA").type("cin").build()),
                Rg.validate("529.982.247-25", CIN.withUf("ba")));
        assertEquals("52998224725", Rg.strip("529.982.247-25X", CIN));
        assertEquals("529.982.247-25", Rg.format("52998224725", CIN));
        assertEquals("5299822472", Rg.format("529.982.247-2", CIN));
        assertEquals(ReasonCode.BAD_CHECK_DIGIT, reason("529.982.247-24", CIN));
        assertEquals(ReasonCode.KNOWN_INVALID, reason("111.111.111-11", CIN));
        assertEquals(ReasonCode.UNKNOWN_UF, reason("529.982.247-25", CIN.withUf("XX")));
        assertEquals(ReasonCode.BAD_CHECK_DIGIT, reason("529.982.247-24", CIN.withUf("XX")));
        assertTrue(Rg.isValid("529.982.247-25", CIN));
        assertFalse(Rg.isValid("529.982.247-24", CIN));
        assertEquals(ReasonCode.INVALID_FORMAT, reason(null, CIN));
    }

    @Test
    void info() {
        assertEquals(Optional.of(new RgInfo(RgType.RG, null, false)), Rg.info("12.345.678-9"));
        assertEquals(
                Optional.of(new RgInfo(RgType.RG, "SP", false)), Rg.info("12.345.678-9", uf("SP")));
        assertEquals(Optional.of(new RgInfo(RgType.CIN, null, true)), Rg.info("52998224725", CIN));
        assertEquals(Optional.empty(), Rg.info("1234"));
        assertEquals(Optional.empty(), Rg.info("12345678", uf("XX")));
        Rg allowed = new Rg("1").allowList("1");
        assertTrue(allowed.isValid());
        assertEquals(Optional.empty(), allowed.info());
        RgInfo info = Rg.info("52998224725", CIN.withUf("MG")).orElseThrow();
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", "cin");
        map.put("uf", "MG");
        map.put("checked", true);
        assertEquals(map, info.toMap());
        assertEquals(List.copyOf(map.keySet()), List.copyOf(info.toMap().keySet()));
        assertThrows(UnsupportedOperationException.class, () -> info.toMap().put("x", 1));
    }

    @Test
    void listsCompareWithoutSeparators() {
        assertEquals(
                ReasonCode.DENIED,
                new Rg("12.345.678-9").denyList(List.of("123456789")).validate().reason());
        assertEquals(
                ReasonCode.DENIED,
                new Rg("529.982.247-25", CIN).denyList("52998224725x").validate().reason());
        assertTrue(new Rg("1").allowList("1").isValid());
        Rg rg = new Rg("123456789");
        assertSame(rg, rg.denyList(List.of("1")));
        assertSame(rg, rg.denyList("1"));
        assertSame(rg, rg.allowList(List.of("1")));
        assertSame(rg, rg.allowList("1"));
    }

    @Test
    void validateOrFailThrowsTheReason() {
        assertDoesNotThrow(() -> new Rg("123456789").validateOrFail());
        ValidationException e =
                assertThrows(ValidationException.class, () -> new Rg("1").validateOrFail());
        assertEquals("rg", e.document());
        assertEquals(ReasonCode.WRONG_LENGTH, e.reason());
    }

    @Test
    void optionsAreRequired() {
        assertThrows(NullPointerException.class, () -> new Rg("1", null));
        assertEquals(new RgOptions(null, false), RgOptions.defaults());
        assertEquals(new RgOptions("SP", true), uf("SP").withCin(true));
        assertEquals(new RgOptions(null, true), new RgOptions("SP", true).withUf(null));
        assertEquals(new RgOptions("SP", false), new RgOptions("SP", true).withCin(false));
    }

    @Test
    void generatesNineDigitsOrACpf() {
        List<List<Integer>> calls = new ArrayList<>();
        RandomSource.useSource((min, max) -> {
            calls.add(List.of(min, max));
            return calls.size() % 10;
        });
        assertEquals("123456789", Rg.generate());
        assertEquals(9, calls.size());
        RandomSource.useSource(null);
        for (int i = 0; i < 50; i++) {
            assertTrue(Rg.isValid(Rg.generate()));
            String cin = Rg.generateCin();
            assertTrue(Cpf.isValid(cin) && cin.matches("[0-9]{11}"), cin);
            assertTrue(Rg.isValid(cin, CIN));
            String masked = Rg.generateCin(true);
            assertTrue(masked.matches("[0-9]{3}\\.[0-9]{3}\\.[0-9]{3}-[0-9]{2}"), masked);
            assertTrue(Rg.generateCin(false).matches("[0-9]{11}"));
        }
    }

    @Test
    void rgTypeCodes() {
        assertEquals("rg", RgType.RG.code());
        assertEquals("cin", RgType.CIN.code());
        assertEquals("rg", RgType.RG.toString());
        assertEquals("cin", RgType.CIN.toString());
    }
}
