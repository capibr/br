package io.github.capibr.chavenfe;

/**
 * Who issued the document of an access key: a company (CNPJ) or a person (CPF). The {@code 'cnpj' |
 * 'cpf'} of the other languages; {@link #code()} gives its string.
 */
public enum IssuerType {
    /** A CNPJ, numeric or alphanumeric, in positions 7 to 20. */
    CNPJ("cnpj"),

    /** A CPF, in positions 10 to 20 after three zeros. */
    CPF("cpf");

    private final String code;

    IssuerType(String code) {
        this.code = code;
    }

    /**
     * The issuer type as the other languages write it, e.g. {@code "cnpj"}.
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
