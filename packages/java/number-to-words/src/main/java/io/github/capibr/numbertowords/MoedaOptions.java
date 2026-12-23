package io.github.capibr.numbertowords;

/**
 * Opções de {@link Extenso#moeda(long, MoedaOptions)}: o objeto de opções de TypeScript, os
 * argumentos nomeados de PHP e os argumentos nomeados de Python. Comece com {@link #defaults()} e
 * mude o campo com {@link #withQuatorze(boolean)}, que devolve um novo record.
 *
 * @param quatorze escreve 14 como "quatorze" em vez de "catorze" (as duas formas são corretas)
 */
public record MoedaOptions(boolean quatorze) {
    private static final MoedaOptions DEFAULTS = new MoedaOptions(false);

    /**
     * "catorze".
     *
     * @return as opções
     */
    public static MoedaOptions defaults() {
        return DEFAULTS;
    }

    /**
     * Uma cópia que escreve 14 como "quatorze", ou como "catorze".
     *
     * @param quatorze se escreve "quatorze"
     * @return as novas opções
     */
    public MoedaOptions withQuatorze(boolean quatorze) {
        return new MoedaOptions(quatorze);
    }
}
