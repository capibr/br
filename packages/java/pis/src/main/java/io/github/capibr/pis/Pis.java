package io.github.capibr.pis;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Validates Brazilian PIS/PASEP/NIT (Programa de Integração Social) numbers.
 *
 * <p>PIS, PASEP, NIT and NIS share the same 11-digit number and the same Mod-11 check digit, so
 * this class validates all of them. Use it as an object ({@code new Pis(value).validate()}, with
 * allow and deny lists) or through the static methods, which mirror the TypeScript helpers.
 */
public final class Pis extends AbstractValidatableDocument {
    /** Weights of the 10 base digits, left to right. */
    private static final int[] WEIGHTS = {3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    private static final Pattern MASK = Pattern.compile("([0-9]{3})([0-9]{5})([0-9]{2})([0-9])");

    /**
     * Wraps a value to validate, with or without separators.
     *
     * @param value the PIS/PASEP as typed; {@code null} is reported as {@code invalid_format}
     */
    public Pis(String value) {
        super(value);
    }

    /**
     * True when {@code value} is a valid PIS/PASEP, with or without separators.
     *
     * @param value the PIS/PASEP as typed
     * @return whether it is valid
     */
    public static boolean isValid(String value) {
        return new Pis(value).isValid();
    }

    /**
     * Validates {@code value} and returns the rich result (valid, reason, normalized, meta).
     *
     * @param value the PIS/PASEP as typed
     * @return the result
     */
    public static ValidationResult validate(String value) {
        return new Pis(value).validate();
    }

    /**
     * Applies the mask 000.00000.00-0 (a value that does not fit is returned stripped).
     *
     * @param value the PIS/PASEP as typed
     * @return the formatted value
     */
    public static String format(String value) {
        return new Pis(value).format();
    }

    /**
     * Removes every character that is not an ASCII digit.
     *
     * @param value the PIS/PASEP as typed
     * @return the stripped value
     */
    public static String strip(String value) {
        return new Pis(value).strip();
    }

    /**
     * Generates a valid PIS/PASEP, without the mask.
     *
     * @return eleven digits that pass {@link #validate(String)}
     */
    public static String generate() {
        return generate(false);
    }

    /**
     * Generates a valid PIS/PASEP, for test data: ten digits drawn with {@link
     * RandomSource#randomInt(int, int)} (again while they are one digit repeated), then the check
     * digit.
     *
     * @param formatted whether to return the masked form (000.00000.00-0)
     * @return a PIS/PASEP that passes {@link #validate(String)}
     */
    public static String generate(boolean formatted) {
        // 10 random base digits, avoiding the all-same-digit sequence (reserved as invalid).
        String base = RandomSource.randomDigits(10);
        while (isRepeated(base)) {
            base = RandomSource.randomDigits(10);
        }

        String value = base + checkDigit(base);
        return formatted ? format(value) : value;
    }

    @Override
    public Pis denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Pis denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Pis allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Pis allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "pis";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String digits = strip();

        // PIS must have exactly 11 digits.
        if (digits.length() != 11) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        // Caixa Econômica Federal never issues an 11-same-digit sequence.
        if (isRepeated(digits)) {
            return Optional.of(ReasonCode.KNOWN_INVALID);
        }

        // The 11th digit is the check digit of the first 10.
        return digits.charAt(10) - '0' == checkDigit(digits)
                ? Optional.empty()
                : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /** Canonical PIS mask: 000.00000.00-0. */
    @Override
    protected String mask(String stripped) {
        Matcher m = MASK.matcher(stripped);
        return m.matches()
                ? m.group(1) + "." + m.group(2) + "." + m.group(3) + "-" + m.group(4)
                : stripped;
    }

    /** Mod-11 check digit over the 10 base digits: 11 - remainder, where 10 and 11 give 0. */
    private static int checkDigit(String base) {
        int total = 0;
        for (int i = 0; i < WEIGHTS.length; i++) {
            total += (base.charAt(i) - '0') * WEIGHTS[i];
        }
        int dv = 11 - total % 11;
        return dv >= 10 ? 0 : dv;
    }

    /** True when every character of {@code digits} is the same (000..., 111..., and so on). */
    private static boolean isRepeated(String digits) {
        return digits.chars().distinct().count() == 1;
    }
}
