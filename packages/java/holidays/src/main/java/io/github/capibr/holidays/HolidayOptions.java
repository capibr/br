package io.github.capibr.holidays;

/**
 * Opções de {@link Holidays#isHoliday(LocalDate, HolidayOptions)} e {@link
 * Holidays#nextHoliday(LocalDate, HolidayOptions)}: o objeto de opções de TypeScript, os argumentos
 * nomeados de PHP e os argumentos nomeados de Python. Comece com {@link #defaults()} e mude um
 * campo com os métodos {@code with}, cada um devolvendo um novo record.
 *
 * @param uf conta também os feriados deste estado (a caixa e os espaços das pontas são ignorados),
 *     ou {@code null} para só os nacionais
 * @param optional conta também os pontos facultativos federais
 */
public record HolidayOptions(String uf, boolean optional) {
    private static final HolidayOptions DEFAULTS = new HolidayOptions(null, false);

    /**
     * Sem estado e sem pontos facultativos: só os feriados nacionais.
     *
     * @return as opções
     */
    public static HolidayOptions defaults() {
        return DEFAULTS;
    }

    /**
     * Uma cópia que conta também os feriados de {@code uf}.
     *
     * @param uf o estado, por exemplo {@code "SP"}, ou {@code null} para nenhum
     * @return as novas opções
     */
    public HolidayOptions withUf(String uf) {
        return new HolidayOptions(uf, optional);
    }

    /**
     * Uma cópia que conta, ou não, os pontos facultativos federais.
     *
     * @param optional se os pontos facultativos contam
     * @return as novas opções
     */
    public HolidayOptions withOptional(boolean optional) {
        return new HolidayOptions(uf, optional);
    }
}
