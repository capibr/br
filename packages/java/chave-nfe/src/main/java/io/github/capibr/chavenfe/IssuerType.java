package io.github.capibr.chavenfe;

/**
 * Quem emitiu o documento de uma chave de acesso: uma empresa (CNPJ) ou uma pessoa (CPF). É o
 * {@code 'cnpj' | 'cpf'} das outras linguagens; {@link #code()} dá a sua string.
 */
public enum IssuerType {
    /** Um CNPJ, numérico ou alfanumérico, nas posições 7 a 20. */
    CNPJ("cnpj"),

    /** Um CPF, nas posições 10 a 20, depois de três zeros. */
    CPF("cpf");

    private final String code;

    IssuerType(String code) {
        this.code = code;
    }

    /**
     * O tipo de emitente como as outras linguagens o escrevem, por exemplo {@code "cnpj"}.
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
