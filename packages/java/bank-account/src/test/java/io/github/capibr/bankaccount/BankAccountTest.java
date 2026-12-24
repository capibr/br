package io.github.capibr.bankaccount;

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

class BankAccountTest {
    @AfterEach
    void restoreSource() {
        RandomSource.useSource(null);
    }

    private static BankAccountResult invalid(
            BankAccountReason reason,
            BankAccountField field,
            String bank,
            String branch,
            String account) {
        return new BankAccountResult(false, reason, field, bank, branch, account);
    }

    @Test
    void validatesEachBank() {
        assertEquals(
                new BankAccountResult(true, null, null, "001", "12343", "123456789"),
                BankAccount.validate("001", "1234-3", "12345678-9"));
        assertTrue(BankAccount.isValid("033", "2001", "01038237-7"));
        assertTrue(BankAccount.isValid("237", "9999-6", "1234567-4"));
        assertTrue(BankAccount.isValid("341", "0057", "72192-0"));
        assertTrue(BankAccount.isValid(341, "0057", "72192-0"));
        assertFalse(BankAccount.isValid(341, "0057", "72192-1"));
        assertFalse(BankAccount.isValid("341", "0057", "72192-1"));
    }

    @Test
    void reportsWhichFieldFailed() {
        assertEquals(
                invalid(
                        BankAccountReason.UNSUPPORTED_BANK,
                        BankAccountField.BANK,
                        "104",
                        "1234",
                        "1"),
                BankAccount.validate("104", "1234", "1"));
        assertEquals(
                invalid(
                        BankAccountReason.UNSUPPORTED_BANK,
                        BankAccountField.BANK,
                        null,
                        "1234",
                        "1"),
                BankAccount.validate(null, "1234", "1"));
        assertEquals(
                invalid(
                        BankAccountReason.WRONG_LENGTH,
                        BankAccountField.BRANCH,
                        "001",
                        "1234",
                        "123456789"),
                BankAccount.validate("001", "1234", "12345678-9"));
        assertEquals(
                invalid(
                        BankAccountReason.INVALID_FORMAT,
                        BankAccountField.ACCOUNT,
                        "001",
                        "12343",
                        "12A456"),
                BankAccount.validate("001", "1234-3", "12A45-6"));
        assertEquals(
                invalid(
                        BankAccountReason.BAD_CHECK_DIGIT,
                        BankAccountField.BRANCH,
                        "001",
                        "12344",
                        "123456789"),
                BankAccount.validate("001", "1234-4", "12345678-9"));
        assertEquals(
                invalid(
                        BankAccountReason.BAD_CHECK_DIGIT,
                        BankAccountField.ACCOUNT,
                        "001",
                        "12343",
                        "123456780"),
                BankAccount.validate("001", "1234-3", "12345678-0"));
        // O formato da agência vem antes da conta.
        assertEquals(BankAccountField.BRANCH, BankAccount.validate("001", "12A4-3", "1").field());
        // Agência e conta nulas são lidas como vazias.
        assertEquals(
                invalid(BankAccountReason.WRONG_LENGTH, BankAccountField.BRANCH, "033", "", ""),
                BankAccount.validate("033", null, null));
        assertEquals(
                invalid(
                        BankAccountReason.WRONG_LENGTH,
                        BankAccountField.ACCOUNT,
                        "033",
                        "2001",
                        ""),
                BankAccount.validate(33, "2001", null));
    }

    @Test
    void readsTheBankCode() {
        assertTrue(BankAccount.isSupported("1"));
        assertTrue(BankAccount.isSupported("01"));
        assertTrue(BankAccount.isSupported("001"));
        assertTrue(BankAccount.isSupported(" \t001\n"));
        assertTrue(BankAccount.isSupported(1));
        assertTrue(BankAccount.isSupported(33));
        assertTrue(BankAccount.isSupported(237));
        assertTrue(BankAccount.isSupported("341"));
        assertFalse(BankAccount.isSupported("0001"));
        assertFalse(BankAccount.isSupported(""));
        assertFalse(BankAccount.isSupported("abc"));
        assertFalse(BankAccount.isSupported("1a"));
        assertFalse(BankAccount.isSupported(null));
        assertFalse(BankAccount.isSupported(-1));
        assertFalse(BankAccount.isSupported(1000));
        assertFalse(BankAccount.isSupported(104));
        assertFalse(BankAccount.isSupported("\u0661"));
        assertEquals(List.of("001", "033", "237", "341"), BankAccount.supportedBanks());
        assertThrows(
                UnsupportedOperationException.class, () -> BankAccount.supportedBanks().add("104"));
    }

    @Test
    void strips() {
        assertEquals("1234X", BankAccount.strip(" 12.34-x\t"));
        assertEquals("AZ", BankAccount.strip("az"));
        assertEquals("1/2", BankAccount.strip("1/2"));
        assertEquals("12", BankAccount.strip("1\u000B\f\r\n2"));
        assertEquals("", BankAccount.strip(null));
        assertEquals("\u00e9\u017f", BankAccount.strip("\u00e9\u017f"));
    }

