package io.github.capibr.ddd;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One Código Nacional (DDD) of Anatel's numbering plan.
 *
 * <p>Mirrors the TypeScript {@code DddInfo} interface, the PHP {@code DddInfo} class and the Python
 * dataclass; {@link #toMap()} gives the keys the other languages (and {@code spec/}) use. The lists
 * are unmodifiable.
 *
 * @param ddd the two-digit code, e.g. {@code "11"}
 * @param uf the state (UF) the code belongs to, e.g. {@code "SP"}
 * @param ufs every state with a municipality under the code in Anatel's table: usually just {@code
 *     uf}; {@code "61"} also covers municipalities of Goiás around Brasília
 * @param cities municipalities under the code, as read in Anatel's tables: the state capital first
 *     when the code covers it, then other large or regional seats (not a full list)
 */
public record DddInfo(String ddd, String uf, List<String> ufs, List<String> cities) {
    /**
     * Copies the lists, so that the record cannot change.
     *
     * @throws NullPointerException when a list or one of its items is {@code null}
     */
    public DddInfo {
        ufs = List.copyOf(ufs);
        cities = List.copyOf(cities);
    }

    /**
     * The components as plain data, shaped like the TypeScript object: {@code ddd}, {@code uf},
     * {@code ufs} and {@code cities}.
     *
     * @return an unmodifiable map
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("ddd", ddd);
        map.put("uf", uf);
        map.put("ufs", ufs);
        map.put("cities", cities);
        return Collections.unmodifiableMap(map);
    }
}
