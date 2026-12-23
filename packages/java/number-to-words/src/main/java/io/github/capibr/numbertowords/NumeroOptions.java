package io.github.capibr.numbertowords;

/**
 * Opções de {@link Extenso#numero(long, NumeroOptions)}: o objeto de opções de TypeScript, os
 * argumentos nomeados de PHP e os argumentos nomeados de Python. Comece com {@link #defaults()} e
 * mude um campo com os métodos {@code with}, cada um devolvendo um novo record.
 *
 * @param feminino formas femininas (uma, duas, duzentas) até o milhar; os milhões ficam no
 *     masculino
 * @param quatorze escreve 14 como "quatorze" em vez de "catorze" (as duas formas são corretas)
 */
public record NumeroOptions(boolean feminino, boolean quatorze) {
    private static final NumeroOptions DEFAULTS = new NumeroOptions(false, false);

    /**
     * Formas masculinas e "catorze".
     *
     * @return as opções
     */
    public static NumeroOptions defaults() {
        return DEFAULTS;
    }

    /**
     * Uma cópia com as formas femininas, ou sem elas.
     *
     * @param feminino se escreve uma, duas, duzentas e assim por diante
     * @return as novas opções
     */
    public NumeroOptions withFeminino(boolean feminino) {
        return new NumeroOptions(feminino, quatorze);
    }

    /**
     * Uma cópia que escreve 14 como "quatorze", ou como "catorze".
     *
     * @param quatorze se escreve "quatorze"
     * @return as novas opções
     */
    public NumeroOptions withQuatorze(boolean quatorze) {
        return new NumeroOptions(feminino, quatorze);
    }
}
