package io.github.capibr.cep;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Validates Brazilian CEP (Código de Endereçamento Postal) numbers.
 *
 * <p>Format-only: a CEP is valid when exactly 8 digits remain once every other character is
 * removed. There is no check digit. Use it as an object ({@code new Cep(value).validate()}, with
 * allow and deny lists) or through the static methods, which mirror the TypeScript helpers.
 */
public final class Cep extends AbstractValidatableDocument {
    private static final Pattern MASK = Pattern.compile("([0-9]{5})([0-9]{3})");

    /**
     * Wraps a value to validate, masked or not.
     *
     * @param value the CEP as typed; {@code null} is reported as {@code invalid_format}
     */
    public Cep(String value) {
        super(value);
    }

    /**
     * True when {@code value} is a valid CEP, masked or not.
     *
     * @param value the CEP as typed
     * @return whether it is valid
     */
    public static boolean isValid(String value) {
        return new Cep(value).isValid();
    }

    /**
     * Validates {@code value} and returns the rich result (valid, reason, normalized, meta).
     *
     * @param value the CEP as typed
     * @return the result
     */
    public static ValidationResult validate(String value) {
        return new Cep(value).validate();
    }

    /**
     * Applies the mask 00000-000 (a value that does not fit is returned stripped).
     *
     * @param value the CEP as typed
     * @return the masked value
     */
    public static String format(String value) {
        return new Cep(value).format();
    }

    /**
     * Removes every character that is not an ASCII digit.
     *
     * @param value the CEP as typed
     * @return the digits
     */
    public static String strip(String value) {
        return new Cep(value).strip();
    }

    /**
     * Generates a valid CEP, without the mask.
     *
     * @return eight digits that pass {@link #validate(String)}
     */
    public static String generate() {
        return generate(false);
    }

    /**
     * Generates a valid CEP, for test data: eight digits drawn with {@link
     * RandomSource#randomInt(int, int)}. Any eight digits pass, so the CEP may not exist.
     *
     * @param formatted whether to return the masked form (00000-000)
     * @return a CEP that passes {@link #validate(String)}
     */
    public static String generate(boolean formatted) {
        String value = RandomSource.randomDigits(8);
        return formatted ? format(value) : value;
    }

    @Override
    public Cep denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cep denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cep allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Cep allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "cep";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        // A CEP has exactly 8 digits. This is a format check only: range and locality rules
        // belong to the consuming application, since Correios (ECT) may assign new ranges after
        // this release.
        return strip().length() == 8 ? Optional.empty() : Optional.of(ReasonCode.WRONG_LENGTH);
    }

    /** Canonical CEP mask: 00000-000. */
    @Override
    protected String mask(String stripped) {
        Matcher m = MASK.matcher(stripped);
        return m.matches() ? m.group(1) + "-" + m.group(2) : stripped;
    }
}
