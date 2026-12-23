package io.github.capibr.telefone;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * What a valid number is: its kind, and its area code and state when it has one. Mirrors the
 * TypeScript {@code TelefoneInfo} interface, the PHP class and the Python dataclass; {@link
 * #toMap()} gives the keys the other languages (and {@code spec/}) use.
 *
 * @param type the kind of number
 * @param ddd the two-digit area code (Código Nacional), or {@code null} for numbers without one
 * @param uf the state the area code belongs to, or {@code null} for numbers without one
 */
public record TelefoneInfo(TelefoneType type, String ddd, String uf) {

    /**
     * The components as plain data, shaped like the TypeScript object, with the type as its code.
     *
     * @return an unmodifiable map
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", type.code());
        map.put("ddd", ddd);
        map.put("uf", uf);
        return Collections.unmodifiableMap(map);
    }
}
