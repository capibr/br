package io.github.capibr.feriados;

/**
 * Options of {@link Feriados#isHoliday(LocalDate, HolidayOptions)} and {@link
 * Feriados#nextHoliday(LocalDate, HolidayOptions)}: the options object of TypeScript, the named
 * arguments of PHP and the keyword arguments of Python. Start with {@link #defaults()} and change a
 * field with the {@code with} methods, each of which returns a new record.
 *
 * @param uf also counts the holidays of this state (case and surrounding spaces are ignored), or
 *     {@code null} for the national ones only
 * @param optional also counts the federal optional days off (pontos facultativos)
 */
public record HolidayOptions(String uf, boolean optional) {
    private static final HolidayOptions DEFAULTS = new HolidayOptions(null, false);

    /**
     * No state and no optional days off: the national holidays only.
     *
     * @return the options
     */
    public static HolidayOptions defaults() {
        return DEFAULTS;
    }

    /**
     * A copy that also counts the holidays of {@code uf}.
     *
     * @param uf the state, e.g. {@code "SP"}, or {@code null} for none
     * @return the new options
     */
    public HolidayOptions withUf(String uf) {
        return new HolidayOptions(uf, optional);
    }

    /**
     * A copy that counts the federal optional days off, or not.
     *
     * @param optional whether the optional days off count
     * @return the new options
     */
    public HolidayOptions withOptional(boolean optional) {
        return new HolidayOptions(uf, optional);
    }
}
