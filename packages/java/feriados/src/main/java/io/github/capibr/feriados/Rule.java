package io.github.capibr.feriados;

/**
 * One holiday rule (internal): a fixed day of the year, or a day counted from Easter Sunday.
 *
 * @param id the rule's identifier in regras.json
 * @param name the name of the holiday
 * @param type national, state or optional
 * @param uf the state of a state holiday; {@code null} for the national ones
 * @param month month of a fixed holiday; 0 when {@code easter} is set
 * @param day day of a fixed holiday; 0 when {@code easter} is set
 * @param easter days after (or, negative, before) Easter Sunday; {@code null} for a fixed holiday
 * @param since first year the rule applies to; 0 when it applies to every year
 * @param law the legal basis, as the source names it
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
