package io.github.capibr.businessdays;

import io.github.capibr.holidays.Holiday;
import io.github.capibr.holidays.HolidayType;
import io.github.capibr.holidays.Holidays;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Dias úteis no Brasil: de segunda a sexta, fora dos feriados nacionais de {@code capibr-holidays},
 * dos feriados estaduais de um estado quando informado e, se pedido, dos pontos facultativos
 * federais.
 *
 * <p>As datas são {@link LocalDate}s, ou strings {@code yyyy-mm-dd} lidas como datas do calendário,
 * de 1950 a 9999 (os anos que {@code capibr-holidays} conhece); uma caminhada que sai desses anos
 * lança exceção. O estado só é lido num dia de semana: um fim de semana fecha antes, então um
 * estado desconhecido não lança exceção numa data que cai no sábado ou no domingo, como nas outras
 * linguagens.
 */
public final class BusinessDays {
    /** Primeiro ano que {@code capibr-holidays} conhece. */
    static final int MIN_YEAR = 1950;

    /** Último ano que {@code capibr-holidays} conhece. */
    static final int MAX_YEAR = 9999;

    /** Uma data do calendário como {@code yyyy-mm-dd}, em dígitos ASCII. */
    private static final Pattern ISO_DATE = Pattern.compile("([0-9]{4})-([0-9]{2})-([0-9]{2})");

    private BusinessDays() {}

    /**
     * Verdadeiro quando {@code date} é dia útil: de segunda a sexta e não é feriado nacional.
     *
     * @param date a data do calendário
     * @return se é dia útil
     * @throws IllegalArgumentException quando {@code date} é {@code null} ou está fora de 1950 a
     *     9999
     */
    public static boolean isBusinessDay(LocalDate date) {
        return isBusinessDay(date, BusinessDayOptions.defaults());
    }

    /**
     * Verdadeiro quando {@code date} é dia útil: de segunda a sexta, não é feriado nacional, não é
     * feriado estadual de {@code options.uf()} e, com {@code options.optional()}, não é ponto
     * facultativo federal.
     *
     * @param date a data do calendário
     * @param options o estado e se os pontos facultativos fecham
     * @return se é dia útil
     * @throws IllegalArgumentException quando {@code date} é {@code null} ou está fora de 1950 a
     *     9999, ou o estado é desconhecido
     */
    public static boolean isBusinessDay(LocalDate date, BusinessDayOptions options) {
        return new Calendar(options).isOpen(checkDate(date));
    }

    /**
     * Verdadeiro quando {@code date}, uma string {@code yyyy-mm-dd}, é dia útil.
     *
     * @param date a data do calendário como {@code yyyy-mm-dd}
     * @return se é dia útil
     * @throws IllegalArgumentException quando {@code date} não é uma data do calendário {@code
     *     yyyy-mm-dd} de 1950 a 9999
     */
    public static boolean isBusinessDay(String date) {
        return isBusinessDay(date, BusinessDayOptions.defaults());
    }

    /**
     * Verdadeiro quando {@code date}, uma string {@code yyyy-mm-dd}, é dia útil, com as regras de
     * {@link #isBusinessDay(LocalDate, BusinessDayOptions)}.
     *
     * @param date a data do calendário como {@code yyyy-mm-dd}
     * @param options o estado e se os pontos facultativos fecham
     * @return se é dia útil
     * @throws IllegalArgumentException quando {@code date} não é uma data do calendário {@code
     *     yyyy-mm-dd} de 1950 a 9999, ou o estado é desconhecido
     */
    public static boolean isBusinessDay(String date, BusinessDayOptions options) {
        return new Calendar(options).isOpen(parseDate(date));
    }

    /**
     * A data {@code amount} dias úteis depois de {@code date} (antes dela quando {@code amount} é
     * negativo); {@code date} nunca é contada, então {@code amount} 0 devolve {@code date}.
     *
     * @param date a data do calendário
     * @param amount quantos dias úteis andar
     * @return a data alcançada
     * @throws IllegalArgumentException quando {@code date} é {@code null} ou a caminhada sai de
     *     1950 a 9999
     */
    public static LocalDate addBusinessDays(LocalDate date, int amount) {
        return addBusinessDays(date, amount, BusinessDayOptions.defaults());
    }

    /**
     * A data {@code amount} dias úteis depois de {@code date} (antes dela quando {@code amount} é
     * negativo), com as regras de {@link #isBusinessDay(LocalDate, BusinessDayOptions)}; {@code
     * date} nunca é contada, então {@code amount} 0 devolve {@code date}.
     *
     * @param date a data do calendário
     * @param amount quantos dias úteis andar
     * @param options o estado e se os pontos facultativos fecham
     * @return a data alcançada
     * @throws IllegalArgumentException quando {@code date} é {@code null}, a caminhada sai de 1950
     *     a 9999 ou o estado é desconhecido
     */
    public static LocalDate addBusinessDays(
            LocalDate date, int amount, BusinessDayOptions options) {
        return walk(checkDate(date), amount, options);
    }

