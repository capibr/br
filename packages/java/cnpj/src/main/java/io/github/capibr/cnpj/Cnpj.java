package io.github.capibr.cnpj;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Validates Brazilian CNPJ (Cadastro Nacional da Pessoa Jurídica) numbers.
 *
 * <p>Accepts the numeric CNPJ and the alphanumeric CNPJ that Receita Federal issues from July 2026:
 * the first 12 positions may be digits or letters A-Z, the last two (the check digits) are always
 * digits. Both use the same Mod-11 algorithm, with each character valued at its ASCII code minus 48
 * ('0'-'9' are 0-9, 'A'-'Z' are 17-42). Use it as an object ({@code new Cnpj(value).validate()},
 * with allow and deny lists) or through the static methods, which mirror the TypeScript helpers.
 */
public final class Cnpj extends AbstractValidatableDocument {
    /** Characters of the alphanumeric CNPJ body, in the order the generator draws them. */
    static final String ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    /** The whole value: twelve body characters, then the two check digits. */
    private static final Pattern SHAPE = Pattern.compile("[0-9A-Z]{12}[0-9]{2}");

    private static final Pattern MASK =
            Pattern.compile("([0-9A-Z]{2})([0-9A-Z]{3})([0-9A-Z]{3})([0-9A-Z]{4})([0-9]{2})");

    /**
     * Wraps a value to validate, masked or not, in upper or lower case.
     *
     * @param value the CNPJ as typed; {@code null} is reported as {@code invalid_format}
     */
    public Cnpj(String value) {
        super(value);
    }

    /**
     * True when {@code value} is a valid CNPJ (numeric or alphanumeric), masked or not.
     *
     * @param value the CNPJ as typed
     * @return whether it is valid
     */
    public static boolean isValid(String value) {
        return new Cnpj(value).isValid();
    }

    /**
     * Validates {@code value} and returns the rich result (valid, reason, normalized, meta).
     *
     * @param value the CNPJ as typed
     * @return the result
     */
    public static ValidationResult validate(String value) {
        return new Cnpj(value).validate();
    }

    /**
     * Applies the mask 00.000.000/0000-00 (a value that does not fit is returned stripped).
     *
     * @param value the CNPJ as typed
     * @return the masked value
     */
    public static String format(String value) {
        return new Cnpj(value).format();
    }

    /**
     * Removes the separators (ASCII whitespace, '.', '/', '-') and uppercases the ASCII letters.
     *
     * @param value the CNPJ as typed
     * @return the stripped value
     */
    public static String strip(String value) {
        return new Cnpj(value).strip();
    }

    /**
     * Generates a valid numeric CNPJ, without the mask.
     *
     * @return fourteen digits that pass {@link #validate(String)}
     */
    public static String generate() {
        return generate(false);
    }

    /**
     * Generates a valid numeric CNPJ, for test data: twelve digits drawn with {@link
     * RandomSource#randomInt(int, int)} (again while they are one digit repeated), then the check
     * digits.
     *
     * @param formatted whether to return the masked form (00.000.000/0000-00)
     * @return a CNPJ that passes {@link #validate(String)}
     */
    public static String generate(boolean formatted) {
        String base = RandomSource.randomDigits(12);
        while (isRepeated(base)) {
            base = RandomSource.randomDigits(12);
        }
        return complete(base, formatted);
    }

    /**
     * Generates a valid alphanumeric CNPJ, without the mask.
     *
     * @return fourteen characters that pass {@link #validate(String)}
     */
    public static String generateAlphanumeric() {
        return generateAlphanumeric(false);
    }

    /**
     * Generates a valid alphanumeric CNPJ, for test data: twelve characters drawn from 0-9 and A-Z
     * (again until at least one is a letter), then the check digits. {@code generate(formatted,
     * alphanumeric: true)} in the other languages, with the same draws.
     *
     * @param formatted whether to return the masked form (XX.XXX.XXX/XXXX-00)
     * @return a CNPJ that passes {@link #validate(String)} and holds at least one letter
     */
    public static String generateAlphanumeric(boolean formatted) {
        String base = randomBody();
        while (!hasLetter(base)) {
            base = randomBody();
        }
        return complete(base, formatted);
    }

