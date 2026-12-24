package io.github.capibr.ibge;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Um município da Divisão Territorial Brasileira do IBGE.
 *
 * <p>Espelha a interface {@code Municipality} de TypeScript, a classe {@code Municipality} de PHP e
 * a dataclass de Python; {@link #toMap()} dá as chaves que as outras linguagens (e o {@code spec/})
 * usam.
 *
 * @param code o código IBGE de sete dígitos: os dois da UF, cinco do município e o verificador
 * @param name o nome, como o IBGE o escreve, por exemplo {@code "Alta Floresta D'Oeste"}
 * @param uf a sigla da UF, por exemplo {@code "RO"}
 * @param intermediateRegionCode o código de quatro dígitos da região geográfica intermediária
 * @param intermediateRegionName o nome da região geográfica intermediária
 * @param immediateRegionCode o código de seis dígitos da região geográfica imediata
 * @param immediateRegionName o nome da região geográfica imediata
 */
public record Municipality(
        int code,
        String name,
        String uf,
        int intermediateRegionCode,
        String intermediateRegionName,
        int immediateRegionCode,
        String immediateRegionName) {
    /**
     * Os componentes como dados simples, no formato do objeto de TypeScript, com as mesmas chaves.
     *
     * @return um mapa imutável
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("code", code);
        map.put("name", name);
        map.put("uf", uf);
        map.put("intermediateRegionCode", intermediateRegionCode);
        map.put("intermediateRegionName", intermediateRegionName);
        map.put("immediateRegionCode", immediateRegionCode);
        map.put("immediateRegionName", immediateRegionName);
        return Collections.unmodifiableMap(map);
    }
}
