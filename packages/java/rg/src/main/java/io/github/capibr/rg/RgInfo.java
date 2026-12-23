package io.github.capibr.rg;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * What a valid number is, and whether its check digits were verified. Mirrors the TypeScript {@code
 * RgInfo} interface, the PHP class and the Python dataclass; {@link #toMap()} gives the keys the
 * other languages (and {@code spec/}) use.
 *
 * @param type {@code CIN} for a Carteira de Identidade Nacional (CPF number), {@code RG} otherwise
 * @param uf the state passed in the options, or {@code null}
 * @param checked true when check digits were verified (a CIN, through the CPF rule); false for an
 *     RG, whose shape only is checked
 */
public record RgInfo(RgType type, String uf, boolean checked) {

    /**
     * The components as plain data, shaped like the TypeScript object, with the type as its code.
     *
     * @return an unmodifiable map
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", type.code());
        map.put("uf", uf);
        map.put("checked", checked);
        return Collections.unmodifiableMap(map);
    }
}
