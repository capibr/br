package io.github.capibr.renavam;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.Optional;

/**
 * Validates Brazilian RENAVAM (Registro Nacional de Veículos Automotores) numbers.
 *
 * <p>The number has 10 base digits and 1 check digit: the weighted sum of the base (weights 2, 3,
 * 4, 5, 6, 7, 8, 9, 2, 3 from the last base digit to the first), then 11 minus the sum modulo 11; a
 * result of 10 or 11 gives 0.
 *
 * <p>The RENAVAM has no canonical mask: {@link #format(String)} returns the digits.
 */
public final class Renavam extends AbstractValidatableDocument {
    /**
     * Weights of the 10 base digits, left to right (2, 3, 4, 5, 6, 7, 8, 9, 2, 3 from the last).
     */
    private static final int[] WEIGHTS = {3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    /**
     * Wraps a value to validate, with or without separators.
     *
     * @param value the RENAVAM as typed; {@code null} is reported as {@code invalid_format}
     */
    public Renavam(String value) {
        super(value);
    }

    /**
     * True when {@code value} is a valid RENAVAM, with or without separators.
     *
     * @param value the RENAVAM as typed
     * @return whether it is valid
     */
    public static boolean isValid(String value) {
        return new Renavam(value).isValid();
    }

    /**
     * Validates {@code value} and returns the rich result (valid, reason, normalized, meta).
     *
     * @param value the RENAVAM as typed
     * @return the result
     */
    public static ValidationResult validate(String value) {
        return new Renavam(value).validate();
    }

    /**
     * The RENAVAM has no mask: returns the digits of {@code value}.
     *
     * @param value the RENAVAM as typed
     * @return the formatted value
     */
    public static String format(String value) {
        return new Renavam(value).format();
    }

    /**
     * Removes every character that is not an ASCII digit.
     *
     * @param value the RENAVAM as typed
     * @return the stripped value
     */
    public static String strip(String value) {
        return new Renavam(value).strip();
    }

    /**
     * Generates a valid RENAVAM (11 digits, no mask), for test data: ten digits drawn with {@link
     * RandomSource#randomInt(int, int)} (again while they are one digit repeated), then the check
     * digit. TypeScript and PHP take a {@code formatted} flag that changes nothing; with no mask to
     * apply, the Java generator takes no argument, as in Python.
     *
     * @return a RENAVAM that passes {@link #validate(String)}
     */
    public static String generate() {
        String base = RandomSource.randomDigits(10);
        while (isRepeated(base)) {
            base = RandomSource.randomDigits(10);
        }
        return base + checkDigit(base);
    }

    @Override
    public Renavam denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Renavam denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Renavam allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Renavam allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "renavam";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String digits = strip();

        // A RENAVAM has exactly 11 digits.
        if (digits.length() != 11) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        // The national registry does not assign a number made of one digit repeated.
        if (isRepeated(digits)) {
            return Optional.of(ReasonCode.KNOWN_INVALID);
        }

        return digits.charAt(10) - '0' == checkDigit(digits)
                ? Optional.empty()
                : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /** Check digit of the first 10 digits of {@code digits} (the base); any later is ignored. */
    private static int checkDigit(String digits) {
        int total = 0;
        for (int i = 0; i < WEIGHTS.length; i++) {
            total += (digits.charAt(i) - '0') * WEIGHTS[i];
        }
        int dv = 11 - total % 11;
        return dv >= 10 ? 0 : dv;
    }

    /** True when every character of {@code digits} is the same (000..., 111..., and so on). */
    private static boolean isRepeated(String digits) {
        return digits.chars().distinct().count() == 1;
    }
}
