package io.github.capibr.placa;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Validates Brazilian vehicle plates in both layouts in use.
 *
 * <ul>
 *   <li>Mercosul: three letters, a digit, a letter and two digits (LLLNLNN, as in BRA1A23), written
 *       without a separator.
 *   <li>Old (the gray plate, still valid until the vehicle changes plates): three letters and four
 *       digits (LLLNNNN), written with a hyphen (ABC-1234).
 * </ul>
 *
 * <p>{@code meta().pattern()} says which one a valid plate uses: {@code "mercosul"} or {@code
 * "old"}.
 */
public final class Placa extends AbstractValidatableDocument {
    /** Letters a plate draws from, in the order the generator draws them. */
    static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    /** Mercosul layout, LLLNLNN (as in BRA1A23). */
    private static final Pattern MERCOSUL = Pattern.compile("[A-Z]{3}[0-9][A-Z][0-9]{2}");

    /** Old layout, LLLNNNN (as in ABC1234, written ABC-1234). */
    private static final Pattern OLD = Pattern.compile("([A-Z]{3})([0-9]{4})");

    /**
     * Wraps a value to validate, with or without the hyphen, in upper or lower case.
     *
     * @param value the plate as typed; {@code null} is reported as {@code invalid_format}
     */
    public Placa(String value) {
        super(value);
    }

    /**
     * True when {@code value} is a valid plate (Mercosul or old), with or without the hyphen.
     *
     * @param value the plate as typed
     * @return whether it is valid
     */
    public static boolean isValid(String value) {
        return new Placa(value).isValid();
    }

    /**
     * Validates {@code value} and returns the rich result; {@code meta().pattern()} holds the
     * layout.
     *
     * @param value the plate as typed
     * @return the result
     */
    public static ValidationResult validate(String value) {
        return new Placa(value).validate();
    }

    /**
     * Writes an old plate with its hyphen (ABC-1234); any other value is returned stripped.
     *
     * @param value the plate as typed
     * @return the formatted value
     */
    public static String format(String value) {
        return new Placa(value).format();
    }

    /**
     * Uppercases the ASCII letters and removes every character that is not A-Z or 0-9.
     *
     * @param value the plate as typed
     * @return the stripped value
     */
    public static String strip(String value) {
        return new Placa(value).strip();
    }

    /**
     * Generates a valid Mercosul plate (LLLNLNN), for test data. A Mercosul plate has no separator,
     * so there is no formatted form: TypeScript and PHP take a {@code formatted} flag that changes
     * nothing for it.
     *
     * @return a plate that passes {@link #validate(String)}
     */
    public static String generate() {
        return draw(false);
    }

    /**
     * Generates a valid plate in the old layout (LLLNNNN), without the hyphen. {@code
     * generate(formatted, old: true)} in the other languages, with the same draws.
     *
     * @return a plate that passes {@link #validate(String)}
     */
    public static String generateOld() {
        return generateOld(false);
    }

    /**
     * Generates a valid plate in the old layout (LLLNNNN): three letters, then four digits, one
     * {@link RandomSource#randomInt(int, int)} each.
     *
     * @param formatted whether to write it with its hyphen (ABC-1234)
     * @return a plate that passes {@link #validate(String)}
     */
    public static String generateOld(boolean formatted) {
        String plate = draw(true);
        return formatted ? format(plate) : plate;
    }

    @Override
    public Placa denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Placa denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Placa allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Placa allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "placa";
    }

    /**
     * Uppercases ASCII letters and removes every character that is not A-Z or 0-9.
     *
     * <p>A plate keeps its letters, so it cannot strip to digits only. {@link String#toUpperCase()}
     * would also change letters such as 'ß' and the dotless i, which the other languages leave
     * alone (and then remove).
     */
    @Override
    protected String sanitize(String value) {
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c >= 'a' && c <= 'z') {
                out.append((char) (c - 32));
            } else if ((c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')) {
                out.append(c);
            }
        }
        return out.toString();
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String value = strip();

        // A plate has exactly 7 characters.
        if (value.length() != 7) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        // Mercosul (LLLNLNN) or old (LLLNNNN) layout.
        return MERCOSUL.matcher(value).matches() || OLD.matcher(value).matches()
                ? Optional.empty()
                : Optional.of(ReasonCode.INVALID_FORMAT);
    }

    /** Layout of a valid plate in {@code meta().pattern()}: {@code "old"} or {@code "mercosul"}. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        return DocumentMeta.builder()
                .pattern(OLD.matcher(normalized).matches() ? "old" : "mercosul")
                .build();
    }

    /** The old plate is written with a hyphen (ABC-1234); the Mercosul plate has none. */
    @Override
    protected String mask(String stripped) {
        Matcher m = OLD.matcher(stripped);
        return m.matches() ? m.group(1) + "-" + m.group(2) : stripped;
    }

    /** Three letters, a digit, a digit (old) or a letter (Mercosul), then two digits. */
    private static String draw(boolean old) {
        return ""
                + letter()
                + letter()
                + letter()
                + digit()
                + (old ? digit() : letter())
                + digit()
                + digit();
    }

    /** One letter from A to Z. */
    private static char letter() {
        return LETTERS.charAt(RandomSource.randomInt(0, 25));
    }

    /** One digit from 0 to 9. */
    private static char digit() {
        return (char) ('0' + RandomSource.randomInt(0, 9));
    }
}
