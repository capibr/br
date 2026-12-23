package io.github.capibr.boleto;

/**
 * As duas famílias de boleto: cobrança bancária e arrecadação (concessionárias e tributos). É o
 * {@code BoletoType} das outras linguagens; {@link #code()} dá a sua string, a mesma que {@code
 * meta().type()} traz.
 */
public enum BoletoType {
    /** Cobrança bancária: linha digitável de 47 dígitos (Carta-Circular 2.926). */
    BANCARIO("bancario"),

    /**
     * Concessionárias, tributos e outros convênios: linha digitável de 48 dígitos (layout da
     * FEBRABAN).
     */
    ARRECADACAO("arrecadacao");

    private final String code;

    BoletoType(String code) {
        this.code = code;
    }

    /**
     * A família como as outras linguagens e {@code meta().type()} a escrevem, por exemplo {@code
     * "bancario"}.
     *
     * @return o código em minúsculas
     */
    public String code() {
        return code;
    }

    /** Devolve {@link #code()}. */
    @Override
    public String toString() {
        return code;
    }
}
