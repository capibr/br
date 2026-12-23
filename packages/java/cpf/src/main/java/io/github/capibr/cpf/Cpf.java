package io.github.capibr.cpf;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Validates Brazilian CPF (Cadastro de Pessoas Físicas) numbers.
 *
 * <p>Applies the Mod-11 check-digit algorithm with two verification digits. Use it as an object
 * ({@code new Cpf(value).validate()}, with allow and deny lists) or through the static methods
 * {@link #validate(String)}, {@link #isValid(String)}, {@link #format(String)}, {@link
 * #strip(String)} and {@link #generate(boolean)}, which mirror the TypeScript helpers.
 */
public final class Cpf extends AbstractValidatableDocument {
    /** Fiscal region by the 9th digit (index 8): a group of states, not a single UF. */
    private static final List<String> FISCAL_REGIONS =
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

    private static final Pattern MASK = Pattern.compile("([0-9]{3})([0-9]{3})([0-9]{3})([0-9]{2})");

    /**
     * Wraps a value to validate, masked or not.
     *
     * @param value the CPF as typed; {@code null} is reported as {@code invalid_format}
     */
    public Cpf(String value) {
        super(value);
    }

    /**
     * True when {@code value} is a valid CPF, masked or not.
     *
     * @param value the CPF as typed
     * @return whether it is valid
     */
    public static boolean isValid(String value) {
        return new Cpf(value).isValid();
    }

    /**
     * Validates {@code value} and returns the rich result (valid, reason, normalized, meta).
     *
     * @param value the CPF as typed
     * @return the result
     */
    public static ValidationResult validate(String value) {
        return new Cpf(value).validate();
    }

    /**
     * Applies the mask 000.000.000-00 (a value that does not fit is returned stripped).
     *
     * @param value the CPF as typed
     * @return the masked value
     */
    public static String format(String value) {
        return new Cpf(value).format();
    }

    /**
     * Removes every character that is not an ASCII digit.
     *
     * @param value the CPF as typed
     * @return the digits
     */
    public static String strip(String value) {
        return new Cpf(value).strip();
    }

    /**
     * Generates a valid CPF, without the mask.
     *
     * @return eleven digits that pass {@link #validate(String)}
     */
    public static String generate() {
        return generate(false);
    }

    /**
     * Generates a valid CPF, for test data: the numbers pass validation but are random and may
     * belong to a real person. Draws nine digits with {@link RandomSource#randomInt(int, int)}
     * (again while they are one digit repeated), as the other languages do.
     *
     * @param formatted whether to return the masked form (000.000.000-00)
     * @return a CPF that passes {@link #validate(String)}
     */
    public static String generate(boolean formatted) {
        // 9 random base digits, avoiding the all-same-digit sequence (reserved as invalid).
        String base = RandomSource.randomDigits(9);
        while (isRepeated(base)) {
            base = RandomSource.randomDigits(9);
        }

        int dv1 = checkDigit(base, 10);
        String value = base + dv1 + checkDigit(base + dv1, 11);

        return formatted ? format(value) : value;
    }

    @Override
    public Cpf denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cpf denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cpf allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Cpf allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "cpf";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String digits = strip();

        // CPF must have exactly 11 digits.
        if (digits.length() != 11) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        // Receita Federal reserves every 11-same-digit sequence (000...000, 111...111) as
        // invalid: no valid CPF has all digits equal.
        if (isRepeated(digits)) {
            return Optional.of(ReasonCode.KNOWN_INVALID);
        }

        // DV1: weighted sum of the first 9 digits (weights 10 down to 2), mod 11.
        // DV2: weighted sum of the first 10 digits, DV1 included (weights 11 down to 2).
        // In both, a remainder below 2 gives 0, otherwise 11 - remainder.
        String expected =
                ""
                        + checkDigit(digits.substring(0, 9), 10)
                        + checkDigit(digits.substring(0, 10), 11);

        return digits.endsWith(expected)
                ? Optional.empty()
                : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /** Fiscal region (group of states) inferred from the 9th digit. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        return DocumentMeta.builder().uf(FISCAL_REGIONS.get(normalized.charAt(8) - '0')).build();
    }

    /** Canonical CPF mask: 000.000.000-00. */
    @Override
    protected String mask(String stripped) {
        Matcher m = MASK.matcher(stripped);
        return m.matches()
                ? m.group(1) + "." + m.group(2) + "." + m.group(3) + "-" + m.group(4)
                : stripped;
    }

    /** Mod-11 check digit with descending weights from {@code startWeight}; rest below 2 is 0. */
    private static int checkDigit(String digits, int startWeight) {
        int sum = 0;
        for (int i = 0; i < digits.length(); i++) {
            sum += (digits.charAt(i) - '0') * (startWeight - i);
        }
        int rest = sum % 11;
        return rest < 2 ? 0 : 11 - rest;
    }

    /** True when every character of {@code digits} is the same (000..., 111..., and so on). */
    private static boolean isRepeated(String digits) {
        return digits.chars().distinct().count() == 1;
    }
}
