package io.github.capibr.boleto;

/**
 * The two boleto families: bank collection (cobrança) and utility and tax collection (arrecadação).
 * The {@code BoletoType} of the other languages; {@link #code()} gives its string, the one {@code
 * meta().type()} carries.
 */
public enum BoletoType {
    /** Bank collection: a 47-digit typeable line (Carta-Circular 2.926). */
    BANCARIO("bancario"),

    /** Utilities, taxes and other agreements: a 48-digit typeable line (FEBRABAN layout). */
    ARRECADACAO("arrecadacao");

    private final String code;

    BoletoType(String code) {
        this.code = code;
    }

    /**
     * The family as the other languages and {@code meta().type()} write it, e.g. {@code
     * "bancario"}.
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
