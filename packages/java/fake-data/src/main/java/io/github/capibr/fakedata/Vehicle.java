package io.github.capibr.fakedata;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Um veículo fictício; {@link #toMap()} dá as chaves que as outras linguagens (e o {@code spec/})
 * usam.
 *
 * @param licensePlate a placa, Mercosul ou layout antigo
 * @param renavam o RENAVAM
 * @param modelYear de 20 anos antes do ano de referência até o ano seguinte a ele
 */
public record Vehicle(String licensePlate, String renavam, int modelYear) {

    /**
     * Todos os componentes, sob a chave que o objeto de TypeScript e o {@code spec/} usam.
     *
     * @return um mapa imutável
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("licensePlate", licensePlate);
        map.put("renavam", renavam);
        map.put("modelYear", modelYear);
        return Collections.unmodifiableMap(map);
    }
}
