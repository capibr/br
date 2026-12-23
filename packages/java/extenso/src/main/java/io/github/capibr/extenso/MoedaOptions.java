package io.github.capibr.extenso;

/**
 * Options of {@link Extenso#moeda(long, MoedaOptions)}: the options object of TypeScript, the named
 * arguments of PHP and the keyword arguments of Python. Start with {@link #defaults()} and change
 * the field with {@link #withQuatorze(boolean)}, which returns a new record.
 *
 * @param quatorze writes 14 as "quatorze" instead of "catorze" (both are correct)
 */
public record MoedaOptions(boolean quatorze) {
    private static final MoedaOptions DEFAULTS = new MoedaOptions(false);

    /**
     * "catorze".
     *
     * @return the options
     */
    public static MoedaOptions defaults() {
        return DEFAULTS;
    }

    /**
     * A copy that writes 14 as "quatorze", or as "catorze".
     *
     * @param quatorze whether to write "quatorze"
     * @return the new options
     */
    public MoedaOptions withQuatorze(boolean quatorze) {
        return new MoedaOptions(quatorze);
    }
}
