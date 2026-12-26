package io.github.capibr.fakedata;

import java.time.LocalDate;

/**
 * Opções de {@link FakeData#vehicle(VehicleOptions)}: o objeto de opções de TypeScript, os
 * argumentos nomeados de PHP e os argumentos nomeados de Python. Comece com {@link #defaults()} e
 * mude um campo com os métodos {@code with}, cada um devolvendo um novo record; os valores são
 * conferidos quando {@code FakeData.vehicle()} roda.
 *
 * @param seed a semente: mesma semente, mesmos dados, em toda linguagem; qualquer inteiro dentro de
 *     ±(2^53 - 1), ou {@code null} para dados novos a cada chamada
 * @param formatted se a placa antiga vem com o seu hífen (ABC-1234); a placa Mercosul não tem
 *     separador
 * @param referenceDate o dia a partir do qual as datas (o ano do modelo) são contadas, como {@code
 *     YYYY-MM-DD} (do ano 1900 em diante), ou {@code null} para hoje (UTC); informe-o junto com uma
 *     semente para dados que não mudam com o tempo
 * @param oldPlate se a placa usa o layout antigo (ABC1234) em vez do Mercosul (ABC1D23)
 */
public record VehicleOptions(Long seed, boolean formatted, String referenceDate, boolean oldPlate) {
    private static final VehicleOptions DEFAULTS = new VehicleOptions(null, false, null, false);

    /**
     * Sem semente, sem máscara, hoje e o padrão de cada campo.
     *
     * @return as opções
     */
    public static VehicleOptions defaults() {
        return DEFAULTS;
    }

    /**
     * Uma cópia com outra {@code seed}.
     *
     * @param seed a semente, ou {@code null} para dados novos a cada chamada
     * @return as novas opções
     */
    public VehicleOptions withSeed(Long seed) {
        return new VehicleOptions(seed, formatted, referenceDate, oldPlate);
    }

    /**
     * Uma cópia com a semente.
     *
     * @param seed a semente
     * @return as novas opções
     */
    public VehicleOptions withSeed(long seed) {
        return withSeed(Long.valueOf(seed));
    }

    /**
     * Uma cópia com outro {@code formatted}.
     *
     * @param formatted se aplica a máscara à placa
     * @return as novas opções
     */
    public VehicleOptions withFormatted(boolean formatted) {
        return new VehicleOptions(seed, formatted, referenceDate, oldPlate);
    }

    /**
     * Uma cópia com outra {@code referenceDate}.
     *
     * @param referenceDate a data como {@code YYYY-MM-DD}, ou {@code null} para hoje (UTC)
     * @return as novas opções
     */
    public VehicleOptions withReferenceDate(String referenceDate) {
        return new VehicleOptions(seed, formatted, referenceDate, oldPlate);
    }

    /**
     * Uma cópia cuja data de referência é {@code referenceDate}.
     *
     * @param referenceDate a data, do ano 1900 em diante
     * @return as novas opções
     */
    public VehicleOptions withReferenceDate(LocalDate referenceDate) {
        return withReferenceDate(referenceDate.toString());
    }

    /**
     * Uma cópia com outro {@code oldPlate}.
     *
     * @param oldPlate se usa o layout antigo
     * @return as novas opções
     */
    public VehicleOptions withOldPlate(boolean oldPlate) {
        return new VehicleOptions(seed, formatted, referenceDate, oldPlate);
    }
}
