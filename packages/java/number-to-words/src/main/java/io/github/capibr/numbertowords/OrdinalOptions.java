package io.github.capibr.numbertowords;

/**
 * Opções de {@link Extenso#ordinal(long, OrdinalOptions)}: o objeto de opções de TypeScript, os
 * argumentos nomeados de PHP e os argumentos nomeados de Python. Comece com {@link #defaults()} e
 * mude o campo com {@link #withFeminino(boolean)}, que devolve um novo record.
 *
 * @param feminino formas femininas: primeira, vigésima primeira
 */
public record OrdinalOptions(boolean feminino) {
    private static final OrdinalOptions DEFAULTS = new OrdinalOptions(false);

    /**
     * Formas masculinas.
     *
     * @return as opções
     */
    public static OrdinalOptions defaults() {
        return DEFAULTS;
    }

    /**
     * Uma cópia com as formas femininas, ou sem elas.
     *
     * @param feminino se escreve primeira, segunda e assim por diante
     * @return as novas opções
     */
    public OrdinalOptions withFeminino(boolean feminino) {
        return new OrdinalOptions(feminino);
    }
}
