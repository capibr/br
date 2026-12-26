package io.github.capibr.rg;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * O que é um número válido e se os seus dígitos verificadores foram conferidos. Espelha a interface
 * {@code RgInfo} de TypeScript, a classe de PHP e a dataclass de Python; {@link #toMap()} dá as
 * chaves que as outras linguagens (e o {@code spec/}) usam.
 *
 * @param type {@code CIN} para uma Carteira de Identidade Nacional (número do CPF), {@code RG} nos
 *     outros casos
 * @param uf o estado passado nas opções, ou {@code null}
 * @param checked verdadeiro quando os dígitos verificadores foram conferidos (uma CIN, pela regra
 *     do CPF); falso para um RG, do qual só o formato é conferido
 */
public record RgInfo(RgType type, String uf, boolean checked) {

    /**
     * Os componentes como dados simples, no formato do objeto de TypeScript, com o tipo como o seu
     * código.
     *
     * @return um mapa imutável
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", type.code());
        map.put("uf", uf);
        map.put("checked", checked);
        return Collections.unmodifiableMap(map);
    }
}
