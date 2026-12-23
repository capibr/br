package io.github.capibr.core;

/**
 * Root exception for all validation errors.
 *
 * <p>Catch it to handle any failure coming out of a Capibr validator. It carries structured context
 * (the document type, the machine-readable {@link ReasonCode} and the normalized input) so callers
 * can branch programmatically instead of parsing the message, which reads {@code "<document>:
 * <code>"} as in the other languages ({@code "cpf: bad_check_digit"}). Unchecked, like the {@code
 * ValueError} the Python package raises.
 */
public class ValidationException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /** Short identifier of the document type. */
    private final String document;

    /** Why the validation failed. */
    private final ReasonCode reason;

    /** The sanitized canonical form of the input. */
    private final String normalized;

    /**
     * Creates the exception for a failed validation.
     *
     * @param document short identifier of the document type ({@code "cpf"}, {@code "cnpj"})
     * @param reason why the validation failed
     * @param normalized the sanitized canonical form of the input
     */
    public ValidationException(String document, ReasonCode reason, String normalized) {
        super(document + ": " + reason.code());
        this.document = document;
        this.reason = reason;
        this.normalized = normalized;
    }

    /**
     * Short identifier of the document type.
     *
     * @return {@code "cpf"}, {@code "cnpj"} and so on
     */
    public String document() {
        return document;
    }

    /**
     * Why the validation failed.
     *
     * @return the reason
     */
    public ReasonCode reason() {
        return reason;
    }

    /**
     * The sanitized canonical form of the input.
     *
     * @return the normalized value
     */
    public String normalized() {
        return normalized;
    }
}
