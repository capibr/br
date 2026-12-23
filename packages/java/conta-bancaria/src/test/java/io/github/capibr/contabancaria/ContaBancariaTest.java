package io.github.capibr.contabancaria;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.capibr.core.RandomSource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class ContaBancariaTest {
    @AfterEach
    void restoreSource() {
        RandomSource.useSource(null);
    }

    private static ContaBancariaResult invalid(
            ContaBancariaReason reason,
            ContaBancariaField field,
            String bank,
            String ag,
            String ct) {
        return new ContaBancariaResult(false, reason, field, bank, ag, ct);
    }

    @Test
    void validatesEachBank() {
        assertEquals(
                new ContaBancariaResult(true, null, null, "001", "12343", "123456789"),
                ContaBancaria.validate("001", "1234-3", "12345678-9"));
        assertTrue(ContaBancaria.isValid("033", "2001", "01038237-7"));
        assertTrue(ContaBancaria.isValid("237", "9999-6", "1234567-4"));
        assertTrue(ContaBancaria.isValid("341", "0057", "72192-0"));
        assertTrue(ContaBancaria.isValid(341, "0057", "72192-0"));
        assertFalse(ContaBancaria.isValid(341, "0057", "72192-1"));
        assertFalse(ContaBancaria.isValid("341", "0057", "72192-1"));
    }

    @Test
    void reportsWhichFieldFailed() {
        assertEquals(
                invalid(
                        ContaBancariaReason.UNSUPPORTED_BANK,
                        ContaBancariaField.BANK,
                        "104",
                        "1234",
                        "1"),
                ContaBancaria.validate("104", "1234", "1"));
        assertEquals(
                invalid(
                        ContaBancariaReason.UNSUPPORTED_BANK,
                        ContaBancariaField.BANK,
                        null,
                        "1234",
                        "1"),
                ContaBancaria.validate(null, "1234", "1"));
        assertEquals(
                invalid(
                        ContaBancariaReason.WRONG_LENGTH,
                        ContaBancariaField.AGENCIA,
                        "001",
                        "1234",
                        "123456789"),
                ContaBancaria.validate("001", "1234", "12345678-9"));
        assertEquals(
                invalid(
                        ContaBancariaReason.INVALID_FORMAT,
                        ContaBancariaField.CONTA,
                        "001",
                        "12343",
                        "12A456"),
                ContaBancaria.validate("001", "1234-3", "12A45-6"));
        assertEquals(
                invalid(
                        ContaBancariaReason.BAD_CHECK_DIGIT,
                        ContaBancariaField.AGENCIA,
                        "001",
                        "12344",
                        "123456789"),
                ContaBancaria.validate("001", "1234-4", "12345678-9"));
        assertEquals(
                invalid(
                        ContaBancariaReason.BAD_CHECK_DIGIT,
                        ContaBancariaField.CONTA,
                        "001",
                        "12343",
                        "123456780"),
                ContaBancaria.validate("001", "1234-3", "12345678-0"));
        // O formato da agência vem antes da conta.
        assertEquals(
                ContaBancariaField.AGENCIA, ContaBancaria.validate("001", "12A4-3", "1").field());
        // Agência e conta nulas são lidas como vazias.
        assertEquals(
                invalid(
                        ContaBancariaReason.WRONG_LENGTH,
                        ContaBancariaField.AGENCIA,
                        "033",
                        "",
                        ""),
                ContaBancaria.validate("033", null, null));
        assertEquals(
                invalid(
                        ContaBancariaReason.WRONG_LENGTH,
                        ContaBancariaField.CONTA,
                        "033",
                        "2001",
                        ""),
                ContaBancaria.validate(33, "2001", null));
    }

    @Test
    void readsTheBankCode() {
        assertTrue(ContaBancaria.isSupported("1"));
        assertTrue(ContaBancaria.isSupported("01"));
        assertTrue(ContaBancaria.isSupported("001"));
        assertTrue(ContaBancaria.isSupported(" \t001\n"));
        assertTrue(ContaBancaria.isSupported(1));
        assertTrue(ContaBancaria.isSupported(33));
        assertTrue(ContaBancaria.isSupported(237));
        assertTrue(ContaBancaria.isSupported("341"));
        assertFalse(ContaBancaria.isSupported("0001"));
        assertFalse(ContaBancaria.isSupported(""));
        assertFalse(ContaBancaria.isSupported("abc"));
        assertFalse(ContaBancaria.isSupported("1a"));
        assertFalse(ContaBancaria.isSupported(null));
        assertFalse(ContaBancaria.isSupported(-1));
        assertFalse(ContaBancaria.isSupported(1000));
        assertFalse(ContaBancaria.isSupported(104));
        assertFalse(ContaBancaria.isSupported("\u0661"));
        assertEquals(List.of("001", "033", "237", "341"), ContaBancaria.supportedBanks());
        assertThrows(
                UnsupportedOperationException.class,
                () -> ContaBancaria.supportedBanks().add("104"));
    }

    @Test
    void strips() {
        assertEquals("1234X", ContaBancaria.strip(" 12.34-x\t"));
        assertEquals("AZ", ContaBancaria.strip("az"));
        assertEquals("1/2", ContaBancaria.strip("1/2"));
        assertEquals("12", ContaBancaria.strip("1\u000B\f\r\n2"));
        assertEquals("", ContaBancaria.strip(null));
        assertEquals("\u00e9\u017f", ContaBancaria.strip("\u00e9\u017f"));
    }

    @Test
    void formatsInTheBanksLayout() {
        assertEquals(
                new AgenciaConta("1234-3", "00012345-5"),
                ContaBancaria.format("001", "12343", "123455"));
        assertEquals(
                new AgenciaConta("0001-9", "00000001-9"), ContaBancaria.format(1, "0001-9", "1-9"));
        assertEquals(
                new AgenciaConta("2001", "01038237-7"),
                ContaBancaria.format("033", "2001", "10382377"));
        assertEquals(new AgenciaConta("57", "00005-2"), ContaBancaria.format(341, "57", "52"));
        // Um campo que não pode ser lido fica limpo.
        assertEquals(
                new AgenciaConta("57", "1234567"), ContaBancaria.format("341", "57", "123456-7"));
        assertEquals(new AgenciaConta("1234/5", "1"), ContaBancaria.format("001", "1234/5", "1"));
        // Um banco não suportado: os dois limpos.
        assertEquals(
                new AgenciaConta("1234", "001000051230"),
                ContaBancaria.format("104", "1234", "00100005123-0"));
        assertEquals(new AgenciaConta("", ""), ContaBancaria.format(null, null, null));
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("agencia", "1234-3");
        map.put("conta", "12345678-9");
        AgenciaConta value = new AgenciaConta("1234-3", "12345678-9");
        assertEquals(map, value.toMap());
        assertEquals(List.copyOf(map.keySet()), List.copyOf(value.toMap().keySet()));
        assertThrows(UnsupportedOperationException.class, () -> value.toMap().put("x", 1));
    }

    @Test
    void resultAsAMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("valid", false);
        map.put("reason", "bad_check_digit");
        map.put("field", "conta");
        map.put("bank", "001");
        map.put("agencia", "12343");
        map.put("conta", "123456780");
        ContaBancariaResult result = ContaBancaria.validate("001", "1234-3", "12345678-0");
        assertEquals(map, result.toMap());
        assertEquals(List.copyOf(map.keySet()), List.copyOf(result.toMap().keySet()));
        assertThrows(UnsupportedOperationException.class, () -> result.toMap().put("x", 1));
        Map<String, Object> ok = ContaBancaria.validate("341", "0057", "72192-0").toMap();
        assertEquals(true, ok.get("valid"));
        assertEquals(null, ok.get("reason"));
        assertEquals(null, ok.get("field"));
        assertTrue(ok.containsKey("reason") && ok.containsKey("field"));
    }

    @Test
    void banksWithoutALetterHaveAnEmptyOne() {
        // Sem letra, o dígito verificador aceita só 0 a 9: um null viraria "null" em dvChars().
        assertEquals("X", Rules.RULES.get("001").letter());
        assertEquals("", Rules.RULES.get("033").letter());
        assertEquals("P", Rules.RULES.get("237").letter());
        assertEquals("", Rules.RULES.get("341").letter());
    }

    @Test
    void checkDigitRules() {
        assertEquals("X", Rules.mod11BancoDoBrasil("0006"));
        assertEquals("3", Rules.mod11BancoDoBrasil("1234"));
        assertEquals("9", Rules.mod11BancoDoBrasil("12345678"));
        assertEquals("0", Rules.mod11BancoDoBrasil("01000007"));
        assertEquals("0", Rules.mod11BancoDoBrasil("1234567890"));
        assertEquals("X", Rules.mod11BancoDoBrasil("9999999999"));
        assertEquals(List.of("0", "P"), Rules.mod11Bradesco("0006"));
        assertEquals(List.of("6"), Rules.mod11Bradesco("9999"));
        assertEquals(List.of("0"), Rules.mod11Bradesco("0000014"));
        assertEquals(List.of("9"), Rules.mod11Bradesco("0001"));
        assertEquals("0", Rules.mod10Itau("005772192"));
        assertEquals("2", Rules.mod10Itau("150000005"));
        assertEquals("0", Rules.mod10Itau("0"));
        assertEquals("7", Rules.santander("2001", "01038237"));
        assertEquals("0", Rules.santander("0000", "00000000"));
        assertEquals("6", Rules.santander("0019", "13000123"));
    }

    @Test
    void checkDigitsOfEveryValue() {
        for (int i = 0; i < 2000; i++) {
            String digits = String.format("%08d", i * 49_999L % 100_000_000L);
            String bb = Rules.mod11BancoDoBrasil(digits);
            assertTrue(bb.matches("[0-9X]"), bb);
            assertEquals(1, Rules.mod10Itau(digits).length());
            assertTrue(Rules.mod11Bradesco(digits.substring(1)).get(0).matches("[0-9]"));
        }
    }

    @Test
    void generatesValidAccountsOfEverySupportedBank() {
        for (String bank : ContaBancaria.supportedBanks()) {
            for (int i = 0; i < 200; i++) {
                AgenciaConta generated = ContaBancaria.generate(bank);
                assertTrue(
                        ContaBancaria.isValid(bank, generated.agencia(), generated.conta()),
                        bank + " " + generated);
                assertFalse(generated.conta().contains("-"));
                AgenciaConta masked = ContaBancaria.generate(bank, true);
                assertEquals(ContaBancaria.format(bank, masked.agencia(), masked.conta()), masked);
                assertTrue(masked.conta().contains("-"));
            }
        }
        assertTrue(ContaBancaria.generate(1).agencia().matches("[0-9]{4}[0-9X]"));
        assertTrue(ContaBancaria.generate(341, true).conta().matches("[0-9]{5}-[0-9]"));
        assertTrue(ContaBancaria.generate(341, false).conta().matches("[0-9]{6}"));
        assertTrue(ContaBancaria.generate("033").agencia().matches("[0-9]{4}"));
    }

    @Test
    void drawsTheAgencyThenTheAccount() {
        List<List<Integer>> calls = new ArrayList<>();
        RandomSource.useSource((min, max) -> {
            calls.add(List.of(min, max));
            return 0;
        });
        assertEquals(new AgenciaConta("00000", "00000000"), ContaBancaria.generate("237"));
        assertEquals(11, calls.size());
        assertEquals(new AgenciaConta("00000", "000000000"), ContaBancaria.generate("001"));
        assertEquals(new AgenciaConta("0000", "000000"), ContaBancaria.generate("341"));
        assertEquals(new AgenciaConta("0000", "000000000"), ContaBancaria.generate("033"));
    }

    @Test
    void throwsForAnUnsupportedBank() {
        assertEquals(
                "conta-bancaria: unsupported bank \"104\"",
                assertThrows(IllegalArgumentException.class, () -> ContaBancaria.generate("104"))
                        .getMessage());
        assertThrows(IllegalArgumentException.class, () -> ContaBancaria.generate(null));
        assertThrows(IllegalArgumentException.class, () -> ContaBancaria.generate(1000));
    }

    @Test
    void enumCodes() {
        assertEquals("invalid_format", ContaBancariaReason.INVALID_FORMAT.code());
        assertEquals("wrong_length", ContaBancariaReason.WRONG_LENGTH.code());
        assertEquals("bad_check_digit", ContaBancariaReason.BAD_CHECK_DIGIT.code());
        assertEquals("unsupported_bank", ContaBancariaReason.UNSUPPORTED_BANK.toString());
        assertEquals("bank", ContaBancariaField.BANK.code());
        assertEquals("agencia", ContaBancariaField.AGENCIA.code());
        assertEquals("conta", ContaBancariaField.CONTA.toString());
    }
}