    /**
     * A data {@code amount} dias úteis depois de {@code date}, uma string {@code yyyy-mm-dd}.
     *
     * @param date a data do calendário como {@code yyyy-mm-dd}
     * @param amount quantos dias úteis andar
     * @return a data alcançada
     * @throws IllegalArgumentException quando {@code date} não é uma data do calendário {@code
     *     yyyy-mm-dd} de 1950 a 9999, ou a caminhada sai desses anos
     */
    public static LocalDate addBusinessDays(String date, int amount) {
        return addBusinessDays(date, amount, BusinessDayOptions.defaults());
    }

    /**
     * A data {@code amount} dias úteis depois de {@code date}, uma string {@code yyyy-mm-dd}, com
     * as regras de {@link #isBusinessDay(LocalDate, BusinessDayOptions)}.
     *
     * @param date a data do calendário como {@code yyyy-mm-dd}
     * @param amount quantos dias úteis andar
     * @param options o estado e se os pontos facultativos fecham
     * @return a data alcançada
     * @throws IllegalArgumentException quando {@code date} não é uma data do calendário {@code
     *     yyyy-mm-dd} de 1950 a 9999, a caminhada sai desses anos ou o estado é desconhecido
     */
    public static LocalDate addBusinessDays(String date, int amount, BusinessDayOptions options) {
        return walk(parseDate(date), amount, options);
    }

    /**
     * Dias úteis de {@code start} até {@code end}: anda de {@code start} em direção a {@code end} e
     * conta os dias úteis em que pisa, deixando {@code start} de fora e contando {@code end}. A
     * contagem é negativa quando {@code end} vem antes de {@code start}, então {@code
     * businessDaysBetween(d, addBusinessDays(d, n))} é {@code n} para qualquer {@code n}.
     *
     * @param start a primeira data, não contada
     * @param end a última data, contada
     * @return a contagem com sinal
     * @throws IllegalArgumentException quando uma data é {@code null} ou está fora de 1950 a 9999
     */
    public static int businessDaysBetween(LocalDate start, LocalDate end) {
        return businessDaysBetween(start, end, BusinessDayOptions.defaults());
    }

    /**
     * Dias úteis de {@code start} até {@code end}, com as regras de {@link
     * #isBusinessDay(LocalDate, BusinessDayOptions)}.
     *
     * @param start a primeira data, não contada
     * @param end a última data, contada
     * @param options o estado e se os pontos facultativos fecham
     * @return a contagem com sinal
     * @throws IllegalArgumentException quando uma data é {@code null} ou está fora de 1950 a 9999,
     *     ou o estado é desconhecido
     */
    public static int businessDaysBetween(
            LocalDate start, LocalDate end, BusinessDayOptions options) {
        return count(checkDate(start), checkDate(end), options);
    }

    /**
     * Dias úteis de {@code start} até {@code end}, as duas strings {@code yyyy-mm-dd}.
     *
     * @param start a primeira data, não contada
     * @param end a última data, contada
     * @return a contagem com sinal
     * @throws IllegalArgumentException quando uma data não é uma data do calendário {@code
     *     yyyy-mm-dd} de 1950 a 9999
     */
    public static int businessDaysBetween(String start, String end) {
        return businessDaysBetween(start, end, BusinessDayOptions.defaults());
    }

    /**
     * Dias úteis de {@code start} até {@code end}, as duas strings {@code yyyy-mm-dd}, com as
     * regras de {@link #isBusinessDay(LocalDate, BusinessDayOptions)}.
     *
     * @param start a primeira data, não contada
     * @param end a última data, contada
     * @param options o estado e se os pontos facultativos fecham
     * @return a contagem com sinal
     * @throws IllegalArgumentException quando uma data não é uma data do calendário {@code
     *     yyyy-mm-dd} de 1950 a 9999, ou o estado é desconhecido
     */
    public static int businessDaysBetween(String start, String end, BusinessDayOptions options) {
        return count(parseDate(start), parseDate(end), options);
    }

    /**
     * O primeiro dia útil depois de {@code date} (a própria data não entra).
     *
     * @param date a data do calendário
     * @return o próximo dia útil
     * @throws IllegalArgumentException quando {@code date} é {@code null} ou a caminhada sai de
     *     1950 a 9999
     */
    public static LocalDate nextBusinessDay(LocalDate date) {
        return addBusinessDays(date, 1);
    }

    /**
     * O primeiro dia útil depois de {@code date}, com as regras de {@link #isBusinessDay(LocalDate,
     * BusinessDayOptions)}.
     *
     * @param date a data do calendário
     * @param options o estado e se os pontos facultativos fecham
     * @return o próximo dia útil
     * @throws IllegalArgumentException quando {@code date} é {@code null}, a caminhada sai de 1950
     *     a 9999 ou o estado é desconhecido
     */
    public static LocalDate nextBusinessDay(LocalDate date, BusinessDayOptions options) {
        return addBusinessDays(date, 1, options);
    }

