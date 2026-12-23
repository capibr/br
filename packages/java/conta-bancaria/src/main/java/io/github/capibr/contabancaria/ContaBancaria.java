package io.github.capibr.contabancaria;

import io.github.capibr.contabancaria.Rules.BankRule;
import io.github.capibr.core.RandomSource;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Agency and account check digits of the banks that publish their rule: Banco do Brasil (001),
 * Santander (033), Bradesco (237) and Itaú (341).
 *
 * <p>The bank picks the rule (see {@link #supportedBanks()}); a bank whose rule this package does
 * not implement is {@code unsupported_bank}, never valid. The bank is a COMPE code given as a
 * number ({@code 1}) or a string of 1 to 3 digits with optional ASCII whitespace around it ({@code
 * "001"}, {@code " 1 "}).
 */
public final class ContaBancaria {
    /** What an agency or an account drops: ASCII whitespace, dots and hyphens. */
    private static final Pattern SEPARATORS = Pattern.compile("[\\t\\n\\x0B\\f\\r .-]");

    /** ASCII whitespace, which a bank code drops. */
    private static final Pattern WHITESPACE = Pattern.compile("[\\t\\n\\x0B\\f\\r ]");

    /** A bank code: 1 to 3 ASCII digits. */
    private static final Pattern BANK = Pattern.compile("[0-9]{1,3}");

    /** A character that is not an ASCII digit. */
    private static final Pattern NON_DIGIT = Pattern.compile("[^0-9]");

    /** The ASCII letters a to z. */
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";

    /** The upper case of each letter of {@link #LOWER}. */
    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private ContaBancaria() {}

    /**
     * An agency or an account read as the bank lays it out: the number (zero-padded) and its check
     * digit ({@code null} when the field has none), or the reason it cannot be read.
     */
    private record Field(String number, String dv, ContaBancariaReason reason) {
        static Field failure(ContaBancariaReason reason) {
            return new Field(null, null, reason);
        }

        String mask() {
            return dv == null ? number : number + "-" + dv;
        }
    }

    /**
     * Drops ASCII whitespace, dots and hyphens and upper-cases ASCII letters ({@code "1234-x"}
     * gives {@code "1234X"}). Any other character is kept, so that validation reports it as {@code
     * invalid_format}.
     *
     * @param value the agency or the account as typed; {@code null} gives {@code ""}
     * @return the stripped value
     */
    public static String strip(String value) {
        if (value == null) {
            return "";
        }
        String kept = SEPARATORS.matcher(value).replaceAll("");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < kept.length(); i++) {
            char c = kept.charAt(i);
            int letter = LOWER.indexOf(c);
            out.append(letter >= 0 ? UPPER.charAt(letter) : c);
        }
        return out.toString();
    }

    /**
     * Validates an agency and an account of a bank, check digits included. The agency is checked
     * first, then the account, each for its format, its length and then its check digit; {@code
     * field()} says which one the reason refers to.
     *
     * @param bank the COMPE code, e.g. {@code "001"}
     * @param agencia the agency, with its check digit when the bank's agency has one ({@code
     *     "1234-3"} at Banco do Brasil, {@code "1234"} at Itaú)
     * @param conta the account with its check digit ({@code "12345-6"}); leading zeros may be left
     *     out
     * @return the result
     */
    public static ContaBancariaResult validate(String bank, String agencia, String conta) {
        String ag = strip(agencia);
        String ct = strip(conta);
        String code = normalizeBank(bank);
        BankRule rule = Rules.RULES.get(code);
        if (rule == null) {
            return result(
                    ContaBancariaReason.UNSUPPORTED_BANK, ContaBancariaField.BANK, code, ag, ct);
        }
        Field agency = readAgency(rule, ag);
        if (agency.reason() != null) {
            return result(agency.reason(), ContaBancariaField.AGENCIA, code, ag, ct);
        }
        Field account = readAccount(rule, ct);
        if (account.reason() != null) {
            return result(account.reason(), ContaBancariaField.CONTA, code, ag, ct);
        }
        if (rule.agencyDv() != null
                && !rule.agencyDv().apply(agency.number()).contains(agency.dv())) {
            return result(
                    ContaBancariaReason.BAD_CHECK_DIGIT, ContaBancariaField.AGENCIA, code, ag, ct);
        }
        if (!rule.accountDv().apply(agency.number(), account.number()).contains(account.dv())) {
            return result(
                    ContaBancariaReason.BAD_CHECK_DIGIT, ContaBancariaField.CONTA, code, ag, ct);
        }
        return new ContaBancariaResult(true, null, null, code, ag, ct);
    }

    /**
     * Validates an agency and an account of a bank given as a number.
     *
     * @param bank the COMPE code, e.g. {@code 1}
     * @param agencia the agency, with its check digit when the bank's agency has one
     * @param conta the account with its check digit
     * @return the result
     */
    public static ContaBancariaResult validate(int bank, String agencia, String conta) {
        return validate(Integer.toString(bank), agencia, conta);
    }

    /**
     * True when the agency and the account of {@code bank} are valid, check digits included.
     *
     * @param bank the COMPE code, e.g. {@code "001"}
     * @param agencia the agency
     * @param conta the account
     * @return whether they are valid
     */
    public static boolean isValid(String bank, String agencia, String conta) {
        return validate(bank, agencia, conta).valid();
    }

    /**
     * True when the agency and the account of {@code bank} are valid, check digits included.
     *
     * @param bank the COMPE code, e.g. {@code 1}
     * @param agencia the agency
     * @param conta the account
     * @return whether they are valid
     */
    public static boolean isValid(int bank, String agencia, String conta) {
        return validate(bank, agencia, conta).valid();
    }

    /**
     * The agency and the account in the bank's layout: the number zero-padded to the bank's length,
     * then a hyphen and the check digit ({@code 1234-3} and {@code 00012345-5}). Best-effort, does
     * not check the digits: a field that cannot be read, or both fields of a bank that is not
     * supported, are returned as {@link #strip(String)} gives them.
     *
     * @param bank the COMPE code, e.g. {@code "001"}
     * @param agencia the agency
     * @param conta the account
     * @return the formatted agency and account
     */
    public static AgenciaConta format(String bank, String agencia, String conta) {
        String ag = strip(agencia);
        String ct = strip(conta);
        String code = normalizeBank(bank);
        BankRule rule = Rules.RULES.get(code);
        if (rule == null) {
            return new AgenciaConta(ag, ct);
        }
        Field agency = readAgency(rule, ag);
        Field account = readAccount(rule, ct);
        return new AgenciaConta(
                agency.reason() == null ? agency.mask() : ag,
                account.reason() == null ? account.mask() : ct);
    }

    /**
     * The agency and the account in the bank's layout, for a bank given as a number.
     *
     * @param bank the COMPE code, e.g. {@code 1}
     * @param agencia the agency
     * @param conta the account
     * @return the formatted agency and account
     */
    public static AgenciaConta format(int bank, String agencia, String conta) {
        return format(Integer.toString(bank), agencia, conta);
    }

    /**
     * Generates a valid agency and account of a supported bank, unmasked.
     *
     * @param bank the COMPE code, e.g. {@code "237"}
     * @return the agency and the account
     * @throws IllegalArgumentException when the bank is not supported
     */
    public static AgenciaConta generate(String bank) {
        return generate(bank, false);
    }

    /**
     * Generates a valid agency and account of a supported bank given as a number, unmasked.
     *
     * @param bank the COMPE code, e.g. {@code 237}
     * @return the agency and the account
     * @throws IllegalArgumentException when the bank is not supported
     */
    public static AgenciaConta generate(int bank) {
        return generate(Integer.toString(bank), false);
    }

    /**
     * Generates a valid agency and account of a supported bank given as a number.
     *
     * @param bank the COMPE code, e.g. {@code 237}
     * @param formatted whether to return them as {@link #format(int, String, String)} gives them
     * @return the agency and the account
     * @throws IllegalArgumentException when the bank is not supported
     */
    public static AgenciaConta generate(int bank, boolean formatted) {
        return generate(Integer.toString(bank), formatted);
    }

    /**
     * Generates a valid agency and account of a supported bank, for test data. A Bradesco check
     * digit that may be {@code 0} or {@code P} is given as {@code 0}. Draws the agency, then the
     * account, as the other languages do.
     *
     * @param bank the COMPE code, e.g. {@code "237"}
     * @param formatted whether to return them as {@link #format(String, String, String)} gives them
     * @return the agency and the account
     * @throws IllegalArgumentException when the bank is not supported
     */
    public static AgenciaConta generate(String bank, boolean formatted) {
        String code = normalizeBank(bank);
        BankRule rule = Rules.RULES.get(code);
        if (rule == null) {
            throw new IllegalArgumentException("conta-bancaria: unsupported bank \"" + bank + "\"");
        }
        String agency = RandomSource.randomDigits(4);
        String account = RandomSource.randomDigits(rule.accountLength());
        String agencia =
                rule.agencyDv() == null ? agency : agency + rule.agencyDv().apply(agency).get(0);
        String conta = account + rule.accountDv().apply(agency, account).get(0);
        return formatted ? format(bank, agencia, conta) : new AgenciaConta(agencia, conta);
    }

    /**
     * The COMPE codes of the banks whose check digits this package checks, in ascending order.
     *
     * @return {@code ["001", "033", "237", "341"]}, an unmodifiable list
     */
    public static List<String> supportedBanks() {
        return List.copyOf(Rules.RULES.keySet());
    }

    /**
     * True when {@code bank} is one of {@link #supportedBanks()} ({@code "001"}, {@code " 341 "}).
     *
     * @param bank the COMPE code as a string
     * @return whether it is supported
     */
    public static boolean isSupported(String bank) {
        return Rules.RULES.containsKey(normalizeBank(bank));
    }

    /**
     * True when {@code bank} is one of {@link #supportedBanks()} ({@code 1}, {@code 341}).
     *
     * @param bank the COMPE code as a number
     * @return whether it is supported
     */
    public static boolean isSupported(int bank) {
        return isSupported(Integer.toString(bank));
    }

    private static ContaBancariaResult result(
            ContaBancariaReason reason,
            ContaBancariaField field,
            String bank,
            String ag,
            String ct) {
        return new ContaBancariaResult(false, reason, field, bank, ag, ct);
    }

    /**
     * Reads a bank code as typed: 1 to 3 digits with optional ASCII whitespace around them. Returns
     * the zero-padded three-digit code, or {@code null} when the value is not shaped like one.
     */
    private static String normalizeBank(String bank) {
        if (bank == null) {
            return null;
        }
        String value = WHITESPACE.matcher(bank).replaceAll("");
        return BANK.matcher(value).matches() ? "0".repeat(3 - value.length()) + value : null;
    }

    private static Field readAgency(BankRule rule, String value) {
        return readField(value, rule.agencyDv() == null ? null : dvChars(rule), 4, 4);
    }

    private static Field readAccount(BankRule rule, String value) {
        return readField(value, dvChars(rule), 1, rule.accountLength());
    }

    /** The characters a check digit of the bank may be: the digits, and the bank's letter. */
    private static String dvChars(BankRule rule) {
        return "0123456789" + rule.letter();
    }

    /**
     * Splits a stripped agency or account into its number (zero-padded to {@code max} digits) and
     * its check digit, or gives the reason it cannot be read: {@code wrong_length} when it is empty
     * or the number has fewer than {@code min} or more than {@code max} digits, {@code
     * invalid_format} when the number has a character that is not a digit or the check digit is not
     * one of {@code dvChars}.
     */
    private static Field readField(String value, String dvChars, int min, int max) {
        String number = value;
        String dv = null;
        if (dvChars != null) {
            // An empty value has no check digit: the empty number is then wrong_length.
            dv = value.isEmpty() ? "" : value.substring(value.length() - 1);
            if (!dvChars.contains(dv)) {
                return Field.failure(ContaBancariaReason.INVALID_FORMAT);
            }
            number = value.substring(0, value.length() - dv.length());
        }
        if (NON_DIGIT.matcher(number).find()) {
            return Field.failure(ContaBancariaReason.INVALID_FORMAT);
        }
        if (number.length() < min || number.length() > max) {
            return Field.failure(ContaBancariaReason.WRONG_LENGTH);
        }
        return new Field("0".repeat(max - number.length()) + number, dv, null);
    }
}
