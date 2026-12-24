package io.github.capibr.cfop;

/**
 * O sentido da operação de um CFOP, lido do primeiro dígito: o {@code CfopDirection} das outras
 * linguagens; {@link #code()} dá a sua string.
 */
public enum CfopDirection {
    /** Entrada: CFOP iniciado em 1, 2 ou 3. */
    ENTRY("entry"),

    /** Saída: CFOP iniciado em 5, 6 ou 7. */
    EXIT("exit");

    private final String code;

    CfopDirection(String code) {
        this.code = code;
    }

    /**
     * O sentido como as outras linguagens o escrevem, por exemplo {@code "entry"}.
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
