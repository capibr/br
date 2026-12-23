package io.github.capibr.gerador;

import java.time.LocalDate;

/**
 * Options of {@link Gerador#pessoa(PessoaOptions)}: the options object of TypeScript, the named
 * arguments of PHP and the keyword arguments of Python. Start with {@link #defaults()} and change a
 * field with the {@code with} methods, each of which returns a new record; the values are checked
 * when {@code Gerador.pessoa()} runs.
 *
 * @param seed the seed: same seed, same data, in every language; any integer within ±(2^53 - 1), or
 *     {@code null} for new data on each call
 * @param formatted whether documents with a mask come masked (CPF, CNPJ, CEP, phones and others)
 * @param referenceDate the day dates and ages are counted from, as {@code YYYY-MM-DD} (year 1900
 *     on), or {@code null} for today (UTC); give it with a seed for data that does not change over
 *     time
 * @param uf the state of residence (UF, any case of the ASCII letters), or {@code null} to draw one
 * @param sex the sex, or {@code null} to draw one
 * @param minAge the youngest age, 18 to 100 (18 by default)
 * @param maxAge the oldest age, 18 to 100 and not below {@code minAge} (80 by default)
 * @param pix the kind of PIX key to add, built from the person's own data, or {@code null} for none
 */
public record PessoaOptions(
        Long seed,
        boolean formatted,
        String referenceDate,
        String uf,
        Sex sex,
        int minAge,
        int maxAge,
        PessoaPixType pix) {
    private static final PessoaOptions DEFAULTS =
            new PessoaOptions(null, false, null, null, null, 18, 80, null);

    /**
     * No seed, unmasked, today, and the defaults of each field.
     *
     * @return the options
     */
    public static PessoaOptions defaults() {
        return DEFAULTS;
    }

    /**
     * A copy with another {@code seed}.
     *
     * @param seed the seed, or {@code null} for new data on each call
     * @return the new options
     */
    public PessoaOptions withSeed(Long seed) {
        return new PessoaOptions(seed, formatted, referenceDate, uf, sex, minAge, maxAge, pix);
    }

    /**
     * A copy with the seed.
     *
     * @param seed the seed
     * @return the new options
     */
    public PessoaOptions withSeed(long seed) {
        return withSeed(Long.valueOf(seed));
    }

    /**
     * A copy with another {@code formatted}.
     *
     * @param formatted whether to mask the documents
     * @return the new options
     */
    public PessoaOptions withFormatted(boolean formatted) {
        return new PessoaOptions(seed, formatted, referenceDate, uf, sex, minAge, maxAge, pix);
    }

    /**
     * A copy with another {@code referenceDate}.
     *
     * @param referenceDate the date as {@code YYYY-MM-DD}, or {@code null} for today (UTC)
     * @return the new options
     */
    public PessoaOptions withReferenceDate(String referenceDate) {
        return new PessoaOptions(seed, formatted, referenceDate, uf, sex, minAge, maxAge, pix);
    }

    /**
     * A copy whose reference date is {@code referenceDate}.
     *
     * @param referenceDate the date, from 1900 on
     * @return the new options
     */
    public PessoaOptions withReferenceDate(LocalDate referenceDate) {
        return withReferenceDate(referenceDate.toString());
    }

    /**
     * A copy with another {@code uf}.
     *
     * @param uf the state, or {@code null} to draw one
     * @return the new options
     */
    public PessoaOptions withUf(String uf) {
        return new PessoaOptions(seed, formatted, referenceDate, uf, sex, minAge, maxAge, pix);
    }

    /**
     * A copy with another {@code sex}.
     *
     * @param sex the sex, or {@code null} to draw one
     * @return the new options
     */
    public PessoaOptions withSex(Sex sex) {
        return new PessoaOptions(seed, formatted, referenceDate, uf, sex, minAge, maxAge, pix);
    }

    /**
     * A copy with another {@code minAge}.
     *
     * @param minAge the youngest age
     * @return the new options
     */
    public PessoaOptions withMinAge(int minAge) {
        return new PessoaOptions(seed, formatted, referenceDate, uf, sex, minAge, maxAge, pix);
    }

    /**
     * A copy with another {@code maxAge}.
     *
     * @param maxAge the oldest age
     * @return the new options
     */
    public PessoaOptions withMaxAge(int maxAge) {
        return new PessoaOptions(seed, formatted, referenceDate, uf, sex, minAge, maxAge, pix);
    }

    /**
     * A copy with another {@code pix}.
     *
     * @param pix the kind of key, or {@code null} for none
     * @return the new options
     */
    public PessoaOptions withPix(PessoaPixType pix) {
        return new PessoaOptions(seed, formatted, referenceDate, uf, sex, minAge, maxAge, pix);
    }
}