    @Test
    void formatsInTheBanksLayout() {
        assertEquals(
                new BranchAndAccount("1234-3", "00012345-5"),
                BankAccount.format("001", "12343", "123455"));
        assertEquals(
                new BranchAndAccount("0001-9", "00000001-9"),
                BankAccount.format(1, "0001-9", "1-9"));
        assertEquals(
                new BranchAndAccount("2001", "01038237-7"),
                BankAccount.format("033", "2001", "10382377"));
        assertEquals(new BranchAndAccount("57", "00005-2"), BankAccount.format(341, "57", "52"));
        // Um campo que não pode ser lido fica limpo.
        assertEquals(
                new BranchAndAccount("57", "1234567"), BankAccount.format("341", "57", "123456-7"));
        assertEquals(new BranchAndAccount("1234/5", "1"), BankAccount.format("001", "1234/5", "1"));
        // Um banco não suportado: os dois limpos.
        assertEquals(
                new BranchAndAccount("1234", "001000051230"),
                BankAccount.format("104", "1234", "00100005123-0"));
        assertEquals(new BranchAndAccount("", ""), BankAccount.format(null, null, null));
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("branch", "1234-3");
        map.put("account", "12345678-9");
        BranchAndAccount value = new BranchAndAccount("1234-3", "12345678-9");
        assertEquals(map, value.toMap());
        assertEquals(List.copyOf(map.keySet()), List.copyOf(value.toMap().keySet()));
        assertThrows(UnsupportedOperationException.class, () -> value.toMap().put("x", 1));
    }

    @Test
    void resultAsAMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("valid", false);
        map.put("reason", "bad_check_digit");
        map.put("field", "account");
        map.put("bank", "001");
        map.put("branch", "12343");
        map.put("account", "123456780");
        BankAccountResult result = BankAccount.validate("001", "1234-3", "12345678-0");
        assertEquals(map, result.toMap());
        assertEquals(List.copyOf(map.keySet()), List.copyOf(result.toMap().keySet()));
        assertThrows(UnsupportedOperationException.class, () -> result.toMap().put("x", 1));
        Map<String, Object> ok = BankAccount.validate("341", "0057", "72192-0").toMap();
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
        for (String bank : BankAccount.supportedBanks()) {
            for (int i = 0; i < 200; i++) {
                BranchAndAccount generated = BankAccount.generate(bank);
                assertTrue(
                        BankAccount.isValid(bank, generated.branch(), generated.account()),
                        bank + " " + generated);
                assertFalse(generated.account().contains("-"));
                BranchAndAccount masked = BankAccount.generate(bank, true);
                assertEquals(BankAccount.format(bank, masked.branch(), masked.account()), masked);
                assertTrue(masked.account().contains("-"));
            }
        }
        assertTrue(BankAccount.generate(1).branch().matches("[0-9]{4}[0-9X]"));
        assertTrue(BankAccount.generate(341, true).account().matches("[0-9]{5}-[0-9]"));
        assertTrue(BankAccount.generate(341, false).account().matches("[0-9]{6}"));
        assertTrue(BankAccount.generate("033").branch().matches("[0-9]{4}"));
    }

    @Test
    void drawsTheBranchThenTheAccount() {
        List<List<Integer>> calls = new ArrayList<>();
        RandomSource.useSource((min, max) -> {
            calls.add(List.of(min, max));
            return 0;
        });
        assertEquals(new BranchAndAccount("00000", "00000000"), BankAccount.generate("237"));
        assertEquals(11, calls.size());
        assertEquals(new BranchAndAccount("00000", "000000000"), BankAccount.generate("001"));
        assertEquals(new BranchAndAccount("0000", "000000"), BankAccount.generate("341"));
        assertEquals(new BranchAndAccount("0000", "000000000"), BankAccount.generate("033"));
    }

    @Test
    void throwsForAnUnsupportedBank() {
        assertEquals(
                "conta-bancaria: unsupported bank \"104\"",
                assertThrows(IllegalArgumentException.class, () -> BankAccount.generate("104"))
                        .getMessage());
        assertThrows(IllegalArgumentException.class, () -> BankAccount.generate(null));
        assertThrows(IllegalArgumentException.class, () -> BankAccount.generate(1000));
    }

    @Test
    void enumCodes() {
        assertEquals("invalid_format", BankAccountReason.INVALID_FORMAT.code());
        assertEquals("wrong_length", BankAccountReason.WRONG_LENGTH.code());
        assertEquals("bad_check_digit", BankAccountReason.BAD_CHECK_DIGIT.code());
        assertEquals("unsupported_bank", BankAccountReason.UNSUPPORTED_BANK.toString());
        assertEquals("bank", BankAccountField.BANK.code());
        assertEquals("branch", BankAccountField.BRANCH.code());
        assertEquals("account", BankAccountField.ACCOUNT.toString());
    }
}
