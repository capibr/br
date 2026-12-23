package io.github.capibr.feriados;

/**
 * O tipo de um {@link Holiday}: o {@code HolidayType} das outras linguagens; {@link #code()} dá a
 * sua string. Quando duas entradas caem na mesma data, vence a declarada primeiro: um feriado
 * nacional vence um estadual, que vence um ponto facultativo.
 */
public enum HolidayType {
    /** Um feriado nacional. */
    NATIONAL("national"),

    /** Um feriado estadual. */
    STATE("state"),

    /** Um ponto facultativo federal, que não é feriado. */
    OPTIONAL("optional");

    private final String code;

    HolidayType(String code) {
        this.code = code;
    }

    /**
     * O tipo como as outras linguagens o escrevem, por exemplo {@code "national"}.
     *
     * @return o código em minúsculas
     */
    public String code() {
        return code;
    }

    /** Devolve {@link #code()}. */
    @Override
    public String toString() {
        return code;
    }
}
