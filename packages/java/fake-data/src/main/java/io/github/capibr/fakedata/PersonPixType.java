package io.github.capibr.fakedata;

/**
 * Tipos de chave PIX que uma pessoa gerada pode receber (uma pessoa não tem CNPJ): o {@code
 * PessoaPixType} das outras linguagens.
 */
public enum PessoaPixType {
    /** O CPF da pessoa, sem máscara. */
    CPF("cpf"),

    /** O e-mail da pessoa. */
    EMAIL("email"),

    /** O celular da pessoa, como {@code +55} seguido do número. */
    PHONE("phone"),

    /** Uma chave aleatória (EVP). */
    EVP("evp");

    private final String code;

    PessoaPixType(String code) {
        this.code = code;
    }

    /**
     * A string que as outras linguagens e o {@code spec/} usam, por exemplo {@code "cpf"}.
     *
     * @return o código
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
