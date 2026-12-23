package io.github.capibr.rg;

/**
 * What an identity number is read as: the {@code 'rg' | 'cin'} of the other languages; {@link
 * #code()} gives its string, the one {@code meta().type()} carries.
 */
public enum RgType {
    /** An RG of a state: its shape is checked, as no state publishes a check-digit rule. */
    RG("rg"),

    /** A Carteira de Identidade Nacional, whose number is the CPF: its check digits are checked. */
    CIN("cin");

    private final String code;

    RgType(String code) {
        this.code = code;
    }

    /**
     * The type as the other languages and {@code meta().type()} write it, e.g. {@code "cin"}.
     *
     * @return the lower-case code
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
