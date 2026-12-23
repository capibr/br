package io.github.capibr.extenso;

/**
 * Options of {@link Extenso#numero(long, NumeroOptions)}: the options object of TypeScript, the
 * named arguments of PHP and the keyword arguments of Python. Start with {@link #defaults()} and
 * change a field with the {@code with} methods, each of which returns a new record.
 *
 * @param feminino feminine forms (uma, duas, duzentas) up to the thousands; millions stay masculine
 * @param quatorze writes 14 as "quatorze" instead of "catorze" (both are correct)
 */
public record NumeroOptions(boolean feminino, boolean quatorze) {
    private static final NumeroOptions DEFAULTS = new NumeroOptions(false, false);

    /**
     * Masculine forms and "catorze".
     *
     * @return the options
     */
    public static NumeroOptions defaults() {
        return DEFAULTS;
    }

    /**
     * A copy with the feminine forms, or without them.
     *
     * @param feminino whether to write uma, duas, duzentas and so on
     * @return the new options
     */
    public NumeroOptions withFeminino(boolean feminino) {
        return new NumeroOptions(feminino, quatorze);
    }

    /**
     * A copy that writes 14 as "quatorze", or as "catorze".
     *
     * @param quatorze whether to write "quatorze"
     * @return the new options
     */
    public NumeroOptions withQuatorze(boolean quatorze) {
        return new NumeroOptions(feminino, quatorze);
    }
}
