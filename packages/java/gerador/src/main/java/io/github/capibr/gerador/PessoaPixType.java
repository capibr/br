package io.github.capibr.gerador;

/**
 * Kinds of PIX key a generated person can get (a person has no CNPJ): the {@code PessoaPixType} of
 * the other languages.
 */
public enum PessoaPixType {
    /** The person's CPF, unmasked. */
    CPF("cpf"),

    /** The person's e-mail. */
    EMAIL("email"),

    /** The person's mobile, as {@code +55} and the number. */
    PHONE("phone"),

    /** A random key (EVP). */
    EVP("evp");

    private final String code;

    PessoaPixType(String code) {
        this.code = code;
    }

    /**
     * The string the other languages and {@code spec/} use, e.g. {@code "cpf"}.
     *
     * @return the code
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
