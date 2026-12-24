package io.github.capibr.fakedata;

import java.time.LocalDate;

/**
 * Opções de {@link FakeData#company(CompanyOptions)}: o objeto de opções de TypeScript, os
 * argumentos nomeados de PHP e os argumentos nomeados de Python. Comece com {@link #defaults()} e
 * mude um campo com os métodos {@code with}, cada um devolvendo um novo record; os valores são
 * conferidos quando {@code FakeData.company()} roda.
 *
 * @param seed a semente: mesma semente, mesmos dados, em toda linguagem; qualquer inteiro dentro de
 *     ±(2^53 - 1), ou {@code null} para dados novos a cada chamada
 * @param formatted se os documentos com máscara vêm com ela (CNPJ, CEP e telefone)
 * @param referenceDate o dia a partir do qual as datas (a data de abertura) são contadas, como
 *     {@code YYYY-MM-DD} (do ano 1900 em diante), ou {@code null} para hoje (UTC); informe-o junto
 *     com uma semente para dados que não mudam com o tempo
 * @param uf o estado da sede (sigla da UF com as letras ASCII em maiúsculas ou minúsculas, com os
 *     caracteres do trim() de PHP permitidos nas pontas), ou {@code null} para sortear um
 * @param alphanumeric se o CNPJ é alfanumérico (o formato que a Receita Federal emite a partir de
 *     2026)
 */
public record CompanyOptions(
        Long seed, boolean formatted, String referenceDate, String uf, boolean alphanumeric) {
    private static final CompanyOptions DEFAULTS =
            new CompanyOptions(null, false, null, null, false);

    /**
     * Sem semente, sem máscara, hoje e o padrão de cada campo.
     *
     * @return as opções
     */
    public static CompanyOptions defaults() {
        return DEFAULTS;
    }

    /**
     * Uma cópia com outra {@code seed}.
     *
     * @param seed a semente, ou {@code null} para dados novos a cada chamada
     * @return as novas opções
     */
    public CompanyOptions withSeed(Long seed) {
        return new CompanyOptions(seed, formatted, referenceDate, uf, alphanumeric);
    }

    /**
     * Uma cópia com a semente.
     *
     * @param seed a semente
     * @return as novas opções
     */
    public CompanyOptions withSeed(long seed) {
        return withSeed(Long.valueOf(seed));
    }

    /**
     * Uma cópia com outro {@code formatted}.
     *
     * @param formatted se aplica a máscara aos documentos
     * @return as novas opções
     */
    public CompanyOptions withFormatted(boolean formatted) {
        return new CompanyOptions(seed, formatted, referenceDate, uf, alphanumeric);
    }

    /**
     * Uma cópia com outra {@code referenceDate}.
     *
     * @param referenceDate a data como {@code YYYY-MM-DD}, ou {@code null} para hoje (UTC)
     * @return as novas opções
     */
    public CompanyOptions withReferenceDate(String referenceDate) {
        return new CompanyOptions(seed, formatted, referenceDate, uf, alphanumeric);
    }

    /**
     * Uma cópia cuja data de referência é {@code referenceDate}.
     *
     * @param referenceDate a data, do ano 1900 em diante
     * @return as novas opções
     */
    public CompanyOptions withReferenceDate(LocalDate referenceDate) {
        return withReferenceDate(referenceDate.toString());
    }

    /**
     * Uma cópia com outro {@code uf}.
     *
     * @param uf o estado, ou {@code null} para sortear um
     * @return as novas opções
     */
    public CompanyOptions withUf(String uf) {
        return new CompanyOptions(seed, formatted, referenceDate, uf, alphanumeric);
    }

    /**
     * Uma cópia com outro {@code alphanumeric}.
     *
     * @param alphanumeric se o CNPJ é alfanumérico
     * @return as novas opções
     */
    public CompanyOptions withAlphanumeric(boolean alphanumeric) {
        return new CompanyOptions(seed, formatted, referenceDate, uf, alphanumeric);
    }
}
