package io.github.capibr.ibge;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Uma unidade da federação: um dos 26 estados ou o Distrito Federal.
 *
 * <p>Espelha a interface {@code StateInfo} de TypeScript, a classe {@code StateInfo} de PHP e a
 * dataclass de Python; {@link #toMap()} dá as chaves que as outras linguagens (e o {@code spec/})
 * usam.
 *
 * @param code o código IBGE de dois dígitos, de 11 (RO) a 53 (DF)
 * @param uf a sigla, por exemplo {@code "MT"}
 * @param name o nome, por exemplo {@code "Mato Grosso"}
 * @param region a grande região, por exemplo {@link Region#CENTER_WEST}
 */
public record StateInfo(int code, String uf, String name, Region region) {
    /**
     * Os componentes como dados simples, no formato do objeto de TypeScript: {@code code}, {@code
     * uf}, {@code name} e {@code region} (o nome da região).
     *
     * @return um mapa imutável
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("code", code);
        map.put("uf", uf);
        map.put("name", name);
        map.put("region", region.code());
        return Collections.unmodifiableMap(map);
    }
}
