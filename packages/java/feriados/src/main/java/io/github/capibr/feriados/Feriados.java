package io.github.capibr.feriados;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Feriados nacionais e estaduais do Brasil e os pontos facultativos federais, de 1950 em diante,
 * com o domingo de Páscoa.
 *
 * <p>Os feriados vêm de {@code packages/js/feriados/scripts/regras.json}, a lista de que toda
 * linguagem gera as suas regras; cada regra cita a sua base legal. As datas são {@link LocalDate}s,
 * ou strings {@code yyyy-mm-dd} lidas como datas do calendário, de 1950 a 9999.
 */
public final class Feriados {
    /** Os 26 estados e o Distrito Federal, em ordem alfabética. */
    public static final List<String> UFS =
            List.of(
                    "AC", "AL", "AM", "AP", "BA", "CE", "DF", "ES", "GO", "MA", "MG", "MS", "MT",
                    "PA", "PB", "PE", "PI", "PR", "RJ", "RN", "RO", "RR", "RS", "SC", "SE", "SP",
                    "TO");

    /**
     * Primeiro ano com calendário completo sob a Lei nº 662/1949, a base dos feriados nacionais.
     */
    static final int MIN_YEAR = 1950;

    /** Último ano que uma data yyyy-mm-dd comporta. */
    static final int MAX_YEAR = 9999;

    /**
     * O que o trim() de PHP remove: espaço, tabulação, quebra de linha, retorno de carro, NUL e
     * tabulação vertical.
     */
    private static final String TRIMMED = " \t\n\r\0\u000B";

    /** As letras ASCII de a a z, em que um código de estado pode ser escrito. */
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";

    /** A maiúscula de cada letra de {@link #LOWER}. */
    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    /** Uma data do calendário como {@code yyyy-mm-dd}, em dígitos ASCII. */
    private static final Pattern ISO_DATE = Pattern.compile("([0-9]{4})-([0-9]{2})-([0-9]{2})");

    /**
     * Uma entrada por data: por data e depois por tipo na ordem de declaração (nacional, estadual,
     * facultativo); a ordenação é estável, então entradas iguais mantêm a ordem das regras.
     */
    private static final Comparator<Holiday> BY_DATE_AND_TYPE =
            Comparator.comparing(Holiday::date).thenComparing(Holiday::type);

    private Feriados() {}

    /**
     * Todos os feriados nacionais e pontos facultativos federais de {@code year}, ordenados por
     * data.
     *
     * @param year de 1950 a 9999
     * @return os feriados, um por data
     * @throws IllegalArgumentException quando {@code year} está fora do intervalo
     */
    public static List<Holiday> holidays(int year) {
        return holidays(year, null);
    }

    /**
     * Todos os feriados e pontos facultativos federais de {@code year}, ordenados por data: os
     * nacionais, mais os estaduais de {@code uf} quando informado. Uma entrada por data: quando
     * duas regras caem no mesmo dia, um feriado nacional vence um estadual, que vence um ponto
     * facultativo; entre dois do mesmo tipo, vence o que aparece primeiro nas regras.
     *
     * @param year de 1950 a 9999
     * @param uf o estado (a caixa e os caracteres das pontas que o trim() de PHP remove são
     *     ignorados), ou {@code null} para nenhum
     * @return os feriados, um por data
     * @throws IllegalArgumentException quando {@code year} está fora do intervalo ou {@code uf} não
     *     indica nenhum estado
     */
    public static List<Holiday> holidays(int year, String uf) {
        assertYear(year);
        String code = uf == null ? null : normalizeUf(uf);
        LocalDate easter = easterDate(year);
        List<Holiday> found = new ArrayList<>();
        for (Rule rule : Rules.RULES) {
            if (year < rule.since() || (rule.uf() != null && !rule.uf().equals(code))) {
                continue;
            }
            LocalDate day =
                    rule.easter() == null
                            ? LocalDate.of(year, rule.month(), rule.day())
                            : easter.plusDays(rule.easter());
            found.add(new Holiday(day, rule.name(), rule.type(), rule.uf(), rule.law()));
        }
        found.sort(BY_DATE_AND_TYPE);
        List<Holiday> result = new ArrayList<>();
        for (Holiday holiday : found) {
            if (result.isEmpty() || !result.get(result.size() - 1).date().equals(holiday.date())) {
                result.add(holiday);
            }
        }
        return List.copyOf(result);
    }

