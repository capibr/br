package io.github.capibr.feriados;

/**
 * Uma regra de feriado (interna): um dia fixo do ano, ou um dia contado a partir do domingo de
 * Páscoa.
 *
 * @param id o identificador da regra em regras.json
 * @param name o nome do feriado
 * @param type nacional, estadual ou facultativo
 * @param uf o estado de um feriado estadual; {@code null} nos nacionais
 * @param month mês de um feriado fixo; 0 quando {@code easter} está definido
 * @param day dia de um feriado fixo; 0 quando {@code easter} está definido
 * @param easter dias depois (ou, se negativo, antes) do domingo de Páscoa; {@code null} num feriado
 *     fixo
 * @param since primeiro ano em que a regra vale; 0 quando vale para todo ano
 * @param law a base legal, como a fonte a cita
 */
record Rule(
        String id,
        String name,
        HolidayType type,
        String uf,
        int month,
        int day,
        Integer easter,
        int since,
        String law) {}
