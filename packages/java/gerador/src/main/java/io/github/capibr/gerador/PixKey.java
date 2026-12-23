package io.github.capibr.gerador;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A PIX key of a generated person.
 *
 * @param type the kind of key
 * @param key the key as PIX takes it, unmasked (a phone key is {@code +55} and the number)
 */
public record PixKey(PessoaPixType type, String key) {

    /**
     * The components as plain data, shaped like the TypeScript object: {@code type} (its code) and
     * {@code key}.
     *
     * @return an unmodifiable map
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", type.code());
        map.put("key", key);
        return Collections.unmodifiableMap(map);
    }
}
