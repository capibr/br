package io.github.capibr.feriados;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A holiday or optional day off on one calendar date.
 *
 * <p>Mirrors the TypeScript {@code Holiday} interface, the PHP {@code Holiday} class and the Python
 * dataclass; {@link #toMap()} gives the keys and values (the date as {@code yyyy-mm-dd}) the other
 * languages use.
 *
 * @param date the calendar date
 * @param name the name of the holiday
 * @param type national, state or optional
 * @param uf the state of a state holiday; {@code null} for the national ones and the optional days
 * @param law the legal basis, as the official source names it
 */
public record Holiday(LocalDate date, String name, HolidayType type, String uf, String law) {

    /**
     * The components as plain data, shaped like the TypeScript object: {@code date} as {@code
     * yyyy-mm-dd}, {@code name}, {@code type} (its code), {@code uf} and {@code law}.
     *
     * @return an unmodifiable map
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
