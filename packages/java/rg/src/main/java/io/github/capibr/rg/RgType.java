package io.github.capibr.rg;

/**
 * Como um número de identidade é lido: o {@code 'rg' | 'cin'} das outras linguagens; {@link
 * #code()} dá a sua string, a mesma que {@code meta().type()} traz.
 */
public enum RgType {
    /**
     * Um RG estadual: o formato é conferido, já que nenhum estado publica uma regra de dígito
     * verificador.
     */
    RG("rg"),

    /**
     * Uma Carteira de Identidade Nacional, cujo número é o CPF: os seus dígitos verificadores são
     * conferidos.
     */
    CIN("cin");

    private final String code;

    RgType(String code) {
        this.code = code;
    }

    /**
     * O tipo como as outras linguagens e {@code meta().type()} o escrevem, por exemplo {@code
     * "cin"}.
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
