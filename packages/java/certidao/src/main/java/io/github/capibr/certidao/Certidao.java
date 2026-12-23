package io.github.capibr.certidao;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Validates the matrícula of Brazilian civil registry certificates.
 *
 * <p>Birth, marriage and death certificates carry the nationwide 32-digit number of CNJ Provimento
 * 63/2017, consolidated by Provimento 149/2023. Layout: CNS of the registry office (6), acervo (2),
 * RCPN (2), year (4), book type (1), book (5), sheet (3), term (7), D1 (1), D2 (1).
 *
 * <p>Check digits use Mod-11 with a x10 step: each digit is (weighted sum x 10) % 11, where a
 * remainder of 10 gives 1. Not to be confused with the 20-digit judicial process number or the
 * real-estate CNM, which use Mod-97. The matrícula has no canonical mask: {@link #format(String)}
 * returns the digits.
 */
public final class Certidao extends AbstractValidatableDocument {
    /** The known book-type digits (position 15), in the order the generator draws them. */
    private static final List<Character> BOOK_DIGITS = List.of('1', '2', '3', '4', '5', '7');

    /** Book-type digit (position 15) to certificate kind. */
    private static final Map<Character, String> BOOK_TYPES =
            Map.of(
                    '1', "birth", // Livro A
                    '2', "marriage", // Livro B
                    '3', "marriage", // Livro B-Auxiliar
                    '4', "death", // Livro C
                    '5', "stillbirth", // Livro C-Auxiliar (natimorto)
                    '7', "other"); // Livro E

    /**
     * Wraps a value to validate, with or without separators.
     *
     * @param value the matrícula as typed; {@code null} is reported as {@code invalid_format}
     */
    public Certidao(String value) {
        super(value);
    }

    /**
     * True when {@code value} is a valid matrícula, with or without separators.
     *
     * @param value the matrícula as typed
     * @return whether it is valid
     */
    public static boolean isValid(String value) {
        return new Certidao(value).isValid();
    }

    /**
     * Validates {@code value} and returns the rich result (valid, reason, normalized, meta).
     *
     * @param value the matrícula as typed
     * @return the result
     */
    public static ValidationResult validate(String value) {
        return new Certidao(value).validate();
    }

    /**
     * The matrícula has no mask: returns the digits of {@code value}.
     *
     * @param value the matrícula as typed
     * @return the formatted value
     */
    public static String format(String value) {
        return new Certidao(value).format();
    }

    /**
     * Removes every character that is not an ASCII digit.
     *
     * @param value the matrícula as typed
     * @return the stripped value
     */
    public static String strip(String value) {
        return new Certidao(value).strip();
    }

    /**
     * Generates a valid 32-digit matrícula (no mask), for fixtures only: a random registry office
     * code, acervo 01, RCPN 55, a year from 1976 to 2025, one of the known book types, a random
     * book, sheet and term, then both check digits. It does not point to a real record.
     *
     * @return a matrícula that passes {@link #validate(String)}
     */
    public static String generate() {
        String base =
                RandomSource.randomDigits(6)
                        + "01"
                        + "55"
                        + RandomSource.randomInt(1976, 2025)
                        + BOOK_DIGITS.get(RandomSource.randomInt(0, BOOK_DIGITS.size() - 1))
                        + RandomSource.randomDigits(5)
                        + RandomSource.randomDigits(3)
                        + RandomSource.randomDigits(7);
        int d1 = checkDigit(base, 31);
        return base + d1 + checkDigit(base + d1, 32);
    }

    @Override
    public Certidao denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Certidao denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Certidao allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Certidao allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "certidao";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String digits = strip();

        // A matrícula has exactly 32 digits.
        if (digits.length() != 32) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        int d1 = checkDigit(digits.substring(0, 30), 31);
        int d2 = checkDigit(digits.substring(0, 31), 32);
        return digits.endsWith("" + d1 + d2)
                ? Optional.empty()
                : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /** Certificate kind from the book-type digit (position 15); {@code null} when unmapped. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        return DocumentMeta.builder().type(BOOK_TYPES.get(normalized.charAt(14))).build();
    }

    /** Mod-11 x10 check digit, weights descending from {@code startWeight}; 10 gives 1. */
    private static int checkDigit(String digits, int startWeight) {
        int sum = 0;
        for (int i = 0; i < digits.length(); i++) {
            sum += (digits.charAt(i) - '0') * (startWeight - i);
        }
        int dv = sum * 10 % 11;
        return dv == 10 ? 1 : dv;
    }
}
