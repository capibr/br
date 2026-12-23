package io.github.capibr.contabancaria;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Rich outcome of {@link ContaBancaria#validate(String, String, String)}. Mirrors the TypeScript
 * {@code ContaBancariaResult}, the PHP class and the Python dataclass of the same name; {@link
 * #toMap()} gives the keys the other languages (and {@code spec/}) use.
 *
 * @param valid whether the agency and the account are valid, check digits included
 * @param reason why not, or {@code null} when valid
 * @param field the input the reason refers to, or {@code null} when valid
 * @param bank the bank's three-digit COMPE code ({@code "001"}), or {@code null} when the code is
 *     not shaped like one
 * @param agencia the agency as {@link ContaBancaria#strip(String)} gives it
 * @param conta the account as {@link ContaBancaria#strip(String)} gives it
 */
public record ContaBancariaResult(
        boolean valid,
        ContaBancariaReason reason,
        ContaBancariaField field,
        String bank,
        String agencia,
        String conta) {

    /**
     * The components as plain data, shaped like the TypeScript object, with the reason and the
     * field as their codes.
     *
     * @return an unmodifiable map
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("valid", valid);
        map.put("reason", reason == null ? null : reason.code());
        map.put("field", field == null ? null : field.code());
        map.put("bank", bank);
        map.put("agencia", agencia);
        map.put("conta", conta);
        return Collections.unmodifiableMap(map);
    }
}
