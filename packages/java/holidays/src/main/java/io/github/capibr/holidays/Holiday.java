package io.github.capibr.feriados;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Um feriado ou ponto facultativo numa data do calendário.
 *
 * <p>Espelha a interface {@code Holiday} de TypeScript, a classe {@code Holiday} de PHP e a
 * dataclass de Python; {@link #toMap()} dá as chaves e os valores (a data como {@code yyyy-mm-dd})
 * que as outras linguagens usam.
 *
 * @param date a data do calendário
 * @param name o nome do feriado
 * @param type nacional, estadual ou facultativo
 * @param uf o estado de um feriado estadual; {@code null} nos nacionais e nos pontos facultativos
 * @param law a base legal, como a fonte oficial a cita
 */
public record Holiday(LocalDate date, String name, HolidayType type, String uf, String law) {

    /**
     * Os componentes como dados simples, no formato do objeto de TypeScript: {@code date} como
     * {@code yyyy-mm-dd}, {@code name}, {@code type} (o seu código), {@code uf} e {@code law}.
     *
     * @return um mapa imutável
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("date", date.toString());
        map.put("name", name);
        map.put("type", type.code());
        map.put("uf", uf);
        map.put("law", law);
        return Collections.unmodifiableMap(map);
    }
}
