package io.github.capibr.fakedata;

import io.github.capibr.paymentcard.CardBrand;
import java.time.LocalDate;

/**
 * Opções de {@link Gerador#cartao(CartaoOptions)}: o objeto de opções de TypeScript, os argumentos
 * nomeados de PHP e os argumentos nomeados de Python. Comece com {@link #defaults()} e mude um
 * campo com os métodos {@code with}, cada um devolvendo um novo record; os valores são conferidos
 * quando {@code Gerador.cartao()} roda.
 *
 * @param seed a semente: mesma semente, mesmos dados, em toda linguagem; qualquer inteiro dentro de
 *     ±(2^53 - 1), ou {@code null} para dados novos a cada chamada
 * @param formatted se o número do cartão vem agrupado como impresso no cartão
 * @param referenceDate o dia a partir do qual as datas (a validade) são contadas, como {@code
 *     YYYY-MM-DD} (do ano 1900 em diante), ou {@code null} para hoje (UTC); informe-o junto com uma
 *     semente para dados que não mudam com o tempo
 * @param brand a bandeira do cartão, ou {@code null} para Visa
 */
public record CartaoOptions(Long seed, boolean formatted, String referenceDate, CardBrand brand) {
    private static final CartaoOptions DEFAULTS = new CartaoOptions(null, false, null, null);

    /**
     * Sem semente, sem máscara, hoje e o padrão de cada campo.
     *
     * @return as opções
     */
    public static CartaoOptions defaults() {
        return DEFAULTS;
    }

    /**
     * Uma cópia com outra {@code seed}.
     *
     * @param seed a semente, ou {@code null} para dados novos a cada chamada
     * @return as novas opções
     */
    public CartaoOptions withSeed(Long seed) {
        return new CartaoOptions(seed, formatted, referenceDate, brand);
    }

    /**
     * Uma cópia com a semente.
     *
     * @param seed a semente
     * @return as novas opções
     */
    public CartaoOptions withSeed(long seed) {
        return withSeed(Long.valueOf(seed));
    }

    /**
     * Uma cópia com outro {@code formatted}.
     *
     * @param formatted se agrupa o número do cartão
     * @return as novas opções
     */
    public CartaoOptions withFormatted(boolean formatted) {
        return new CartaoOptions(seed, formatted, referenceDate, brand);
    }

    /**
     * Uma cópia com outra {@code referenceDate}.
     *
     * @param referenceDate a data como {@code YYYY-MM-DD}, ou {@code null} para hoje (UTC)
     * @return as novas opções
     */
    public CartaoOptions withReferenceDate(String referenceDate) {
        return new CartaoOptions(seed, formatted, referenceDate, brand);
    }

    /**
     * Uma cópia cuja data de referência é {@code referenceDate}.
     *
     * @param referenceDate a data, do ano 1900 em diante
     * @return as novas opções
     */
    public CartaoOptions withReferenceDate(LocalDate referenceDate) {
        return withReferenceDate(referenceDate.toString());
    }

    /**
     * Uma cópia com outra {@code brand}.
     *
     * @param brand a bandeira, ou {@code null} para Visa
     * @return as novas opções
     */
    public CartaoOptions withBrand(CardBrand brand) {
        return new CartaoOptions(seed, formatted, referenceDate, brand);
    }
}
