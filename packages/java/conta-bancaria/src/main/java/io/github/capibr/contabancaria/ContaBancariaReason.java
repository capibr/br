package io.github.capibr.contabancaria;

/**
 * Why a bank account did not validate: one of the {@link io.github.capibr.core.ReasonCode} values
 * that apply to an agency or an account, or {@code unsupported_bank}, this package's own, when the
 * bank code is not one whose check-digit rule it implements (the account is then never reported as
 * valid). {@link #code()} gives the string the other languages use.
 */
public enum ContaBancariaReason {
    /**
     * The agency or the account has a character that is not a digit, or a check digit the bank does
     * not use.
     */
    INVALID_FORMAT("invalid_format"),

    /** The agency or the account is empty, or its number is too short or too long for the bank. */
    WRONG_LENGTH("wrong_length"),

    /** The check digit of the agency or the account does not verify. */
    BAD_CHECK_DIGIT("bad_check_digit"),

    /** The bank code is not one whose check-digit rule this package implements. */
    UNSUPPORTED_BANK("unsupported_bank");

    private final String code;

    ContaBancariaReason(String code) {
        this.code = code;
    }

    /**
     * The code shared by every language and by {@code spec/}, e.g. {@code "invalid_format"}.
     *
     * @return the snake_case code
     */
    public String code() {
        return code;
    }

    /** Returns {@link #code()}. */
    @Override
    public String toString() {
        return code;
    }
}
