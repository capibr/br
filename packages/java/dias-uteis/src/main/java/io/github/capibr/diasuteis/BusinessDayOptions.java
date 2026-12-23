package io.github.capibr.diasuteis;

/**
 * Options shared by every function of {@link DiasUteis}: the options object of TypeScript, the
 * named arguments of PHP and the keyword arguments of Python. Start with {@link #defaults()} and
 * change a field with the {@code with} methods, each of which returns a new record.
 *
 * @param uf also closes the state holidays of this state (case and surrounding spaces are ignored),
 *     or {@code null} for the national ones only
 * @param optional also closes the federal optional days off (pontos facultativos)
 */
public record BusinessDayOptions(String uf, boolean optional) {
    private static final BusinessDayOptions DEFAULTS = new BusinessDayOptions(null, false);

    /**
     * No state and no optional days off: only weekends and national holidays close.
     *
     * @return the options
     */
    public static BusinessDayOptions defaults() {
        return DEFAULTS;
    }

    /**
     * A copy that also closes the holidays of {@code uf}.
     *
     * @param uf the state, e.g. {@code "SP"}, or {@code null} for none
     * @return the new options
     */
    public BusinessDayOptions withUf(String uf) {
        return new BusinessDayOptions(uf, optional);
    }

    /**
     * A copy that closes the federal optional days off, or not.
     *
     * @param optional whether the optional days off close
     * @return the new options
     */
    public BusinessDayOptions withOptional(boolean optional) {
        return new BusinessDayOptions(uf, optional);
    }
}
