package io.github.capibr.ie;

import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationException;

/**
 * Thrown by {@link Ie} (constructors and {@code generate}) for a state that is not a Brazilian UF.
 *
 * <p>Always carries the reason {@code unknown_uf}. It extends {@link ValidationException}, so a
 * single {@code catch} handles it with every other validation error, as the {@code
 * InvalidStateRuleException} of the TypeScript and PHP packages does.
 */
public class InvalidStateRuleException extends ValidationException {
    private static final long serialVersionUID = 1L;

    /** For {@code generate}, which has no value: document {@code "ie"}, normalized {@code ""}. */
    public InvalidStateRuleException() {
        this("ie", "");
    }

    /**
     * Creates the exception for a value whose state is unknown.
     *
     * @param document short identifier of the document type ({@code "ie"})
     * @param normalized the sanitized value
     */
    public InvalidStateRuleException(String document, String normalized) {
        super(document, ReasonCode.UNKNOWN_UF, normalized);
    }
}
