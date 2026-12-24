package io.github.capibr.ncm;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Um item da tabela vigente, com o início da vigência e os itens acima dele.
 *
 * <p>Espelha a interface {@code NcmInfo} de TypeScript, a classe {@code NcmInfo} de PHP e a
 * dataclass de Python; {@link #toMap()} dá as chaves e a data {@code yyyy-mm-dd} que as outras
 * linguagens (e o {@code spec/}) usam. A lista é imutável.
 *
 * @param code o código só em dígitos, por exemplo {@code "01012100"}
 * @param formatted o código com os pontos da tabela oficial, por exemplo {@code "0101.21.00"}
 * @param description a descrição do item, sem os travessões do recuo
 * @param startDate o início da vigência do item na tabela atual
 * @param hierarchy os itens acima deste na tabela, do capítulo (2 dígitos) ao item imediatamente
 *     acima: posição (4), subposições (5 e 6) e item (7), quando existem; um capítulo dá a lista
 *     vazia
 */
public record NcmInfo(
        String code,
        String formatted,
        String description,
        LocalDate startDate,
        List<NcmItem> hierarchy) {
    /**
     * Copia a lista, para que o record não mude.
     *
     * @throws NullPointerException quando a lista ou um dos seus itens é {@code null}
     */
    public NcmInfo {
        hierarchy = List.copyOf(hierarchy);
    }

    /**
     * Os componentes como dados simples, no formato do objeto de TypeScript: {@code code}, {@code
     * formatted}, {@code description}, {@code startDate} ({@code yyyy-mm-dd}) e {@code hierarchy}
     * (uma lista de mapas de {@link NcmItem#toMap()}).
     *
     * @return um mapa imutável
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("code", code);
        map.put("formatted", formatted);
        map.put("description", description);
        map.put("startDate", startDate.toString());
        map.put("hierarchy", hierarchy.stream().map(NcmItem::toMap).toList());
        return Collections.unmodifiableMap(map);
    }
}
