package io.github.capibr.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Implementação base dos validadores de documentos.
 *
 * <p>As subclasses implementam {@link #doValidate()} com a regra do documento, devolvendo um {@link
 * Optional} vazio quando o valor é válido ou o {@link ReasonCode} que se aplica. Esta classe cuida
 * das listas de permissão e de bloqueio, da montagem dos metadados e do fluxo de validate / isValid
 * / validateOrFail. Todo pacote de documento da Capibr a estende, como em TypeScript, PHP e Python.
 */
public abstract class AbstractValidatableDocument implements ValidatableDocument {
    private final boolean present;
    private final String raw;
    private List<String> denyList = List.of();
    private List<String> allowList = List.of();

    /**
     * Guarda {@code value} como foi digitado.
     *
     * @param value o documento como digitado; {@code null} vira um valor bruto vazio e é sempre
     *     informado como {@code invalid_format}, sem lançar exceção, como as outras linguagens
     *     fazem com um valor que não é string
     */
    protected AbstractValidatableDocument(String value) {
        this.present = value != null;
        this.raw = present ? value : "";
    }

    @Override
    public String raw() {
        return raw;
    }

    @Override
    public String strip() {
        return sanitize(raw);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Delega a {@link #mask(String)}, que devolve o valor limpo sem alteração quando ele não
     * cabe na máscara.
     */
    @Override
    public String format() {
        return mask(sanitize(raw));
    }

    @Override
    public AbstractValidatableDocument denyList(Iterable<String> values) {
        this.denyList = copy(values);
        return this;
    }

    /**
     * Forma varargs de {@link #denyList(Iterable)}.
     *
     * @param values os valores a rejeitar, com ou sem máscara
     * @return este documento
     */
    public AbstractValidatableDocument denyList(String... values) {
        return denyList(Arrays.asList(values));
    }

    @Override
    public AbstractValidatableDocument allowList(Iterable<String> values) {
        this.allowList = copy(values);
        return this;
    }

    /**
     * Forma varargs de {@link #allowList(Iterable)}.
     *
     * @param values os valores a aceitar, com ou sem máscara
     * @return este documento
     */
    public AbstractValidatableDocument allowList(String... values) {
        return allowList(Arrays.asList(values));
    }

    @Override
    public ValidationResult validate() {
        String normalized = sanitize(raw);

        // Um valor nulo nunca é documento, digam o que disserem as listas.
        if (!present) {
            return ValidationResult.failure(ReasonCode.INVALID_FORMAT, normalized);
        }

        // A lista de permissão vence tudo, inclusive o dígito verificador. O valor foi aceito à
        // força por quem chamou, não provado como documento bem formado, então nenhum metadado é
        // extraído (extractMeta() supõe um formato já validado).
        if (allowList.contains(normalized)) {
            return ValidationResult.success(normalized);
        }

        if (denyList.contains(normalized)) {
            return ValidationResult.failure(ReasonCode.DENIED, normalized);
        }

        Optional<ReasonCode> reason = doValidate();
        if (reason.isPresent()) {
            return ValidationResult.failure(reason.get(), normalized);
        }

        return ValidationResult.success(normalized, extractMeta(normalized));
    }

    @Override
    public boolean isValid() {
        return validate().valid();
    }

    @Override
    public void validateOrFail() {
        ValidationResult result = validate();
        if (!result.valid()) {
            throw new ValidationException(documentName(), result.reason(), result.normalized());
        }
    }

    /**
     * Validação própria do documento, executada depois das listas.
     *
     * @return vazio quando válido; caso contrário, o motivo que se aplica (respeitando a ordem de
     *     precedência de {@link ReasonCode})
     */
    protected abstract Optional<ReasonCode> doValidate();

    /**
     * Identificador curto do tipo de documento, usado nas exceções ({@code "cpf"}, {@code "cnpj"}).
     * Deve coincidir com o de TypeScript, PHP e Python.
     *
     * @return o identificador
     */
    protected abstract String documentName();

    /**
     * Extrai metadados de um valor válido e normalizado. Padrão: nenhum metadado.
     *
     * @param normalized o valor limpo, já validado
     * @return os metadados, ou {@code null}
     */
    protected DocumentMeta extractMeta(String normalized) {
        return null;
    }

    /**
     * Normaliza um valor para comparação e validação.
     *
     * <p>Padrão: remove todo caractere que não seja dígito ASCII ({@code 0} a {@code 9}). {@link
     * Character#isDigit(char)} manteria outros dígitos (arábico-índicos, de largura total), que
     * TypeScript e PHP removem. Os validadores cujo formato mantém letras (CNPJ alfanumérico, placa
     * Mercosul) sobrescrevem este método.
     *
     * @param value o valor a normalizar
     * @return o valor normalizado
     */
    protected String sanitize(String value) {
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c >= '0' && c <= '9') {
                out.append(c);
            }
        }
        return out.toString();
    }

    /**
     * Aplica a máscara canônica do documento a um valor já limpo.
     *
     * <p>Padrão: sem máscara. Os validadores com máscara sobrescrevem este método e devem devolver
     * a entrada sem alteração quando ela não cabe na máscara (melhor esforço).
     *
     * @param stripped o valor limpo
     * @return o valor com máscara, ou {@code stripped} quando não cabe
     */
    protected String mask(String stripped) {
        return stripped;
    }

    /** Limpa cada entrada não nula, para que as listas comparem sem depender do formato. */
    private List<String> copy(Iterable<String> values) {
        List<String> out = new ArrayList<>();
        for (String value : values) {
            if (value != null) {
                out.add(sanitize(value));
            }
        }
        return List.copyOf(out);
    }
}
