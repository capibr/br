package io.github.capibr.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Base implementation for document validators.
 *
 * <p>Subclasses implement {@link #doValidate()} with document-specific logic, returning an empty
 * {@link Optional} when valid or the {@link ReasonCode} that applies otherwise. This class owns the
 * allow and deny lists, metadata assembly and the validate / isValid / validateOrFail flow. Each
 * Capibr document package extends it, as in TypeScript, PHP and Python.
 */
public abstract class AbstractValidatableDocument implements ValidatableDocument {
    private final boolean present;
    private final String raw;
    private List<String> denyList = List.of();
    private List<String> allowList = List.of();

    /**
     * Keeps {@code value} as typed.
     *
     * @param value the document as typed; {@code null} is kept as an empty raw value and always
     *     reported as {@code invalid_format} instead of throwing, as the other languages do with a
     *     value that is not a string
     */
    protected AbstractValidatableDocument(String value) {
        this.present = value != null;
        this.raw = present ? value : "";
    }

    @Override
    public String raw() {
        return raw;
    }

    @Override
    public String strip() {
        return sanitize(raw);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Delegates to {@link #mask(String)}, which returns the stripped value unchanged when it
     * does not fit the mask.
     */
    @Override
    public String format() {
        return mask(sanitize(raw));
    }

    @Override
    public AbstractValidatableDocument denyList(Iterable<String> values) {
        this.denyList = copy(values);
        return this;
    }

    /**
     * Varargs form of {@link #denyList(Iterable)}.
     *
     * @param values the values to reject, masked or not
     * @return this document
     */
    public AbstractValidatableDocument denyList(String... values) {
        return denyList(Arrays.asList(values));
    }

    @Override
    public AbstractValidatableDocument allowList(Iterable<String> values) {
        this.allowList = copy(values);
        return this;
    }

    /**
     * Varargs form of {@link #allowList(Iterable)}.
     *
     * @param values the values to accept, masked or not
     * @return this document
     */
    public AbstractValidatableDocument allowList(String... values) {
        return allowList(Arrays.asList(values));
    }

    @Override
    public ValidationResult validate() {
        String normalized = sanitize(raw);

        // A null value is never a document, whatever the lists say.
        if (!present) {
            return ValidationResult.failure(ReasonCode.INVALID_FORMAT, normalized);
        }

        // The allow list wins over everything, including the checksum. The value was
        // force-accepted by the caller, not proven to be a well-formed document, so no
        // metadata is extracted (extractMeta() assumes a validated shape).
        if (allowList.contains(normalized)) {
            return ValidationResult.success(normalized);
        }

        if (denyList.contains(normalized)) {
            return ValidationResult.failure(ReasonCode.DENIED, normalized);
        }

        Optional<ReasonCode> reason = doValidate();
        if (reason.isPresent()) {
            return ValidationResult.failure(reason.get(), normalized);
        }

        return ValidationResult.success(normalized, extractMeta(normalized));
    }

    @Override
    public boolean isValid() {
        return validate().valid();
    }

    @Override
    public void validateOrFail() {
        ValidationResult result = validate();
        if (!result.valid()) {
            throw new ValidationException(documentName(), result.reason(), result.normalized());
        }
    }

    /**
     * Document-specific validation, run after the lists.
     *
     * @return empty when valid, otherwise the reason that applies (respecting the {@link
     *     ReasonCode} precedence order)
     */
    protected abstract Optional<ReasonCode> doValidate();

    /**
     * Short identifier of the document type, used in exceptions ({@code "cpf"}, {@code "cnpj"}).
     * Must match the TypeScript, PHP and Python counterparts.
     *
     * @return the identifier
     */
    protected abstract String documentName();

    /**
     * Extracts metadata from a valid, normalized value. Default: no metadata.
     *
     * @param normalized the sanitized value, already validated
     * @return the metadata, or {@code null}
     */
    protected DocumentMeta extractMeta(String normalized) {
        return null;
    }

    /**
     * Normalizes a value for comparison and validation.
     *
     * <p>Default: removes every character that is not an ASCII digit ({@code 0} to {@code 9}).
     * {@link Character#isDigit(char)} would keep other digits (Arabic-Indic, full-width), which
     * TypeScript and PHP remove. Validators whose format keeps letters (alphanumeric CNPJ, Mercosul
     * plate) override this.
     *
     * @param value the value to normalize
     * @return the normalized value
     */
    protected String sanitize(String value) {
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c >= '0' && c <= '9') {
                out.append(c);
            }
        }
        return out.toString();
    }

    /**
     * Applies the document's canonical mask to an already-stripped value.
     *
     * <p>Default: no mask. Validators with a mask override this and must return the input unchanged
     * when it does not fit the mask (best-effort).
     *
     * @param stripped the sanitized value
     * @return the masked value, or {@code stripped} when it does not fit
     */
    protected String mask(String stripped) {
        return stripped;
    }

    /** Sanitizes each non-null entry, so the lists compare format-agnostically. */
    private List<String> copy(Iterable<String> values) {
        List<String> out = new ArrayList<>();
        for (String value : values) {
            if (value != null) {
                out.add(sanitize(value));
            }
        }
        return List.copyOf(out);
    }
}
