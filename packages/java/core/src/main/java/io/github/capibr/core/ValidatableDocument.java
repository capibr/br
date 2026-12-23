package io.github.capibr.core;

/**
 * Contrato dos validadores de documentos.
 *
 * <p>Validação completa, um atalho booleano, validação que lança exceção, listas de permissão e de
 * bloqueio independentes do formato e acesso à entrada bruta. {@link AbstractValidatableDocument} é
 * a implementação padrão que todo pacote de documento da Capibr estende.
 */
public interface ValidatableDocument {
    /**
     * Valida o valor atual e devolve o resultado completo.
     *
     * @return o resultado, nunca {@code null}
     */
    ValidationResult validate();

    /**
     * Atalho booleano de {@link #validate()}.
     *
     * @return {@code true} quando válido
     */
    boolean isValid();

    /**
     * Valida ou lança exceção.
     *
     * @throws ValidationException com o motivo, quando o valor não é válido
     */
    void validateOrFail();

    /**
     * Rejeita à força os valores dados, seja qual for o dígito verificador (independe do formato).
     * Substitui a lista definida antes; entradas {@code null} são ignoradas.
     *
     * @param values os valores a rejeitar, com ou sem máscara
     * @return este documento
     */
    ValidatableDocument denyList(Iterable<String> values);

    /**
     * Aceita à força os valores dados, seja qual for o dígito verificador (independe do formato).
     * Substitui a lista definida antes; entradas {@code null} são ignoradas.
     *
     * @param values os valores a aceitar, com ou sem máscara
     * @return este documento
     */
    ValidatableDocument allowList(Iterable<String> values);

    /**
     * Devolve a entrada bruta, como foi informada.
     *
     * @return a entrada, ou {@code ""} quando ela era {@code null}
     */
    String raw();

    /**
     * Devolve o valor canônico, sem formatação (sem nenhum caractere de máscara).
     *
     * @return o valor limpo
     */
    String strip();

    /**
     * Devolve o valor com a máscara canônica aplicada (melhor esforço). Auxiliar de apresentação,
     * não valida: um valor que não cabe na máscara é devolvido limpo.
     *
     * @return o valor formatado
     */
    String format();
}
