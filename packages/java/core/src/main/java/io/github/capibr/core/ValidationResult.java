package io.github.capibr.core;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Resultado completo de uma validação.
 *
 * <p>No sucesso, {@code valid} é verdadeiro, {@code reason} é {@code null} e {@code meta} pode
 * trazer metadados extraídos. Na falha, {@code valid} é falso, {@code reason} traz a causa legível
 * por máquina e {@code meta} é {@code null}. {@code normalized} sempre traz a forma canônica e
 * limpa da entrada, válida ou não. Espelha o {@code ValidationResult} dos pacotes de TypeScript,
 * PHP e Python.
 *
 * @param valid se o valor é um documento válido
 * @param reason por que não é, ou {@code null} quando é
 * @param normalized a forma canônica e limpa da entrada
 * @param meta metadados de um documento válido, ou {@code null}
 */
public record ValidationResult(
        boolean valid, ReasonCode reason, String normalized, DocumentMeta meta) {

    /**
     * Um resultado válido sem metadados ({@code ValidationResult::valid()} em PHP).
     *
     * @param normalized a forma canônica e limpa da entrada
     * @return o resultado
     */
    public static ValidationResult success(String normalized) {
        return new ValidationResult(true, null, normalized, null);
    }

    /**
     * Um resultado válido ({@code ValidationResult::valid()} em PHP).
     *
     * @param normalized a forma canônica e limpa da entrada
     * @param meta os metadados extraídos, ou {@code null}
     * @return o resultado
     */
    public static ValidationResult success(String normalized, DocumentMeta meta) {
        return new ValidationResult(true, null, normalized, meta);
    }

    /**
     * Um resultado inválido, nunca com metadados ({@code ValidationResult::invalid()} em PHP).
     *
     * @param reason por que o valor não é válido
     * @param normalized a forma canônica e limpa da entrada
     * @return o resultado
     */
    public static ValidationResult failure(ReasonCode reason, String normalized) {
        return new ValidationResult(false, reason, normalized, null);
    }

    /**
     * O resultado como dados simples, no formato do objeto de TypeScript: {@code valid}, {@code
     * reason} (o código, ou {@code null}), {@code normalized} e {@code meta} (o seu {@link
     * DocumentMeta#toMap()}, ou {@code null}).
     *
     * @return um mapa imutável
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("valid", valid);
        map.put("reason", reason == null ? null : reason.code());
        map.put("normalized", normalized);
        map.put("meta", meta == null ? null : meta.toMap());
        return Collections.unmodifiableMap(map);
    }
}
