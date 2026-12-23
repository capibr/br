package io.github.capibr.cns;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Validates Brazilian CNS (Cartão Nacional de Saúde) numbers.
 *
 * <p>Follows the Ministry of Health routine: a card starting with 1 or 2 is definitive and derived
 * from a PIS number; a card starting with 7, 8 or 9 is provisional and only needs its weighted sum
 * to be divisible by 11. {@code meta().type()} says which: {@code "definitive"} or {@code
 * "provisional"}.
 */
public final class Cns extends AbstractValidatableDocument {
    private static final Pattern MASK = Pattern.compile("([0-9]{3})([0-9]{4})([0-9]{4})([0-9]{4})");

    /**
     * Wraps a value to validate, with or without separators.
     *
     * @param value the CNS as typed; {@code null} is reported as {@code invalid_format}
     */
    public Cns(String value) {
        super(value);
    }

    /**
     * True when {@code value} is a valid CNS, with or without separators.
     *
     * @param value the CNS as typed
     * @return whether it is valid
     */
    public static boolean isValid(String value) {
        return new Cns(value).isValid();
    }

    /**
     * Validates {@code value} and returns the rich result (valid, reason, normalized, meta).
     *
     * @param value the CNS as typed
     * @return the result
     */
    public static ValidationResult validate(String value) {
        return new Cns(value).validate();
    }

    /**
     * Applies the mask 000 0000 0000 0000 (a value that does not fit is returned stripped).
     *
     * @param value the CNS as typed
     * @return the formatted value
     */
    public static String format(String value) {
        return new Cns(value).format();
    }

    /**
     * Removes every character that is not an ASCII digit.
     *
     * @param value the CNS as typed
     * @return the stripped value
     */
    public static String strip(String value) {
        return new Cns(value).strip();
    }

    /**
     * Generates a valid CNS (provisional type, leading 7, 8 or 9), without the mask.
     *
     * @return fifteen digits that pass {@link #validate(String)}
     */
    public static String generate() {
        return generate(false);
    }

    /**
     * Generates a valid CNS (provisional type, leading 7, 8 or 9), for test data.
     *
     * <p>Provisional cards only require the weighted sum (weights 15 down to 1) to be divisible by
     * 11, so the first 14 digits are drawn at random and the last one is solved; when no single
     * digit closes the sum, it draws again.
     *
     * @param formatted whether to return the masked form (000 0000 0000 0000)
     * @return a CNS that passes {@link #validate(String)}
     */
    public static String generate(boolean formatted) {
        String head = drawHead();
        // The 15th weight is 1, so the last digit must make the total divisible by 11.
        int last = (11 - weightedSum(head) % 11) % 11;
        while (last == 10) {
            // A last digit of 10 does not exist: draw again.
            head = drawHead();
            last = (11 - weightedSum(head) % 11) % 11;
        }
        String value = head + last;
        return formatted ? format(value) : value;
    }

    @Override
    public Cns denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cns denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cns allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Cns allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "cns";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String digits = strip();

        // CNS must have exactly 15 digits.
        if (digits.length() != 15) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        char first = digits.charAt(0);

        // Definitive (1 or 2): built from the PIS in the first 11 digits (weights 15 down to 5).
        // DV = 11 - remainder, with the Ministry of Health rules:
        //   - DV 11 becomes 0, suffix '000';
        //   - DV 10: add 2 to the sum, DV = 11 - new remainder, suffix '001';
        //   - otherwise suffix '000'.
        if (first == '1' || first == '2') {
            String pis = digits.substring(0, 11);
            int total = weightedSum(pis);
            int dv = 11 - total % 11;
            String expected;
            if (dv == 11) {
                expected = pis + "0000";
            } else if (dv == 10) {
                expected = pis + "001" + (11 - (total + 2) % 11);
            } else {
                expected = pis + "000" + dv;
            }
            return digits.equals(expected)
                    ? Optional.empty()
                    : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
        }

        // Provisional (7, 8 or 9): the weighted sum (15 down to 1) must be divisible by 11.
        if (first >= '7') {
            return weightedSum(digits) % 11 == 0
                    ? Optional.empty()
                    : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
        }

        // Any other leading digit (0, 3, 4, 5 or 6) is not a CNS range.
        return Optional.of(ReasonCode.INVALID_FORMAT);
    }

    /** CNS type from the leading digit: 1 and 2 definitive, 7, 8 and 9 provisional. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        return DocumentMeta.builder()
                .type(normalized.charAt(0) < '7' ? "definitive" : "provisional")
                .build();
    }

    /** Canonical CNS mask: 000 0000 0000 0000. */
    @Override
    protected String mask(String stripped) {
        Matcher m = MASK.matcher(stripped);
        return m.matches()
                ? m.group(1) + " " + m.group(2) + " " + m.group(3) + " " + m.group(4)
                : stripped;
    }

    /** The first 14 digits of a provisional card: a leading 7, 8 or 9, then 13 random digits. */
    private static String drawHead() {
        return RandomSource.randomDigits(14, String.valueOf(RandomSource.randomInt(7, 9)));
    }

    /** Sum of each digit of {@code digits} times its weight, from 15 down. */
    private static int weightedSum(String digits) {
        int sum = 0;
        for (int i = 0; i < digits.length(); i++) {
            sum += (digits.charAt(i) - '0') * (15 - i);
        }
        return sum;
    }
}
