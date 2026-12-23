package io.github.capibr.gerador;

import java.time.LocalDate;

/**
 * Options of {@link Gerador#veiculo(VeiculoOptions)}: the options object of TypeScript, the named
 * arguments of PHP and the keyword arguments of Python. Start with {@link #defaults()} and change a
 * field with the {@code with} methods, each of which returns a new record; the values are checked
 * when {@code Gerador.veiculo()} runs.
 *
 * @param seed the seed: same seed, same data, in every language; any integer within ±(2^53 - 1), or
 *     {@code null} for new data on each call
 * @param formatted whether documents with a mask come masked (CPF, CNPJ, CEP, phones and others)
 * @param referenceDate the day dates and ages are counted from, as {@code YYYY-MM-DD} (year 1900
 *     on), or {@code null} for today (UTC); give it with a seed for data that does not change over
 *     time
 * @param oldPlate whether the plate uses the old layout (ABC1234) instead of Mercosul (ABC1D23)
 */
public record VeiculoOptions(Long seed, boolean formatted, String referenceDate, boolean oldPlate) {
    private static final VeiculoOptions DEFAULTS = new VeiculoOptions(null, false, null, false);

    /**
     * No seed, unmasked, today, and the defaults of each field.
     *
     * @return the options
     */
    public static VeiculoOptions defaults() {
        return DEFAULTS;
    }

    /**
     * A copy with another {@code seed}.
     *
     * @param seed the seed, or {@code null} for new data on each call
     * @return the new options
     */
    public VeiculoOptions withSeed(Long seed) {
        return new VeiculoOptions(seed, formatted, referenceDate, oldPlate);
    }

    /**
     * A copy with the seed.
     *
     * @param seed the seed
     * @return the new options
     */
    public VeiculoOptions withSeed(long seed) {
        return withSeed(Long.valueOf(seed));
    }

    /**
     * A copy with another {@code formatted}.
     *
     * @param formatted whether to mask the documents
     * @return the new options
     */
    public VeiculoOptions withFormatted(boolean formatted) {
        return new VeiculoOptions(seed, formatted, referenceDate, oldPlate);
    }

    /**
     * A copy with another {@code referenceDate}.
     *
     * @param referenceDate the date as {@code YYYY-MM-DD}, or {@code null} for today (UTC)
     * @return the new options
     */
    public VeiculoOptions withReferenceDate(String referenceDate) {
        return new VeiculoOptions(seed, formatted, referenceDate, oldPlate);
    }

    /**
     * A copy whose reference date is {@code referenceDate}.
     *
     * @param referenceDate the date, from 1900 on
     * @return the new options
     */
    public VeiculoOptions withReferenceDate(LocalDate referenceDate) {
        return withReferenceDate(referenceDate.toString());
    }

    /**
     * A copy with another {@code oldPlate}.
     *
     * @param oldPlate whether to use the old layout
     * @return the new options
     */
    public VeiculoOptions withOldPlate(boolean oldPlate) {
        return new VeiculoOptions(seed, formatted, referenceDate, oldPlate);
    }
}
