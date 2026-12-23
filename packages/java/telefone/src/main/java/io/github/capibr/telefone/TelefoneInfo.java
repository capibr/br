package io.github.capibr.telefone;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * O que é um número válido: o seu tipo e, quando ele tem, o código de área e o estado. Espelha a
 * interface {@code TelefoneInfo} de TypeScript, a classe de PHP e a dataclass de Python; {@link
 * #toMap()} dá as chaves que as outras linguagens (e o {@code spec/}) usam.
 *
 * @param type o tipo de número
 * @param ddd o código de área de dois dígitos (Código Nacional), ou {@code null} para números sem
 *     um
 * @param uf o estado a que o código de área pertence, ou {@code null} para números sem um
 */
public record TelefoneInfo(TelefoneType type, String ddd, String uf) {

    /**
     * Os componentes como dados simples, no formato do objeto de TypeScript, com o tipo como o seu
     * código.
     *
     * @return um mapa imutável
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", type.code());
        map.put("ddd", ddd);
        map.put("uf", uf);
        return Collections.unmodifiableMap(map);
    }
}
