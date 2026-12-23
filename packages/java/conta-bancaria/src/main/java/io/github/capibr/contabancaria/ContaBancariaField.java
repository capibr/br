package io.github.capibr.contabancaria;

/**
 * Which input a failed validation refers to; {@link #code()} gives the string the other languages
 * use.
 */
public enum ContaBancariaField {
    /** The bank code. */
    BANK("bank"),

    /** The agency. */
    AGENCIA("agencia"),

    /** The account. */
    CONTA("conta");

    private final String code;

    ContaBancariaField(String code) {
        this.code = code;
    }

    /**
     * The code shared by every language and by {@code spec/}, e.g. {@code "bank"}.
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
