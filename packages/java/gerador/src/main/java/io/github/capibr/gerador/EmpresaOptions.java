package io.github.capibr.gerador;

import java.time.LocalDate;

/**
 * Options of {@link Gerador#empresa(EmpresaOptions)}: the options object of TypeScript, the named
 * arguments of PHP and the keyword arguments of Python. Start with {@link #defaults()} and change a
 * field with the {@code with} methods, each of which returns a new record; the values are checked
 * when {@code Gerador.empresa()} runs.
 *
 * @param seed the seed: same seed, same data, in every language; any integer within ±(2^53 - 1), or
 *     {@code null} for new data on each call
 * @param formatted whether documents with a mask come masked (CPF, CNPJ, CEP, phones and others)
 * @param referenceDate the day dates and ages are counted from, as {@code YYYY-MM-DD} (year 1900
 *     on), or {@code null} for today (UTC); give it with a seed for data that does not change over
 *     time
 * @param uf the state of the head office (UF, any case of the ASCII letters), or {@code null} to
 *     draw one
 * @param alphanumeric whether the CNPJ is alphanumeric (the format the Receita Federal issues from
 *     2026)
 */
public record EmpresaOptions(
        Long seed, boolean formatted, String referenceDate, String uf, boolean alphanumeric) {
    private static final EmpresaOptions DEFAULTS =
            new EmpresaOptions(null, false, null, null, false);

    /**
     * No seed, unmasked, today, and the defaults of each field.
     *
     * @return the options
     */
    public static EmpresaOptions defaults() {
        return DEFAULTS;
    }

    /**
     * A copy with another {@code seed}.
     *
     * @param seed the seed, or {@code null} for new data on each call
     * @return the new options
     */
    public EmpresaOptions withSeed(Long seed) {
        return new EmpresaOptions(seed, formatted, referenceDate, uf, alphanumeric);
    }

    /**
     * A copy with the seed.
     *
     * @param seed the seed
     * @return the new options
     */
    public EmpresaOptions withSeed(long seed) {
        return withSeed(Long.valueOf(seed));
    }

    /**
     * A copy with another {@code formatted}.
     *
     * @param formatted whether to mask the documents
     * @return the new options
     */
    public EmpresaOptions withFormatted(boolean formatted) {
        return new EmpresaOptions(seed, formatted, referenceDate, uf, alphanumeric);
    }

    /**
     * A copy with another {@code referenceDate}.
     *
     * @param referenceDate the date as {@code YYYY-MM-DD}, or {@code null} for today (UTC)
     * @return the new options
     */
    public EmpresaOptions withReferenceDate(String referenceDate) {
        return new EmpresaOptions(seed, formatted, referenceDate, uf, alphanumeric);
    }

    /**
     * A copy whose reference date is {@code referenceDate}.
     *
     * @param referenceDate the date, from 1900 on
     * @return the new options
     */
    public EmpresaOptions withReferenceDate(LocalDate referenceDate) {
        return withReferenceDate(referenceDate.toString());
    }

    /**
     * A copy with another {@code uf}.
     *
     * @param uf the state, or {@code null} to draw one
     * @return the new options
     */
    public EmpresaOptions withUf(String uf) {
        return new EmpresaOptions(seed, formatted, referenceDate, uf, alphanumeric);
    }

    /**
     * A copy with another {@code alphanumeric}.
     *
     * @param alphanumeric whether the CNPJ is alphanumeric
     * @return the new options
     */
    public EmpresaOptions withAlphanumeric(boolean alphanumeric) {
        return new EmpresaOptions(seed, formatted, referenceDate, uf, alphanumeric);
    }
}
