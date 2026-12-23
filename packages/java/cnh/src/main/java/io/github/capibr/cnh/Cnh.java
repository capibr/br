package io.github.capibr.cnh;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.Optional;

/**
 * Validates the registration number of the CNH (Carteira Nacional de Habilitação).
 *
 * <p>The number has 9 base digits and 2 check digits, both over the 9 base digits:
 *
 * <ol>
 *   <li>DV1: weighted sum with weights 9 down to 1, modulo 11. A remainder of 10 gives 0 and marks
 *       DV1 as overflowed.
 *   <li>DV2: weighted sum with weights 1 up to 9, modulo 11. When DV1 overflowed, 2 is subtracted,
 *       wrapping a negative result by adding 9 (so 0 becomes 9 and 1 becomes 10). A result of 10
 *       gives 0.
 * </ol>
 *
 * <p>The CNH has no canonical mask: {@link #format(String)} returns the digits.
 */
public final class Cnh extends AbstractValidatableDocument {
    /**
     * Wraps a value to validate, with or without separators.
     *
     * @param value the CNH registration number as typed; {@code null} is reported as {@code
     *     invalid_format}
     */
    public Cnh(String value) {
        super(value);
    }

    /**
     * True when {@code value} is a valid CNH registration number, with or without separators.
     *
     * @param value the number as typed
     * @return whether it is valid
     */
    public static boolean isValid(String value) {
        return new Cnh(value).isValid();
    }

    /**
     * Validates {@code value} and returns the rich result (valid, reason, normalized, meta).
     *
     * @param value the number as typed
     * @return the result
     */
    public static ValidationResult validate(String value) {
        return new Cnh(value).validate();
    }

    /**
     * The CNH has no mask: returns the digits of {@code value}.
     *
     * @param value the number as typed
     * @return the digits
     */
    public static String format(String value) {
        return new Cnh(value).format();
    }

    /**
     * Removes every character that is not an ASCII digit.
     *
     * @param value the number as typed
     * @return the digits
     */
    public static String strip(String value) {
        return new Cnh(value).strip();
    }

    /**
     * Generates a valid CNH registration number (11 digits, no mask), for test data: nine digits
     * drawn with {@link RandomSource#randomInt(int, int)} (again while they are one digit
     * repeated), then the check digits.
     *
     * @return a number that passes {@link #validate(String)}
     */
    public static String generate() {
        // A base of one digit repeated nine times gives that digit eleven times, which
        // validation rejects as known_invalid, so it is drawn again.
        String base = RandomSource.randomDigits(9);
        while (isRepeated(base)) {
            base = RandomSource.randomDigits(9);
        }
        return base + checkDigits(base);
    }

    @Override
    public Cnh denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cnh denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cnh allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Cnh allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "cnh";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String digits = strip();

        // A CNH registration number has exactly 11 digits.
        if (digits.length() != 11) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        // The issuing authority does not use a number made of one digit repeated.
        if (isRepeated(digits)) {
            return Optional.of(ReasonCode.KNOWN_INVALID);
        }

        return digits.endsWith(checkDigits(digits))
                ? Optional.empty()
                : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /** The two check digits of the first 9 digits of {@code digits} (the base), as a string. */
    private static String checkDigits(String digits) {
        int sum1 = 0;
        int sum2 = 0;
        for (int i = 0; i < 9; i++) {
            int digit = digits.charAt(i) - '0';
            sum1 += digit * (9 - i);
            sum2 += digit * (i + 1);
        }

        int dv1 = sum1 % 11;
        int dv2 = sum2 % 11;
        if (dv1 == 10) {
            dv1 = 0;
            // Subtract 2, adding 9 when the result is negative: the same as (dv2 + 9) % 11 for a
            // remainder from 0 to 10.
            dv2 = (dv2 + 9) % 11;
        }
        if (dv2 == 10) {
            dv2 = 0;
        }

        return "" + dv1 + dv2;
    }

    /** True when every character of {@code digits} is the same (000..., 111..., and so on). */
    private static boolean isRepeated(String digits) {
        return digits.chars().distinct().count() == 1;
    }
}
