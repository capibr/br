package io.github.capibr.contabancaria;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * An agency and an account, as {@link ContaBancaria#format(String, String, String)} and {@link
 * ContaBancaria#generate(String)} give them.
 *
 * @param agencia the agency, with its check digit when the bank's agency has one
 * @param conta the account with its check digit
 */
public record AgenciaConta(String agencia, String conta) {

    /**
     * The components as plain data, shaped like the TypeScript object.
     *
     * @return an unmodifiable map from {@code "agencia"} and {@code "conta"}
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("agencia", agencia);
        map.put("conta", conta);
        return Collections.unmodifiableMap(map);
    }
}