    @Override
    public Cnpj denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cnpj denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cnpj allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Cnpj allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "cnpj";
    }

    /**
     * Removes the separators and uppercases ASCII letters.
     *
     * <p>CNPJ keeps letters, so it cannot strip to digits only: removes ASCII whitespace (tab, line
     * feed, vertical tab, form feed, carriage return, space), '.', '/' and '-' and uppercases a-z
     * ({@link String#toUpperCase()} would also change letters such as 'é' and 'ß', which the other
     * languages keep). Any other character is kept so that validation reports it as {@code
     * invalid_format}.
     */
    @Override
    protected String sanitize(String value) {
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c >= 'a' && c <= 'z') {
                out.append((char) (c - 32));
            } else if (!isSeparator(c)) {
                out.append(c);
            }
        }
        return out.toString();
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String value = strip();

        // A CNPJ has exactly 14 characters, counted in UTF-8 bytes as PHP's strlen() and the
        // TypeScript TextEncoder do (a lone surrogate counts 3, as TextEncoder's U+FFFD).
        if (utf8Length(value) != 14) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        // The first 12 positions are [0-9A-Z]; the check digits (13 and 14) are digits.
        if (!SHAPE.matcher(value).matches()) {
            return Optional.of(ReasonCode.INVALID_FORMAT);
        }

        // Receita Federal reserves the 14-same-digit sequences (00.000.000/0000-00 and so on).
        // The check digits are digits, so only an all-digit value can repeat one character.
        if (isRepeated(value)) {
            return Optional.of(ReasonCode.KNOWN_INVALID);
        }

        String body = value.substring(0, 12);
        int dv1 = checkDigit(body);
        String expected = body + dv1 + checkDigit(body + dv1);

        return value.equals(expected) ? Optional.empty() : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /** Headquarters (order number 0001 in positions 9 to 12) and the alphanumeric flag. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        return DocumentMeta.builder()
                .isMatriz(normalized.startsWith("0001", 8))
                .isAlphanumeric(hasLetter(normalized))
                .build();
    }

    /** Canonical mask XX.XXX.XXX/XXXX-00, with letters allowed in the first 12 positions. */
    @Override
    protected String mask(String stripped) {
        Matcher m = MASK.matcher(stripped);
        return m.matches()
                ? m.group(1)
                        + "."
                        + m.group(2)
                        + "."
                        + m.group(3)
                        + "/"
                        + m.group(4)
                        + "-"
                        + m.group(5)
                : stripped;
    }

    /** Appends both check digits to {@code base} and masks the result when asked. */
    private static String complete(String base, boolean formatted) {
        int dv1 = checkDigit(base);
        String value = base + dv1 + checkDigit(base + dv1);
        return formatted ? format(value) : value;
    }

    /** Twelve characters drawn from 0-9 and A-Z, one {@code randomInt(0, 35)} each. */
    private static String randomBody() {
        StringBuilder body = new StringBuilder(12);
        for (int i = 0; i < 12; i++) {
            body.append(ALPHABET.charAt(RandomSource.randomInt(0, ALPHABET.length() - 1)));
        }
        return body.toString();
    }

    /**
     * Mod-11 check digit over {@code chars}. Weights run 2, 3, ..., 9 from the rightmost character
     * and start again at 2 (for DV1 over 12 characters: 5 4 3 2 9 8 7 6 5 4 3 2). A remainder below
     * 2 gives 0, otherwise 11 - remainder.
     */
    private static int checkDigit(String chars) {
        int sum = 0;
        for (int i = 0; i < chars.length(); i++) {
            sum += (chars.charAt(chars.length() - 1 - i) - 48) * (2 + i % 8);
        }
        int rest = sum % 11;
        return rest < 2 ? 0 : 11 - rest;
    }

    /** The separators sanitize removes: ASCII whitespace, '.', '/' and '-'. */
    private static boolean isSeparator(char c) {
        return c == '\t'
                || c == '\n'
                || c == '\u000B'
                || c == '\f'
                || c == '\r'
                || c == ' '
                || c == '.'
                || c == '/'
                || c == '-';
    }

    /**
     * True when {@code value}, made of 0-9 and A-Z (a drawn body or a validated CNPJ), holds a
     * letter: in that alphabet the letters are the characters after '9'.
     */
    private static boolean hasLetter(String value) {
        return value.chars().anyMatch(c -> c > '9');
    }

    /** True when every character of {@code value} is the same (000..., 111..., and so on). */
    private static boolean isRepeated(String value) {
        return value.chars().distinct().count() == 1;
    }

    /**
     * Length of {@code value} in UTF-8 bytes, with a lone surrogate counted as 3 (TextEncoder
     * writes U+FFFD for it; {@link String#getBytes} would write a 1-byte '?').
     */
    static int utf8Length(String value) {
        int bytes = 0;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c < 0x80) {
                bytes += 1;
            } else if (c < 0x800) {
                bytes += 2;
            } else if (Character.isHighSurrogate(c)
                    && i + 1 < value.length()
                    && Character.isLowSurrogate(value.charAt(i + 1))) {
                bytes += 4;
                i++;
            } else {
                bytes += 3;
            }
        }
        return bytes;
    }
}
