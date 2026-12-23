package io.github.capibr.core;

/**
 * Machine-readable reason a validation failed.
 *
 * <p>Stable, language-independent snake_case codes intended for programmatic handling and as i18n
 * message keys; never localize the code itself. {@link #code()} returns the same string as the
 * TypeScript, PHP and Python {@code ReasonCode}, asserted by the cross-language parity suite
 * ({@code spec/} at the repository root), and so does {@link #toString()}.
 *
 * <p>The constants are declared in the order of {@code spec/schema/reasons.json}. When more than
 * one could apply, the result is deterministic and identical in every language:
 *
 * <ol>
 *   <li>A {@code null} value is {@code invalid_format}, before the lists (the "not a string" of the
 *       other languages).
 *   <li>The caller's lists come next: an allow-listed value is valid and a deny-listed one is
 *       {@code denied}, whatever the checks below would say.
 *   <li>Then each validator runs its own checks and reports the first that fails. A document may
 *       order them as its rule needs (CPF checks {@code known_invalid} before the check digits,
 *       which every all-same-digit CPF happens to satisfy).
 * </ol>
 */
public enum ReasonCode {
    /** Characters or shape are wrong (non-digits, bad separators, wrong charset). */
    INVALID_FORMAT("invalid_format"),

    /** Right character class, wrong number of characters. */
    WRONG_LENGTH("wrong_length"),

    /** Shape and length are fine, but the check digit(s) do not verify. */
    BAD_CHECK_DIGIT("bad_check_digit"),

    /** The referenced UF (state) is not a valid Brazilian federative unit. */
    UNKNOWN_UF("unknown_uf"),

    /** A reserved sequence that is never issued (e.g., 111.111.111-11). */
    KNOWN_INVALID("known_invalid"),

    /** The value matched a user-provided deny list. */
    DENIED("denied");

    private final String code;

    ReasonCode(String code) {
        this.code = code;
    }

    /**
     * The code shared by every language and by {@code spec/}, e.g. {@code "bad_check_digit"}.
     *
     * @return the snake_case code
     */
    public String code() {
        return code;
    }

    /** Returns {@link #code()}, so a reason prints the same as in the other languages. */
    @Override
    public String toString() {
        return code;
    }
}