    /**
     * Verdadeiro quando {@code date} é feriado nacional (pontos facultativos não contam).
     *
     * @param date a data do calendário
     * @return se é feriado
     * @throws IllegalArgumentException quando {@code date} é {@code null} ou o seu ano está fora de
     *     1950 a 9999
     */
    public static boolean isHoliday(LocalDate date) {
        return isHoliday(date, HolidayOptions.defaults());
    }

    /**
     * Verdadeiro quando {@code date} é feriado nacional, ou feriado estadual de {@code
     * options.uf()}; pontos facultativos só contam com {@code options.optional()}.
     *
     * @param date a data do calendário
     * @param options o estado e se os pontos facultativos contam
     * @return se é feriado
     * @throws IllegalArgumentException quando {@code date} é {@code null}, o seu ano está fora de
     *     1950 a 9999 ou o estado é desconhecido
     */
    public static boolean isHoliday(LocalDate date, HolidayOptions options) {
        return isHolidayOn(checkDate(date), options);
    }

    /**
     * Verdadeiro quando {@code date}, uma string {@code yyyy-mm-dd}, é feriado nacional.
     *
     * @param date a data do calendário como {@code yyyy-mm-dd}
     * @return se é feriado
     * @throws IllegalArgumentException quando {@code date} não é uma data do calendário {@code
     *     yyyy-mm-dd} de 1950 a 9999
     */
    public static boolean isHoliday(String date) {
        return isHoliday(date, HolidayOptions.defaults());
    }

    /**
     * Verdadeiro quando {@code date}, uma string {@code yyyy-mm-dd}, é feriado nacional, ou feriado
     * estadual de {@code options.uf()}; pontos facultativos só contam com {@code
     * options.optional()}.
     *
     * @param date a data do calendário como {@code yyyy-mm-dd}
     * @param options o estado e se os pontos facultativos contam
     * @return se é feriado
     * @throws IllegalArgumentException quando {@code date} não é uma data do calendário {@code
     *     yyyy-mm-dd} de 1950 a 9999, ou o estado é desconhecido
     */
    public static boolean isHoliday(String date, HolidayOptions options) {
        return isHolidayOn(parseDate(date), options);
    }

    /**
     * O primeiro feriado nacional depois de {@code date} (a própria data não entra).
     *
     * @param date a data do calendário
     * @return o feriado
     * @throws IllegalArgumentException quando {@code date} é {@code null}, o seu ano está fora de
     *     1950 a 9999 ou não há feriado depois dela até o ano 9999
     */
    public static Holiday nextHoliday(LocalDate date) {
        return nextHoliday(date, HolidayOptions.defaults());
    }

    /**
     * O primeiro feriado depois de {@code date} (a própria data não entra), com as mesmas regras de
     * {@link #isHoliday(LocalDate, HolidayOptions)}.
     *
     * @param date a data do calendário
     * @param options o estado e se os pontos facultativos contam
     * @return o feriado
     * @throws IllegalArgumentException quando {@code date} é {@code null}, o seu ano está fora de
     *     1950 a 9999, o estado é desconhecido ou não há feriado depois dela até o ano 9999
     */
    public static Holiday nextHoliday(LocalDate date, HolidayOptions options) {
        return nextHolidayAfter(checkDate(date), options);
    }

    /**
     * O primeiro feriado nacional depois de {@code date}, uma string {@code yyyy-mm-dd}.
     *
     * @param date a data do calendário como {@code yyyy-mm-dd}
     * @return o feriado
     * @throws IllegalArgumentException quando {@code date} não é uma data do calendário {@code
     *     yyyy-mm-dd} de 1950 a 9999, ou não há feriado depois dela até o ano 9999
     */
    public static Holiday nextHoliday(String date) {
        return nextHoliday(date, HolidayOptions.defaults());
    }

    /**
     * O primeiro feriado depois de {@code date}, uma string {@code yyyy-mm-dd}, com as mesmas
     * regras de {@link #isHoliday(String, HolidayOptions)}.
     *
     * @param date a data do calendário como {@code yyyy-mm-dd}
     * @param options o estado e se os pontos facultativos contam
     * @return o feriado
     * @throws IllegalArgumentException quando {@code date} não é uma data do calendário {@code
     *     yyyy-mm-dd} de 1950 a 9999, o estado é desconhecido ou não há feriado depois dela até o
     *     ano 9999
     */
    public static Holiday nextHoliday(String date, HolidayOptions options) {
        return nextHolidayAfter(parseDate(date), options);
    }

