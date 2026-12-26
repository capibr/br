package io.github.capibr.fakedata;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Uma chave PIX de uma pessoa gerada.
 *
 * @param type o tipo de chave
 * @param key a chave como o PIX a recebe, sem máscara (uma chave de telefone é {@code +55} seguido
 *     do número)
 */
public record PixKey(PersonPixType type, String key) {

    /**
     * Os componentes como dados simples, no formato do objeto de TypeScript: {@code type} (o seu
     * código) e {@code key}.
     *
     * @return um mapa imutável
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", type.code());
        map.put("key", key);
        return Collections.unmodifiableMap(map);
    }
}
