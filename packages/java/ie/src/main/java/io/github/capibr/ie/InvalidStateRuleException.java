package io.github.capibr.ie;

import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationException;

/**
 * Lançada por {@link Ie} (construtores e {@code generate}) para um estado que não é UF brasileira.
 *
 * <p>Sempre traz o motivo {@code unknown_uf}. Estende {@link ValidationException}, então um único
 * {@code catch} a trata junto com todo outro erro de validação, como o {@code
 * InvalidStateRuleException} dos pacotes de TypeScript e PHP.
 */
public class InvalidStateRuleException extends ValidationException {
    private static final long serialVersionUID = 1L;

    /** Para {@code generate}, que não tem valor: documento {@code "ie"}, normalizado {@code ""}. */
    public InvalidStateRuleException() {
        this("ie", "");
    }

    /**
     * Cria a exceção para um valor cujo estado é desconhecido.
     *
     * @param document identificador curto do tipo de documento ({@code "ie"})
     * @param normalized o valor limpo
     */
    public InvalidStateRuleException(String document, String normalized) {
        super(document, ReasonCode.UNKNOWN_UF, normalized);
    }
}
