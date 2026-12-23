package io.github.capibr.contabancaria;

/**
 * Por que uma conta bancária não validou: um dos valores de {@link
 * io.github.capibr.core.ReasonCode} que se aplicam a uma agência ou a uma conta, ou {@code
 * unsupported_bank}, próprio deste pacote, quando o código do banco não é de um banco cuja regra de
 * dígito verificador ele implementa (a conta então nunca é informada como válida). {@link #code()}
 * dá a string que as outras linguagens usam.
 */
public enum ContaBancariaReason {
    /**
     * A agência ou a conta tem um caractere que não é dígito, ou um dígito verificador que o banco
     * não usa.
     */
    INVALID_FORMAT("invalid_format"),

    /** A agência ou a conta está vazia, ou o seu número é curto ou longo demais para o banco. */
    WRONG_LENGTH("wrong_length"),

    /** O dígito verificador da agência ou da conta não confere. */
    BAD_CHECK_DIGIT("bad_check_digit"),

    /**
     * O código do banco não é de um banco cuja regra de dígito verificador este pacote implementa.
     */
    UNSUPPORTED_BANK("unsupported_bank");

    private final String code;

    ContaBancariaReason(String code) {
        this.code = code;
    }

    /**
     * O código compartilhado por toda linguagem e pelo {@code spec/}, por exemplo {@code
     * "invalid_format"}.
     *
     * @return o código em snake_case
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
