package io.github.capibr.gerador;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A fake vehicle; {@link #toMap()} gives the keys the other languages (and {@code spec/}) use.
 *
 * @param placa the plate, Mercosul or old layout
 * @param renavam the RENAVAM
 * @param modelYear from 20 years before the reference year to the year after it
 */
public record Veiculo(String placa, String renavam, int modelYear) {

    /**
     * Every component, under the key the TypeScript object and {@code spec/} use.
     *
     * @return an unmodifiable map
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("placa", placa);
        map.put("renavam", renavam);
        map.put("modelYear", modelYear);
        return Collections.unmodifiableMap(map);
    }
}
