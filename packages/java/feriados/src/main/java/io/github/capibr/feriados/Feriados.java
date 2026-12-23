package io.github.capibr.feriados;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * National and state holidays of Brazil and the federal optional days off (pontos facultativos),
 * from 1950 on, with Easter Sunday.
 *
 * <p>The holidays come from {@code packages/js/feriados/scripts/regras.json}, the list every
 * language generates its rules from; each rule names its legal basis. Dates are {@link LocalDate}s,
 * or {@code yyyy-mm-dd} strings read as calendar dates, from 1950 to 9999.
 */
public final class Feriados {
    /** The 26 states and the Federal District, in alphabetical order. */
    public static final List<String> UFS =
            List.of(
                    "AC", "AL", "AM", "AP", "BA", "CE", "DF", "ES", "GO", "MA", "MG", "MS", "MT",
                    "PA", "PB", "PE", "PI", "PR", "RJ", "RN", "RO", "RR", "RS", "SC", "SE", "SP",
                    "TO");

    /** First year with a full calendar under Lei nº 662/1949, the base of the national holidays. */
    static final int MIN_YEAR = 1950;

    /** Last year a yyyy-mm-dd date can hold. */
    static final int MAX_YEAR = 9999;

    /** What PHP's trim() removes: space, tab, line feed, carriage return, NUL and vertical tab. */
    private static final String TRIMMED = " \t\n\r\0\u000B";

    /** The ASCII letters a to z, which a state code may be written in. */
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";

    /** The upper case of each letter of {@link #LOWER}. */
    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    /** A calendar date as {@code yyyy-mm-dd}, in ASCII digits. */
    private static final Pattern ISO_DATE = Pattern.compile("([0-9]{4})-([0-9]{2})-([0-9]{2})");

    /**
     * One entry per date: by date, then by type in declaration order (national, state, optional);
     * the sort is stable, so equal entries keep the order of the rules.
     */
    private static final Comparator<Holiday> BY_DATE_AND_TYPE =
            Comparator.comparing(Holiday::date).thenComparing(Holiday::type);

    private Feriados() {}

    /**
     * Every national holiday and federal optional day off of {@code year}, sorted by date.
     *
     * @param year from 1950 to 9999
     * @return the holidays, one per date
     * @throws IllegalArgumentException when {@code year} is out of range
     */
    public static List<Holiday> holidays(int year) {
        return holidays(year, null);
    }

    /**
     * Every holiday and federal optional day off of {@code year}, sorted by date: the national
     * ones, plus the state ones of {@code uf} when given. One entry per date: when two rules fall
     * on the same day, a national holiday beats a state one, which beats an optional day off;
     * between two of the same type, the one listed first in the rules wins.
     *
     * @param year from 1950 to 9999
     * @param uf the state (case and the surrounding characters PHP's trim() removes are ignored),
     *     or {@code null} for none
     * @return the holidays, one per date
     * @throws IllegalArgumentException when {@code year} is out of range or {@code uf} names no
     *     state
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
     * True when {@code date} is a national holiday (optional days off do not count).
     *
     * @param date the calendar date
     * @return whether it is a holiday
     * @throws IllegalArgumentException when {@code date} is {@code null} or its year is out of 1950
     *     to 9999
     */
    public static boolean isHoliday(LocalDate date) {
        return isHoliday(date, HolidayOptions.defaults());
    }

    /**
     * True when {@code date} is a national holiday, or a state holiday of {@code options.uf()};
     * optional days off count only with {@code options.optional()}.
     *
     * @param date the calendar date
     * @param options the state and whether optional days off count
     * @return whether it is a holiday
     * @throws IllegalArgumentException when {@code date} is {@code null}, its year is out of 1950
     *     to 9999 or the state is unknown
     */
    public static boolean isHoliday(LocalDate date, HolidayOptions options) {
        return isHolidayOn(checkDate(date), options);
    }

    /**
     * True when {@code date}, a {@code yyyy-mm-dd} string, is a national holiday.
     *
     * @param date the calendar date as {@code yyyy-mm-dd}
     * @return whether it is a holiday
     * @throws IllegalArgumentException when {@code date} is not a {@code yyyy-mm-dd} calendar date
     *     from 1950 to 9999
     */
    public static boolean isHoliday(String date) {
        return isHoliday(date, HolidayOptions.defaults());
    }