    /**
     * O domingo de Páscoa de {@code year} no calendário gregoriano.
     *
     * <p>O "algoritmo gregoriano anônimo" de Jean Meeus, Astronomical Algorithms, 2ª ed., capítulo
     * 8, com os dois passos f = (b + 8) / 25 e g = (b - f + 1) / 3 reunidos no equivalente g = (8b
     * + 13) / 25.
     *
     * @param year de 1950 a 9999
     * @return o domingo de Páscoa
     * @throws IllegalArgumentException quando {@code year} está fora do intervalo
     */
    public static LocalDate easter(int year) {
        assertYear(year);
        return easterDate(year);
    }

    private static LocalDate easterDate(int year) {
        int a = year % 19;
        int b = year / 100;
        int c = year % 100;
        int d = b / 4;
        int e = b % 4;
        int g = (8 * b + 13) / 25;
        int h = (19 * a + b - d - g + 15) % 30;
        int i = c / 4;
        int k = c % 4;
        int l = (32 + 2 * e + 2 * i - h - k) % 7;
        int m = (a + 11 * h + 22 * l) / 451;
        int n = h + l - 7 * m + 114;
        return LocalDate.of(year, n / 31, n % 31 + 1);
    }

    private static boolean isHolidayOn(LocalDate day, HolidayOptions options) {
        Objects.requireNonNull(options, "options");
        for (Holiday holiday : holidays(day.getYear(), options.uf())) {
            if (holiday.date().equals(day) && counts(holiday, options)) {
                return true;
            }
        }
        return false;
    }

    private static Holiday nextHolidayAfter(LocalDate day, HolidayOptions options) {
        Objects.requireNonNull(options, "options");
        for (int year = day.getYear(); year <= MAX_YEAR; year++) {
            for (Holiday holiday : holidays(year, options.uf())) {
                if (holiday.date().isAfter(day) && counts(holiday, options)) {
                    return holiday;
                }
            }
        }
        throw new IllegalArgumentException(
                "No holiday after " + day + " up to the year " + MAX_YEAR + ".");
    }

    /** Se {@code holiday} conta: um ponto facultativo só com {@code options.optional()}. */
    private static boolean counts(Holiday holiday, HolidayOptions options) {
        return holiday.type() != HolidayType.OPTIONAL || options.optional();
    }

    /** Lança exceção a menos que {@code year} esteja entre 1950 e 9999. */
    private static void assertYear(int year) {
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
    }

    /** {@code date}, conferida: não {@code null}, de 1950 a 9999. */
    private static LocalDate checkDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("Expected a yyyy-mm-dd string or a LocalDate.");
        }
        assertYear(date.getYear());
        return date;
    }

    /** Lê uma data do calendário {@code yyyy-mm-dd}. */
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
        if (month < 1 || month > 12 || day < 1 || day > daysInMonth(year, month)) {
            throw new IllegalArgumentException(value + " is not a calendar date.");
        }
        // O ano é conferido onde os feriados são listados (holidays()).
        return LocalDate.of(year, month, day);
    }

    /** Quantidade de dias de {@code month} (1 a 12) de {@code year}. */
    private static int daysInMonth(int year, int month) {
        return LocalDate.of(year, month, 1).lengthOfMonth();
    }

    /**
     * Lê um código de estado: os caracteres das pontas que o trim() de PHP remove e a caixa das
     * letras ASCII são ignorados, para que toda linguagem aceite a mesma entrada.
     */
    private static String normalizeUf(String value) {
        int start = 0;
        int end = value.length();
        while (start < end && TRIMMED.indexOf(value.charAt(start)) >= 0) {
            start++;
        }
        while (end > start && TRIMMED.indexOf(value.charAt(end - 1)) >= 0) {
            end--;
        }
        StringBuilder code = new StringBuilder();
        for (int i = start; i < end; i++) {
            char c = value.charAt(i);
            int letter = LOWER.indexOf(c);
            code.append(letter >= 0 ? UPPER.charAt(letter) : c);
        }
        String uf = code.toString();
        if (!UFS.contains(uf)) {
            throw new IllegalArgumentException("Unknown UF \"" + value + "\".");
        }
        return uf;
    }
}
