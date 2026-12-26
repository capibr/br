package io.github.capibr.numbertowords;

/**
 * Opções de {@link NumberToWords#currency(long, CurrencyOptions)}: o objeto de opções de
 * TypeScript, os argumentos nomeados de PHP e os argumentos nomeados de Python. Comece com {@link
 * #defaults()} e mude o campo com {@link #withAlternateFourteen(boolean)}, que devolve um novo
 * record.
 *
 * @param alternateFourteen escreve 14 como "quatorze" em vez de "catorze" (as duas formas são
 *     corretas)
 */
public record CurrencyOptions(boolean alternateFourteen) {
    private static final CurrencyOptions DEFAULTS = new CurrencyOptions(false);

    /**
     * "catorze".
     *
     * @return as opções
     */
    public static CurrencyOptions defaults() {
        return DEFAULTS;
    }

    /**
     * Uma cópia que escreve 14 como "quatorze", ou como "catorze".
     *
     * @param alternateFourteen se escreve "quatorze"
     * @return as novas opções
     */
    public CurrencyOptions withAlternateFourteen(boolean alternateFourteen) {
        return new CurrencyOptions(alternateFourteen);
    }
}