    /**
     * True when {@code date}, a {@code yyyy-mm-dd} string, is a national holiday, or a state
     * holiday of {@code options.uf()}; optional days off count only with {@code
     * options.optional()}.
     *
     * @param date the calendar date as {@code yyyy-mm-dd}
     * @param options the state and whether optional days off count
     * @return whether it is a holiday
     * @throws IllegalArgumentException when {@code date} is not a {@code yyyy-mm-dd} calendar date
     *     from 1950 to 9999, or the state is unknown
     */
    public static boolean isHoliday(String date, HolidayOptions options) {
        return isHolidayOn(parseDate(date), options);
    }

    /**
     * The first national holiday after {@code date} (the date itself is not included).
     *
     * @param date the calendar date
     * @return the holiday
     * @throws IllegalArgumentException when {@code date} is {@code null}, its year is out of 1950
     *     to 9999, or there is no holiday after it up to the year 9999
     */
    public static Holiday nextHoliday(LocalDate date) {
        return nextHoliday(date, HolidayOptions.defaults());
    }

    /**
     * The first holiday after {@code date} (the date itself is not included), with the same rules
     * as {@link #isHoliday(LocalDate, HolidayOptions)}.
     *
     * @param date the calendar date
     * @param options the state and whether optional days off count
     * @return the holiday
     * @throws IllegalArgumentException when {@code date} is {@code null}, its year is out of 1950
     *     to 9999, the state is unknown, or there is no holiday after it up to the year 9999
     */
    public static Holiday nextHoliday(LocalDate date, HolidayOptions options) {
        return nextHolidayAfter(checkDate(date), options);
    }

    /**
     * The first national holiday after {@code date}, a {@code yyyy-mm-dd} string.
     *
     * @param date the calendar date as {@code yyyy-mm-dd}
     * @return the holiday
     * @throws IllegalArgumentException when {@code date} is not a {@code yyyy-mm-dd} calendar date
     *     from 1950 to 9999, or there is no holiday after it up to the year 9999
     */
    public static Holiday nextHoliday(String date) {
        return nextHoliday(date, HolidayOptions.defaults());
    }

    /**
     * The first holiday after {@code date}, a {@code yyyy-mm-dd} string, with the same rules as
     * {@link #isHoliday(String, HolidayOptions)}.
     *
     * @param date the calendar date as {@code yyyy-mm-dd}
     * @param options the state and whether optional days off count
     * @return the holiday
     * @throws IllegalArgumentException when {@code date} is not a {@code yyyy-mm-dd} calendar date
     *     from 1950 to 9999, the state is unknown, or there is no holiday after it up to the year
     *     9999
     */
    public static Holiday nextHoliday(String date, HolidayOptions options) {
        return nextHolidayAfter(parseDate(date), options);
    }

    /**
     * Easter Sunday of {@code year} in the Gregorian calendar.
     *
     * <p>The "anonymous Gregorian algorithm" in Jean Meeus, Astronomical Algorithms, 2nd ed.,
     * chapter 8, with its two steps f = (b + 8) / 25 and g = (b - f + 1) / 3 folded into the
     * equivalent g = (8b + 13) / 25.
     *
     * @param year from 1950 to 9999
     * @return Easter Sunday
     * @throws IllegalArgumentException when {@code year} is out of range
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

    /** Whether {@code holiday} counts: an optional day off only with {@code options.optional()}. */
    private static boolean counts(Holiday holiday, HolidayOptions options) {
        return holiday.type() != HolidayType.OPTIONAL || options.optional();
    }

    /** Throws unless {@code year} is from 1950 to 9999. */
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

    /** {@code date}, checked: not {@code null}, from 1950 to 9999. */
    private static LocalDate checkDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("Expected a yyyy-mm-dd string or a LocalDate.");
        }
        assertYear(date.getYear());
        return date;
    }

    /** Reads a {@code yyyy-mm-dd} calendar date. */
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
        // The year is checked where the holidays are listed (holidays()).
        return LocalDate.of(year, month, day);
    }

    /** Number of days in {@code month} (1 to 12) of {@code year}. */
    private static int daysInMonth(int year, int month) {
        return LocalDate.of(year, month, 1).lengthOfMonth();
    }

    /**
     * Reads a state code: the surrounding characters PHP's trim() removes and the case of the ASCII
     * letters are ignored, so every language accepts the same input.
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
