package io.github.capibr.bankaccount;

/**
 * A qual entrada uma validação que falhou se refere; {@link #code()} dá a string que as outras
 * linguagens usam.
 */
public enum BankAccountField {
    /** O código do banco. */
    BANK("bank"),

    /** A agência. */
    BRANCH("branch"),

    /** A conta. */
    ACCOUNT("account");

    private final String code;

    BankAccountField(String code) {
        this.code = code;
    }

    /**
     * O código compartilhado por toda linguagem e pelo {@code spec/}, por exemplo {@code "bank"}.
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