    /**
     * O primeiro dia útil depois de {@code date}, uma string {@code yyyy-mm-dd}.
     *
     * @param date a data do calendário como {@code yyyy-mm-dd}
     * @return o próximo dia útil
     * @throws IllegalArgumentException quando {@code date} não é uma data do calendário {@code
     *     yyyy-mm-dd} de 1950 a 9999, ou a caminhada sai desses anos
     */
    public static LocalDate nextBusinessDay(String date) {
        return addBusinessDays(date, 1);
    }

    /**
     * O primeiro dia útil depois de {@code date}, uma string {@code yyyy-mm-dd}, com as regras de
     * {@link #isBusinessDay(LocalDate, BusinessDayOptions)}.
     *
     * @param date a data do calendário como {@code yyyy-mm-dd}
     * @param options o estado e se os pontos facultativos fecham
     * @return o próximo dia útil
     * @throws IllegalArgumentException quando {@code date} não é uma data do calendário {@code
     *     yyyy-mm-dd} de 1950 a 9999, a caminhada sai desses anos ou o estado é desconhecido
     */
    public static LocalDate nextBusinessDay(String date, BusinessDayOptions options) {
        return addBusinessDays(date, 1, options);
    }

    private static LocalDate walk(LocalDate date, int amount, BusinessDayOptions options) {
        Calendar calendar = new Calendar(options);
        LocalDate day = date;
        int step = Integer.signum(amount);
        for (long left = Math.abs((long) amount); left > 0; ) {
            day = day.plusDays(step);
            if (calendar.isOpen(day)) {
                left--;
            }
        }
        return day;
    }

    private static int count(LocalDate start, LocalDate last, BusinessDayOptions options) {
        Calendar calendar = new Calendar(options);
        LocalDate day = start;
        int step = last.isAfter(start) ? 1 : -1;
        int count = 0;
        while (!day.equals(last)) {
            day = day.plusDays(step);
            if (calendar.isOpen(day)) {
                count += step;
            }
        }
        return count;
    }

    /**
     * Diz se um dia é útil sob as opções dadas. Os dias fechados de cada ano saem de uma só chamada
     * a {@link Holidays#holidays(int, String)} por ano, guardada enquanto o objeto vive (uma
     * chamada de {@code addBusinessDays} ou {@code businessDaysBetween}), para que intervalos de
     * milhares de anos não recalculem as regras de feriado a cada dia. Fora dos anos de 1950 a
     * 9999, {@code holidays} lança a exceção, como antes.
     */
    private static final class Calendar {
        private final String uf;
        private final boolean optional;
        private final Map<Integer, Set<LocalDate>> closed = new HashMap<>();

        Calendar(BusinessDayOptions options) {
            Objects.requireNonNull(options, "options");
            this.uf = options.uf();
            this.optional = options.optional();
        }

        /** De segunda a sexta e não é feriado. */
        boolean isOpen(LocalDate day) {
            DayOfWeek weekday = day.getDayOfWeek();
            if (weekday == DayOfWeek.SATURDAY || weekday == DayOfWeek.SUNDAY) {
                return false;
            }
            return !closed.computeIfAbsent(day.getYear(), this::closedDays).contains(day);
        }

        /** Os feriados de {@code year} que fecham o dia, e os pontos facultativos com optional. */
        private Set<LocalDate> closedDays(int year) {
            Set<LocalDate> days = new HashSet<>();
            for (Holiday holiday : Holidays.holidays(year, uf)) {
                if (optional || holiday.type() != HolidayType.OPTIONAL) {
                    days.add(holiday.date());
                }
            }
            return days;
        }
    }

    /** {@code date}, conferida: não {@code null}, de 1950 a 9999. */
    private static LocalDate checkDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("Expected a yyyy-mm-dd string or a LocalDate.");
        }
        return checkYear(date);
    }

    /** Lê uma data do calendário {@code yyyy-mm-dd}, de 1950 a 9999. */
    private static LocalDate parseDate(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Expected a yyyy-mm-dd string or a LocalDate.");
        }
        Matcher match = ISO_DATE.matcher(value);
        if (!match.matches()) {
            throw new IllegalArgumentException(
                    "Expected a date as yyyy-mm-dd, got \"" + value + "\".");
        }
        int year = Integer.parseInt(match.group(1));
        int month = Integer.parseInt(match.group(2));
        int day = Integer.parseInt(match.group(3));
        if (month < 1
                || month > 12
                || day < 1
                || day > LocalDate.of(year, month, 1).lengthOfMonth()) {
            throw new IllegalArgumentException(value + " is not a calendar date.");
        }
        return checkYear(LocalDate.of(year, month, day));
    }

    /** {@code date}, quando o seu ano está entre 1950 e 9999. */
    private static LocalDate checkYear(LocalDate date) {
        int year = date.getYear();
        if (year < MIN_YEAR || year > MAX_YEAR) {
            throw new IllegalArgumentException(
                    "The year must be between "
                            + MIN_YEAR
                            + " and "
                            + MAX_YEAR
                            + ", got "
                            + year
                            + ".");
        }
        return date;
    }
}
