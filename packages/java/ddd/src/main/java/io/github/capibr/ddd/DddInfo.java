package io.github.capibr.ddd;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Um Código Nacional (DDD) do plano de numeração da Anatel.
 *
 * <p>Espelha a interface {@code DddInfo} de TypeScript, a classe {@code DddInfo} de PHP e a
 * dataclass de Python; {@link #toMap()} dá as chaves que as outras linguagens (e o {@code spec/})
 * usam. As listas são imutáveis.
 *
 * @param ddd o código de dois dígitos, por exemplo {@code "11"}
 * @param uf o estado (UF) a que o código pertence, por exemplo {@code "SP"}
 * @param ufs todo estado com um município sob o código na tabela da Anatel: em geral só {@code uf};
 *     o {@code "61"} cobre também municípios de Goiás em volta de Brasília
 * @param cities municípios sob o código, como lidos nas tabelas da Anatel: a capital do estado
 *     primeiro, quando o código a cobre, e depois outras sedes grandes ou regionais (não é uma
 *     lista completa)
 */
public record DddInfo(String ddd, String uf, List<String> ufs, List<String> cities) {
    /**
     * Copia as listas, para que o record não mude.
     *
     * @throws NullPointerException quando uma lista ou um dos seus itens é {@code null}
     */
    public DddInfo {
        ufs = List.copyOf(ufs);
        cities = List.copyOf(cities);
    }

    /**
     * Os componentes como dados simples, no formato do objeto de TypeScript: {@code ddd}, {@code
     * uf}, {@code ufs} e {@code cities}.
     *
     * @return um mapa imutável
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
