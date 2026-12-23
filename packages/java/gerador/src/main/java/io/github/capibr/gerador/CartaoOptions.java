package io.github.capibr.gerador;

import io.github.capibr.cartao.CardBrand;
import java.time.LocalDate;

/**
 * Options of {@link Gerador#cartao(CartaoOptions)}: the options object of TypeScript, the named
 * arguments of PHP and the keyword arguments of Python. Start with {@link #defaults()} and change a
 * field with the {@code with} methods, each of which returns a new record; the values are checked
 * when {@code Gerador.cartao()} runs.
 *
 * @param seed the seed: same seed, same data, in every language; any integer within ±(2^53 - 1), or
 *     {@code null} for new data on each call
 * @param formatted whether documents with a mask come masked (CPF, CNPJ, CEP, phones and others)
 * @param referenceDate the day dates and ages are counted from, as {@code YYYY-MM-DD} (year 1900
 *     on), or {@code null} for today (UTC); give it with a seed for data that does not change over
 *     time
 * @param brand the card brand, or {@code null} for Visa
 */
public record CartaoOptions(Long seed, boolean formatted, String referenceDate, CardBrand brand) {
    private static final CartaoOptions DEFAULTS = new CartaoOptions(null, false, null, null);

    /**
     * No seed, unmasked, today, and the defaults of each field.
     *
     * @return the options
     */
    public static CartaoOptions defaults() {
        return DEFAULTS;
    }

    /**
     * A copy with another {@code seed}.
     *
     * @param seed the seed, or {@code null} for new data on each call
     * @return the new options
     */
    public CartaoOptions withSeed(Long seed) {
        return new CartaoOptions(seed, formatted, referenceDate, brand);
    }

    /**
     * A copy with the seed.
     *
     * @param seed the seed
     * @return the new options
     */
    public CartaoOptions withSeed(long seed) {
        return withSeed(Long.valueOf(seed));
    }

    /**
     * A copy with another {@code formatted}.
     *
     * @param formatted whether to mask the documents
     * @return the new options
     */
    public CartaoOptions withFormatted(boolean formatted) {
        return new CartaoOptions(seed, formatted, referenceDate, brand);
    }

    /**
     * A copy with another {@code referenceDate}.
     *
     * @param referenceDate the date as {@code YYYY-MM-DD}, or {@code null} for today (UTC)
     * @return the new options
     */
    public CartaoOptions withReferenceDate(String referenceDate) {
        return new CartaoOptions(seed, formatted, referenceDate, brand);
    }

    /**
     * A copy whose reference date is {@code referenceDate}.
     *
     * @param referenceDate the date, from 1900 on
     * @return the new options
     */
    public CartaoOptions withReferenceDate(LocalDate referenceDate) {
        return withReferenceDate(referenceDate.toString());
    }

    /**
     * A copy with another {@code brand}.
     *
     * @param brand the brand, or {@code null} for Visa
     * @return the new options
     */
    public CartaoOptions withBrand(CardBrand brand) {
        return new CartaoOptions(seed, formatted, referenceDate, brand);
    }
}
