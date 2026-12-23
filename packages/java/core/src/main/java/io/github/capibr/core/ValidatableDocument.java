package io.github.capibr.core;

/**
 * Contract for document validators.
 *
 * <p>Rich validation, a boolean shortcut, throwing validation, format-agnostic allow and deny
 * lists, and access to the raw input. {@link AbstractValidatableDocument} is the default
 * implementation every Capibr document package extends.
 */
public interface ValidatableDocument {
    /**
     * Validates the current value and returns a rich result.
     *
     * @return the result, never {@code null}
     */
    ValidationResult validate();

    /**
     * Boolean shortcut for {@link #validate()}.
     *
     * @return {@code true} when valid
     */
    boolean isValid();

    /**
     * Validates or throws.
     *
     * @throws ValidationException carrying the reason, when the value is not valid
     */
    void validateOrFail();

    /**
     * Force-rejects the given values regardless of checksum (format-agnostic). Replaces the list
     * set before; {@code null} entries are ignored.
     *
     * @param values the values to reject, masked or not
     * @return this document
     */
    ValidatableDocument denyList(Iterable<String> values);

    /**
     * Force-accepts the given values regardless of checksum (format-agnostic). Replaces the list
     * set before; {@code null} entries are ignored.
     *
     * @param values the values to accept, masked or not
     * @return this document
     */
    ValidatableDocument allowList(Iterable<String> values);

    /**
     * Returns the raw (as provided) input value.
     *
     * @return the input, or {@code ""} when it was {@code null}
     */
    String raw();

    /**
     * Returns the canonical, unformatted value (all mask characters removed).
     *
     * @return the stripped value
     */
    String strip();

    /**
     * Returns the value with its canonical mask applied (best-effort). Presentation helper, does
     * not validate: a value that does not fit the mask is returned stripped.
     *
     * @return the formatted value
     */
    String format();
}
