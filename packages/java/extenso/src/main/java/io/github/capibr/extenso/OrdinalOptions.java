package io.github.capibr.extenso;

/**
 * Options of {@link Extenso#ordinal(long, OrdinalOptions)}: the options object of TypeScript, the
 * named arguments of PHP and the keyword arguments of Python. Start with {@link #defaults()} and
 * change the field with {@link #withFeminino(boolean)}, which returns a new record.
 *
 * @param feminino feminine forms: primeira, vigésima primeira
 */
public record OrdinalOptions(boolean feminino) {
    private static final OrdinalOptions DEFAULTS = new OrdinalOptions(false);

    /**
     * Masculine forms.
     *
     * @return the options
     */
    public static OrdinalOptions defaults() {
        return DEFAULTS;
    }

    /**
     * A copy with the feminine forms, or without them.
     *
     * @param feminino whether to write primeira, segunda and so on
     * @return the new options
     */
    public OrdinalOptions withFeminino(boolean feminino) {
        return new OrdinalOptions(feminino);
    }
}
