package io.github.capibr.numbertowords;

/**
 * Opções de {@link NumberToWords#ordinal(long, OrdinalOptions)}: o objeto de opções de TypeScript,
 * os argumentos nomeados de PHP e os argumentos nomeados de Python. Comece com {@link #defaults()}
 * e mude o campo com {@link #withFeminine(boolean)}, que devolve um novo record.
 *
 * @param feminine formas femininas: primeira, vigésima primeira
 */
public record OrdinalOptions(boolean feminine) {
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
     * @param feminine se escreve primeira, segunda e assim por diante
     * @return as novas opções
     */
    public OrdinalOptions withFeminine(boolean feminine) {
        return new OrdinalOptions(feminine);
    }
}
