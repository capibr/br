package io.github.capibr.rg;

/**
 * How to read an identity number: the options object of TypeScript, the named arguments of PHP and
 * the keyword arguments of Python. Start with {@link #defaults()} and change a field with the
 * {@code with} methods, each of which returns a new record.
 *
 * @param uf the issuing state (UF abbreviation, any case, ASCII whitespace allowed), echoed back in
 *     {@code meta().uf()}; a value that names no state makes the number {@code unknown_uf}; {@code
 *     null} for none
 * @param cin read the number as a Carteira de Identidade Nacional, whose number is the CPF (Decreto
 *     10.977/2022, art. 3): validated with the CPF check digits
 */
public record RgOptions(String uf, boolean cin) {
    private static final RgOptions DEFAULTS = new RgOptions(null, false);

    /**
     * An RG of no given state.
     *
     * @return the options
     */
    public static RgOptions defaults() {
        return DEFAULTS;
    }

    /**
     * A copy with the issuing state.
     *
     * @param uf the state, e.g. {@code "SP"}, or {@code null} for none
     * @return the new options
     */
    public RgOptions withUf(String uf) {
        return new RgOptions(uf, cin);
    }

    /**
     * A copy that reads the number as a CIN, or as an RG.
     *
     * @param cin whether the number is a CIN
     * @return the new options
     */
    public RgOptions withCin(boolean cin) {
        return new RgOptions(uf, cin);
    }
}
