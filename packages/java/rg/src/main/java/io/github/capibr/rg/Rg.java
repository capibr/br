package io.github.capibr.rg;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import io.github.capibr.cpf.Cpf;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Validates the RG (carteira de identidade) number, and the Carteira de Identidade Nacional (CIN),
 * whose number is the CPF.
 *
 * <p>Each state numbers its own RGs (Lei 7.116/1983 leaves the number to the issuing body), and no
 * state publishes a check-digit rule that could be confirmed in an official source. So an RG is
 * checked for its shape only: digits, optionally ending in {@code X}, 5 to 14 characters once
 * separators are dropped. With {@link RgOptions#cin()} the number is a CPF and its check digits are
 * verified.
 */
public final class Rg extends AbstractValidatableDocument {
    /** The 27 federative units. */
    private static final List<String> UFS =
            List.of(
                    "AC", "AL", "AM", "AP", "BA", "CE", "DF", "ES", "GO", "MA", "MG", "MS", "MT",
                    "PA", "PB", "PE", "PI", "PR", "RJ", "RN", "RO", "RR", "RS", "SC", "SE", "SP",
                    "TO");

    /** ASCII whitespace, which the state drops. */
    private static final Pattern WHITESPACE = Pattern.compile("[\\t\\n\\x0B\\f\\r ]");

    /** What an RG drops: ASCII whitespace, dots, hyphens and slashes. */
    private static final Pattern SEPARATORS = Pattern.compile("[\\t\\n\\x0B\\f\\r ./-]");

    /** A character that is not an ASCII digit, which a CIN drops. */
    private static final Pattern NON_DIGIT = Pattern.compile("[^0-9]");

    /** The shape of an RG: digits, optionally ending in X. */
    private static final Pattern SHAPE = Pattern.compile("[0-9]*X?");

    /** The ASCII letters a to z. */
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";

    /** The upper case of each letter of {@link #LOWER}. */
    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private final String uf;
    private final boolean ufUnknown;
    private final boolean cin;

    /**
     * Wraps an RG of no given state.
     *
     * @param value the number as typed; {@code null} is reported as {@code invalid_format}
     */
    public Rg(String value) {
        this(value, RgOptions.defaults());
    }

    /**
     * Wraps an identity number read as {@code options} say.
     *
     * @param value the number as typed; {@code null} is reported as {@code invalid_format}
     * @param options the issuing state and whether the number is a CIN
     */
    public Rg(String value, RgOptions options) {
        super(value);
        Objects.requireNonNull(options, "options");
        String state =
                options.uf() == null
                        ? null
                        : upper(WHITESPACE.matcher(options.uf()).replaceAll(""));
        this.ufUnknown = state != null && !UFS.contains(state);
        // An unknown state makes the number invalid, so it never reaches meta().
        this.uf = state;
        this.cin = options.cin();
    }

    /**
     * True when {@code value} is a valid RG, masked or not.
     *
     * @param value the number as typed
     * @return whether it is valid
     */
    public static boolean isValid(String value) {
        return new Rg(value).isValid();
    }

    /**
     * True when {@code value} is a valid RG (or CIN, with {@code options.cin()}), masked or not.
     *
     * @param value the number as typed
     * @param options the issuing state and whether the number is a CIN
     * @return whether it is valid
     */
    public static boolean isValid(String value, RgOptions options) {
        return new Rg(value, options).isValid();
    }

    /**
     * Validates {@code value} as an RG and returns the rich result.
     *
     * @param value the number as typed
     * @return the result
     */
    public static ValidationResult validate(String value) {
        return new Rg(value).validate();
    }

    /**
     * Validates {@code value} and returns the rich result; {@code meta()} carries the state passed
     * in and the type ({@code "rg"} or {@code "cin"}).
     *
     * @param value the number as typed
     * @param options the issuing state and whether the number is a CIN
     * @return the result
     */
    public static ValidationResult validate(String value, RgOptions options) {
        return new Rg(value, options).validate();
    }

    /**
     * Kind, state and whether check digits were verified, for a valid RG.
     *
     * @param value the number as typed
     * @return the information, or empty when the number is not valid
     */
    public static Optional<RgInfo> info(String value) {
        return new Rg(value).info();
    }

    /**
     * Kind, state and whether check digits were verified, for a valid number.
     *
     * @param value the number as typed
     * @param options the issuing state and whether the number is a CIN
     * @return the information, or empty when the number is not valid
     */
    public static Optional<RgInfo> info(String value, RgOptions options) {
        return new Rg(value, options).info();
    }

    /**
     * An RG has no national mask: returns it without separators.
     *
     * @param value the number as typed
     * @return the number without separators
     */
    public static String format(String value) {
        return new Rg(value).format();
    }

    /**
     * A CIN gets the CPF mask ({@code 000.000.000-00}); an RG is returned without separators.
     *
     * @param value the number as typed
     * @param options whether the number is a CIN
     * @return the formatted value
     */
    public static String format(String value, RgOptions options) {
        return new Rg(value, options).format();
    }

    /**
     * Removes the separators of an RG (ASCII whitespace, dots, hyphens and slashes) and uppercases
     * its ASCII letters.
     *
     * @param value the number as typed
     * @return the number without separators
     */
    public static String strip(String value) {
        return new Rg(value).strip();
    }

    /**
     * Removes the separators: a CIN keeps its digits only; an RG keeps digits, letters and any
     * other character, so that validation reports it as {@code invalid_format}.
     *
     * @param value the number as typed
     * @param options whether the number is a CIN
     * @return the number without separators
     */
    public static String strip(String value, RgOptions options) {
        return new Rg(value, options).strip();
    }

    /**
     * Generates an RG for test data: 9 random digits (an RG's shape; no state's check digit is
     * computed, as none could be confirmed).
     *
     * @return 9 digits
     */
    public static String generate() {
        return RandomSource.randomDigits(9);
    }

    /**
     * Generates a CIN for test data: a valid CPF, unmasked.
     *
     * @return a CPF
     */
    public static String generateCin() {
        return Cpf.generate();
    }

    /**
     * Generates a CIN for test data: a valid CPF. The {@code generate({cin: true, formatted})} of
     * the other languages.
     *
     * @param formatted whether to apply the CPF mask (000.000.000-00)
     * @return a CPF
     */
    public static String generateCin(boolean formatted) {
        return Cpf.generate(formatted);
    }

    /**
     * Kind, state and whether check digits were verified; empty when the number is not valid or was
     * accepted by the allow list only.
     *
     * @return the information, or empty
     */
    public Optional<RgInfo> info() {
        DocumentMeta meta = validate().meta();
        return meta == null
                ? Optional.empty()
                : Optional.of(new RgInfo(cin ? RgType.CIN : RgType.RG, meta.uf(), cin));
    }

    @Override
    public Rg denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Rg denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Rg allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Rg allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "rg";
    }

    /**
     * A CIN keeps the CPF's digits only. An RG drops ASCII whitespace, dots, hyphens and slashes
     * and uppercases ASCII letters; any other character is kept, so that validation reports it as
     * invalid_format.
     */
    @Override
    protected String sanitize(String value) {
        return cin
                ? NON_DIGIT.matcher(value).replaceAll("")
                : upper(SEPARATORS.matcher(value).replaceAll(""));
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        ReasonCode reason = cin ? Cpf.validate(raw()).reason() : shapeReason();
        if (reason != null) {
            return Optional.of(reason);
        }
        return ufUnknown ? Optional.of(ReasonCode.UNKNOWN_UF) : Optional.empty();
    }

    /** The state passed in, and the kind of number. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        return DocumentMeta.builder().uf(uf).type(cin ? "cin" : "rg").build();
    }

    /** A CIN takes the CPF mask (000.000.000-00); an RG has no national mask. */
    @Override
    protected String mask(String stripped) {
        return cin ? Cpf.format(stripped) : stripped;
    }

    /** Digits, optionally ending in X, 5 to 14 characters. */
    private ReasonCode shapeReason() {
        String value = strip();
        if (!SHAPE.matcher(value).matches()) {
            return ReasonCode.INVALID_FORMAT;
        }
        return value.length() < 5 || value.length() > 14 ? ReasonCode.WRONG_LENGTH : null;
    }

    /** Uppercases the ASCII letters a to z only, as PHP's strtoupper() does. */
    private static String upper(String value) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            int letter = LOWER.indexOf(c);
            out.append(letter >= 0 ? UPPER.charAt(letter) : c);
        }
        return out.toString();
    }
}
