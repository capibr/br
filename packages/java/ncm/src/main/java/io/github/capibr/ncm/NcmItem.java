package io.github.capibr.ncm;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Um item da Nomenclatura Comum do Mercosul, de qualquer nível da tabela.
 *
 * <p>Espelha a interface {@code NcmItem} de TypeScript, a classe {@code NcmItem} de PHP e a
 * dataclass de Python; {@link #toMap()} dá as chaves que as outras linguagens (e o {@code spec/})
 * usam.
 *
 * @param code o código só em dígitos, por exemplo {@code "01012100"} (de 2 a 8 dígitos, conforme o
 *     nível)
 * @param formatted o código com os pontos da tabela oficial, por exemplo {@code "0101.21.00"}
 * @param description a descrição do item, como a tabela oficial a escreve, sem os travessões do
 *     recuo
 */
public record NcmItem(String code, String formatted, String description) {
    /**
     * Os componentes como dados simples, no formato do objeto de TypeScript: {@code code}, {@code
     * formatted} e {@code description}.
     *
     * @return um mapa imutável
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("code", code);
        map.put("formatted", formatted);
        map.put("description", description);
        return Collections.unmodifiableMap(map);
    }
}
