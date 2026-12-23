package io.github.capibr.core;

/**
 * Motivo, legível por máquina, de uma validação ter falhado.
 *
 * <p>Códigos estáveis em snake_case, os mesmos em toda linguagem, feitos para tratamento no código
 * e para servir de chave de mensagens traduzidas; nunca traduza o próprio código. {@link #code()}
 * devolve a mesma string que o {@code ReasonCode} de TypeScript, PHP e Python, conferida pela suíte
 * de paridade entre linguagens ({@code spec/} na raiz do repositório), e {@link #toString()}
 * também.
 *
 * <p>As constantes seguem a ordem de {@code spec/schema/reasons.json}. Quando mais de um motivo se
 * aplica, o resultado é determinístico e igual em toda linguagem:
 *
 * <ol>
 *   <li>Um valor {@code null} é {@code invalid_format}, antes das listas (o "não é string" das
 *       outras linguagens).
 *   <li>Em seguida vêm as listas de quem chamou: um valor na lista de permissão é válido e um na
 *       lista de bloqueio é {@code denied}, digam o que disserem as verificações abaixo.
 *   <li>Depois cada validador roda as próprias verificações e informa a primeira que falha. Um
 *       documento pode ordená-las como sua regra pede (o CPF verifica {@code known_invalid} antes
 *       dos dígitos verificadores, que todo CPF de dígitos repetidos acaba satisfazendo).
 * </ol>
 */
public enum ReasonCode {
    /**
     * Caracteres ou formato errados (não dígitos, separadores errados, conjunto de caracteres
     * errado).
     */
    INVALID_FORMAT("invalid_format"),

    /** Classe de caracteres certa, quantidade de caracteres errada. */
    WRONG_LENGTH("wrong_length"),

    /** Formato e tamanho corretos, mas os dígitos verificadores não conferem. */
    BAD_CHECK_DIGIT("bad_check_digit"),

    /** A UF (estado) informada não é uma unidade federativa brasileira válida. */
    UNKNOWN_UF("unknown_uf"),

    /** Uma sequência reservada que nunca é emitida (por exemplo, 111.111.111-11). */
    KNOWN_INVALID("known_invalid"),

    /** O valor está na lista de bloqueio informada por quem chamou. */
    DENIED("denied");

    private final String code;

    ReasonCode(String code) {
        this.code = code;
    }

    /**
     * O código compartilhado por toda linguagem e pelo {@code spec/}, por exemplo {@code
     * "bad_check_digit"}.
     *
     * @return o código em snake_case
     */
    public String code() {
        return code;
    }

    /** Devolve {@link #code()}, para que um motivo seja impresso como nas outras linguagens. */
    @Override
    public String toString() {
        return code;
    }
}
