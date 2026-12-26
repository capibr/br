package io.github.capibr.core;

/**
 * Exceção raiz de todos os erros de validação.
 *
 * <p>Capture-a para tratar qualquer falha vinda de um validador da Capibr. Ela traz contexto
 * estruturado (o tipo de documento, o {@link ReasonCode} legível por máquina e a entrada
 * normalizada), para que quem chama decida pelo código em vez de interpretar a mensagem, que tem a
 * forma {@code "<document>: <code>"} como nas outras linguagens ({@code "cpf: bad_check_digit"}).
 * Não verificada, como o {@code ValueError} que o pacote de Python lança.
 */
public class ValidationException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /** Identificador curto do tipo de documento. */
    private final String document;

    /** Por que a validação falhou. */
    private final ReasonCode reason;

    /** A forma canônica e limpa da entrada. */
    private final String normalized;

    /**
     * Cria a exceção de uma validação que falhou.
     *
     * @param document identificador curto do tipo de documento ({@code "cpf"}, {@code "cnpj"})
     * @param reason por que a validação falhou
     * @param normalized a forma canônica e limpa da entrada
     */
    public ValidationException(String document, ReasonCode reason, String normalized) {
        super(document + ": " + reason.code());
        this.document = document;
        this.reason = reason;
        this.normalized = normalized;
    }

    /**
     * Identificador curto do tipo de documento.
     *
     * @return {@code "cpf"}, {@code "cnpj"} e assim por diante
     */
    public String document() {
        return document;
    }

    /**
     * Por que a validação falhou.
     *
     * @return o motivo
     */
    public ReasonCode reason() {
        return reason;
    }

    /**
     * A forma canônica e limpa da entrada.
     *
     * @return o valor normalizado
     */
    public String normalized() {
        return normalized;
    }
}
