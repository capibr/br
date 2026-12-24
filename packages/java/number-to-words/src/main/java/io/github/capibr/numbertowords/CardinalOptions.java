package io.github.capibr.numbertowords;

/**
 * Opções de {@link NumberToWords#cardinal(long, CardinalOptions)}: o objeto de opções de
 * TypeScript, os argumentos nomeados de PHP e os argumentos nomeados de Python. Comece com {@link
 * #defaults()} e mude um campo com os métodos {@code with}, cada um devolvendo um novo record.
 *
 * @param feminine formas femininas (uma, duas, duzentas) até o milhar; os milhões ficam no
 *     masculino
 * @param alternateFourteen escreve 14 como "quatorze" em vez de "catorze" (as duas formas são
 *     corretas)
 */
public record CardinalOptions(boolean feminine, boolean alternateFourteen) {
    private static final CardinalOptions DEFAULTS = new CardinalOptions(false, false);

    /**
     * Formas masculinas e "catorze".
     *
     * @return as opções
     */
    public static CardinalOptions defaults() {
        return DEFAULTS;
    }

    /**
     * Uma cópia com as formas femininas, ou sem elas.
     *
     * @param feminine se escreve uma, duas, duzentas e assim por diante
     * @return as novas opções
     */
    public CardinalOptions withFeminine(boolean feminine) {
        return new CardinalOptions(feminine, alternateFourteen);
    }

    /**
     * Uma cópia que escreve 14 como "quatorze", ou como "catorze".
     *
     * @param alternateFourteen se escreve "quatorze"
     * @return as novas opções
     */
    public CardinalOptions withAlternateFourteen(boolean alternateFourteen) {
        return new CardinalOptions(feminine, alternateFourteen);
    }
}
