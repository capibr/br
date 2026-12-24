package io.github.capibr.fakedata;

import java.time.LocalDate;

/**
 * Opções de {@link Gerador#pessoa(PessoaOptions)}: o objeto de opções de TypeScript, os argumentos
 * nomeados de PHP e os argumentos nomeados de Python. Comece com {@link #defaults()} e mude um
 * campo com os métodos {@code with}, cada um devolvendo um novo record; os valores são conferidos
 * quando {@code Gerador.pessoa()} roda.
 *
 * @param seed a semente: mesma semente, mesmos dados, em toda linguagem; qualquer inteiro dentro de
 *     ±(2^53 - 1), ou {@code null} para dados novos a cada chamada
 * @param formatted se os documentos com máscara vêm com ela (CPF, PIS, CNS, CEP e telefones)
 * @param referenceDate o dia a partir do qual as datas e as idades são contadas, como {@code
 *     YYYY-MM-DD} (do ano 1900 em diante), ou {@code null} para hoje (UTC); informe-o junto com uma
 *     semente para dados que não mudam com o tempo
 * @param uf o estado de residência (UF, com as letras ASCII em maiúsculas ou minúsculas), ou {@code
 *     null} para sortear um
 * @param sex o sexo, ou {@code null} para sortear um
 * @param minAge a menor idade, de 18 a 100 (18 por padrão)
 * @param maxAge a maior idade, de 18 a 100 e não menor que {@code minAge} (80 por padrão)
 * @param pix o tipo de chave PIX a acrescentar, montada com os próprios dados da pessoa, ou {@code
 *     null} para nenhuma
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
     * Sem semente, sem máscara, hoje e o padrão de cada campo.
     *
     * @return as opções
     */
    public static PessoaOptions defaults() {
        return DEFAULTS;
    }

    /**
     * Uma cópia com outra {@code seed}.
     *
     * @param seed a semente, ou {@code null} para dados novos a cada chamada
     * @return as novas opções
     */
    public PessoaOptions withSeed(Long seed) {
        return new PessoaOptions(seed, formatted, referenceDate, uf, sex, minAge, maxAge, pix);
    }

    /**
     * Uma cópia com a semente.
     *
     * @param seed a semente
     * @return as novas opções
     */
    public PessoaOptions withSeed(long seed) {
        return withSeed(Long.valueOf(seed));
    }

    /**
     * Uma cópia com outro {@code formatted}.
     *
     * @param formatted se aplica a máscara aos documentos
     * @return as novas opções
     */
    public PessoaOptions withFormatted(boolean formatted) {
        return new PessoaOptions(seed, formatted, referenceDate, uf, sex, minAge, maxAge, pix);
    }

    /**
     * Uma cópia com outra {@code referenceDate}.
     *
     * @param referenceDate a data como {@code YYYY-MM-DD}, ou {@code null} para hoje (UTC)
     * @return as novas opções
     */
    public PessoaOptions withReferenceDate(String referenceDate) {
        return new PessoaOptions(seed, formatted, referenceDate, uf, sex, minAge, maxAge, pix);
    }

    /**
     * Uma cópia cuja data de referência é {@code referenceDate}.
     *
     * @param referenceDate a data, do ano 1900 em diante
     * @return as novas opções
     */
    public PessoaOptions withReferenceDate(LocalDate referenceDate) {
        return withReferenceDate(referenceDate.toString());
    }

    /**
     * Uma cópia com outro {@code uf}.
     *
     * @param uf o estado, ou {@code null} para sortear um
     * @return as novas opções
     */
    public PessoaOptions withUf(String uf) {
        return new PessoaOptions(seed, formatted, referenceDate, uf, sex, minAge, maxAge, pix);
    }

    /**
     * Uma cópia com outro {@code sex}.
     *
     * @param sex o sexo, ou {@code null} para sortear um
     * @return as novas opções
     */
    public PessoaOptions withSex(Sex sex) {
        return new PessoaOptions(seed, formatted, referenceDate, uf, sex, minAge, maxAge, pix);
    }

    /**
     * Uma cópia com outra {@code minAge}.
     *
     * @param minAge a menor idade
     * @return as novas opções
     */
    public PessoaOptions withMinAge(int minAge) {
        return new PessoaOptions(seed, formatted, referenceDate, uf, sex, minAge, maxAge, pix);
    }

    /**
     * Uma cópia com outra {@code maxAge}.
     *
     * @param maxAge a maior idade
     * @return as novas opções
     */
    public PessoaOptions withMaxAge(int maxAge) {
        return new PessoaOptions(seed, formatted, referenceDate, uf, sex, minAge, maxAge, pix);
    }

    /**
     * Uma cópia com outro {@code pix}.
     *
     * @param pix o tipo de chave, ou {@code null} para nenhuma
     * @return as novas opções
     */
    public PessoaOptions withPix(PessoaPixType pix) {
        return new PessoaOptions(seed, formatted, referenceDate, uf, sex, minAge, maxAge, pix);
    }
}
