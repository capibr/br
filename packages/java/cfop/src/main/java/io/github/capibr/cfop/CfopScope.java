package io.github.capibr.cfop;

/**
 * O alcance da operação de um CFOP, lido do primeiro dígito: o {@code CfopScope} das outras
 * linguagens; {@link #code()} dá a sua string.
 */
public enum CfopScope {
    /** Dentro do estado: CFOP iniciado em 1 ou 5. */
    STATE("state"),

    /** Com outro estado: CFOP iniciado em 2 ou 6. */
    INTERSTATE("interstate"),

    /** Com o exterior: CFOP iniciado em 3 ou 7. */
    FOREIGN("foreign");

    private final String code;

    CfopScope(String code) {
        this.code = code;
    }

    /**
     * O alcance como as outras linguagens o escrevem, por exemplo {@code "interstate"}.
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
