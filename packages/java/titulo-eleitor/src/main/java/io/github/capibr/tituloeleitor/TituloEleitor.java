package io.github.capibr.tituloeleitor;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.Optional;

/**
 * Validates Brazilian voter registration numbers (título de eleitor).
 *
 * <p>The 12 digits are an 8-digit sequential number, the 2-digit code of the state where the
 * registration was made (01 to 28), and two Mod-11 check digits: the first over the sequential
 * number, the second over the state code followed by the first check digit (Resolução TSE nº
 * 23.659/2021, art. 36).
 *
 * <p>The título de eleitor has no canonical mask: {@link #format(String)} returns the digits.
 */
public final class TituloEleitor extends AbstractValidatableDocument {
    /**
     * Wraps a value to validate, with or without separators.
     *
     * @param value the voter registration number as typed; {@code null} is reported as {@code
     *     invalid_format}
     */
    public TituloEleitor(String value) {
        super(value);
    }

    /**
     * True when {@code value} is a valid voter registration number, with or without separators.
     *
     * @param value the voter registration number as typed
     * @return whether it is valid
     */
    public static boolean isValid(String value) {
        return new TituloEleitor(value).isValid();
    }

    /**
     * Validates {@code value} and returns the rich result (valid, reason, normalized, meta).
     *
     * @param value the voter registration number as typed
     * @return the result
     */
    public static ValidationResult validate(String value) {
        return new TituloEleitor(value).validate();
    }

    /**
     * The título de eleitor has no mask: returns the digits of {@code value}.
     *
     * @param value the voter registration number as typed
     * @return the formatted value
     */
    public static String format(String value) {
        return new TituloEleitor(value).format();
    }

    /**
     * Removes every character that is not an ASCII digit.
     *
     * @param value the voter registration number as typed
     * @return the stripped value
     */
    public static String strip(String value) {
        return new TituloEleitor(value).strip();
    }

    /**
     * Generates a valid voter registration number (12 digits, no mask), for test data: the
     * sequential number with {@code randomInt(1, 99999999)}, then the state code with {@code
     * randomInt(1, 28)}, then the check digits. TypeScript and PHP take a {@code formatted} flag
     * that changes nothing; with no mask to apply, the Java generator takes no argument, as in
     * Python.
     *
     * @return a number that passes {@link #validate(String)}
     */
    public static String generate() {
        // 8-digit sequential number and a state code from 01 to 28.
        String serial = pad(RandomSource.randomInt(1, 99999999), 8);
        String uf = pad(RandomSource.randomInt(1, 28), 2);
        int dv1 = firstCheckDigit(serial);
        return serial + uf + dv1 + secondCheckDigit(uf, dv1);
    }

    @Override
    public TituloEleitor denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public TituloEleitor denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public TituloEleitor allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public TituloEleitor allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "titulo-eleitor";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String digits = strip();

        // The registration number has exactly 12 digits.
        if (digits.length() != 12) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        // The electoral court does not issue all-same-digit sequences.
        if (digits.chars().distinct().count() == 1) {
            return Optional.of(ReasonCode.KNOWN_INVALID);
        }

        String uf = digits.substring(8, 10);
        int dv1 = firstCheckDigit(digits.substring(0, 8));
        if (!digits.endsWith("" + dv1 + secondCheckDigit(uf, dv1))) {
            return Optional.of(ReasonCode.BAD_CHECK_DIGIT);
        }

        // The state code runs from 01 (SP) to 28 (Exterior, ZZ): Resolução TSE nº 23.659/2021,
        // art. 36, sole paragraph, item b.
        int code = Integer.parseInt(uf);
        return code >= 1 && code <= 28 ? Optional.empty() : Optional.of(ReasonCode.UNKNOWN_UF);
    }

    /** Weighted sum of the sequential number (weights 2 to 9), mod 11; 10 gives 0. */
    private static int firstCheckDigit(String serial) {
        int sum = 0;
        for (int i = 0; i < serial.length(); i++) {
            sum += digit(serial, i) * (i + 2);
        }
        return sum % 11 % 10;
    }

    /** State code digits and the first check digit (weights 7, 8, 9), mod 11; 10 gives 0. */
    private static int secondCheckDigit(String uf, int dv1) {
        int sum = digit(uf, 0) * 7 + digit(uf, 1) * 8 + dv1 * 9;
        return sum % 11 % 10;
    }

    /**
     * The value of the ASCII digit at {@code index}. One helper for both check digits: in the first
     * alone, an offset added to every digit would go unnoticed, as its weights (2 to 9) sum to 44,
     * a multiple of 11.
     */
    private static int digit(String digits, int index) {
        return digits.charAt(index) - '0';
    }

    /** {@code number} in decimal, with zeros on the left up to {@code width} digits. */
    private static String pad(int number, int width) {
        String digits = Integer.toString(number);
        return "0".repeat(width - digits.length()) + digits;
    }
}
