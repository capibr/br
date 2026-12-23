package io.github.capibr.core;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Rich outcome of a validation.
 *
 * <p>On success {@code valid} is true, {@code reason} is {@code null} and {@code meta} may carry
 * extracted metadata. On failure {@code valid} is false, {@code reason} holds the machine-readable
 * cause and {@code meta} is {@code null}. {@code normalized} always reflects the sanitized
 * canonical form of the input, valid or not. Mirrors the {@code ValidationResult} of the
 * TypeScript, PHP and Python packages.
 *
 * @param valid whether the value is a valid document
 * @param reason why it is not, or {@code null} when it is
 * @param normalized the sanitized canonical form of the input
 * @param meta metadata of a valid document, or {@code null}
 */
public record ValidationResult(
        boolean valid, ReasonCode reason, String normalized, DocumentMeta meta) {

    /**
     * A valid result without metadata ({@code ValidationResult::valid()} in PHP).
     *
     * @param normalized the sanitized canonical form of the input
     * @return the result
     */
    public static ValidationResult success(String normalized) {
        return new ValidationResult(true, null, normalized, null);
    }

    /**
     * A valid result ({@code ValidationResult::valid()} in PHP).
     *
     * @param normalized the sanitized canonical form of the input
     * @param meta the extracted metadata, or {@code null}
     * @return the result
     */
    public static ValidationResult success(String normalized, DocumentMeta meta) {
        return new ValidationResult(true, null, normalized, meta);
    }

    /**
     * An invalid result, never with metadata ({@code ValidationResult::invalid()} in PHP).
     *
     * @param reason why the value is not valid
     * @param normalized the sanitized canonical form of the input
     * @return the result
     */
    public static ValidationResult failure(ReasonCode reason, String normalized) {
        return new ValidationResult(false, reason, normalized, null);
    }

    /**
     * The result as plain data, shaped like the TypeScript object: {@code valid}, {@code reason}
     * (its code, or {@code null}), {@code normalized} and {@code meta} (its {@link
     * DocumentMeta#toMap()}, or {@code null}).
     *
     * @return an unmodifiable map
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
