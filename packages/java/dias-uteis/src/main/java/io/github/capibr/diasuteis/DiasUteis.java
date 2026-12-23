package io.github.capibr.diasuteis;

import io.github.capibr.feriados.Feriados;
import io.github.capibr.feriados.HolidayOptions;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Business days in Brazil: Monday to Friday, outside the national holidays of {@code
 * capibr-feriados}, the state holidays of a state when one is given and, when asked, the federal
 * optional days off (pontos facultativos).
 *
 * <p>Dates are {@link LocalDate}s, or {@code yyyy-mm-dd} strings read as calendar dates, from 1950
 * to 9999 (the years {@code capibr-feriados} knows); a walk that leaves those years throws.
 */
public final class DiasUteis {
    /** First year {@code capibr-feriados} knows. */
    static final int MIN_YEAR = 1950;

    /** Last year {@code capibr-feriados} knows. */
    static final int MAX_YEAR = 9999;

    /** A calendar date as {@code yyyy-mm-dd}, in ASCII digits. */
    private static final Pattern ISO_DATE = Pattern.compile("([0-9]{4})-([0-9]{2})-([0-9]{2})");

    private DiasUteis() {}

    /**
     * True when {@code date} is a business day: Monday to Friday and not a national holiday.
     *
     * @param date the calendar date
     * @return whether it is a business day
     * @throws IllegalArgumentException when {@code date} is {@code null} or out of 1950 to 9999
     */
    public static boolean isBusinessDay(LocalDate date) {
        return isBusinessDay(date, BusinessDayOptions.defaults());
    }

    /**
     * True when {@code date} is a business day: Monday to Friday, not a national holiday, not a
     * state holiday of {@code options.uf()} and, with {@code options.optional()}, not a federal
     * optional day off.
     *
     * @param date the calendar date
     * @param options the state and whether optional days off close
     * @return whether it is a business day
     * @throws IllegalArgumentException when {@code date} is {@code null} or out of 1950 to 9999, or
     *     the state is unknown
     */
    public static boolean isBusinessDay(LocalDate date, BusinessDayOptions options) {
        return isOpen(checkDate(date), options);
    }

    /**
     * True when {@code date}, a {@code yyyy-mm-dd} string, is a business day.
     *
     * @param date the calendar date as {@code yyyy-mm-dd}
     * @return whether it is a business day
     * @throws IllegalArgumentException when {@code date} is not a {@code yyyy-mm-dd} calendar date
     *     from 1950 to 9999
     */
    public static boolean isBusinessDay(String date) {
        return isBusinessDay(date, BusinessDayOptions.defaults());
    }

    /**
     * True when {@code date}, a {@code yyyy-mm-dd} string, is a business day, with the rules of
     * {@link #isBusinessDay(LocalDate, BusinessDayOptions)}.
     *
     * @param date the calendar date as {@code yyyy-mm-dd}
     * @param options the state and whether optional days off close
     * @return whether it is a business day
     * @throws IllegalArgumentException when {@code date} is not a {@code yyyy-mm-dd} calendar date
     *     from 1950 to 9999, or the state is unknown
     */
    public static boolean isBusinessDay(String date, BusinessDayOptions options) {
        return isOpen(parseDate(date), options);
    }

    /**
     * The date {@code amount} business days after {@code date} (before it when {@code amount} is
     * negative); {@code date} itself is never counted, so {@code amount} 0 returns {@code date}.
     *
     * @param date the calendar date
     * @param amount how many business days to walk
     * @return the date reached
     * @throws IllegalArgumentException when {@code date} is {@code null} or the walk leaves 1950 to
     *     9999
     */
    public static LocalDate addBusinessDays(LocalDate date, int amount) {
        return addBusinessDays(date, amount, BusinessDayOptions.defaults());
    }

    /**
     * The date {@code amount} business days after {@code date} (before it when {@code amount} is
     * negative), with the rules of {@link #isBusinessDay(LocalDate, BusinessDayOptions)}; {@code
     * date} itself is never counted, so {@code amount} 0 returns {@code date}.
     *
     * @param date the calendar date
     * @param amount how many business days to walk
     * @param options the state and whether optional days off close
     * @return the date reached
     * @throws IllegalArgumentException when {@code date} is {@code null}, the walk leaves 1950 to
     *     9999 or the state is unknown
     */
    public static LocalDate addBusinessDays(
            LocalDate date, int amount, BusinessDayOptions options) {
        return walk(checkDate(date), amount, options);
    }

    /**
     * The date {@code amount} business days after {@code date}, a {@code yyyy-mm-dd} string.
     *
     * @param date the calendar date as {@code yyyy-mm-dd}
     * @param amount how many business days to walk
     * @return the date reached
     * @throws IllegalArgumentException when {@code date} is not a {@code yyyy-mm-dd} calendar date
     *     from 1950 to 9999, or the walk leaves those years
     */
    public static LocalDate addBusinessDays(String date, int amount) {
        return addBusinessDays(date, amount, BusinessDayOptions.defaults());
    }

    /**
     * The date {@code amount} business days after {@code date}, a {@code yyyy-mm-dd} string, with
     * the rules of {@link #isBusinessDay(LocalDate, BusinessDayOptions)}.
     *
     * @param date the calendar date as {@code yyyy-mm-dd}
     * @param amount how many business days to walk
     * @param options the state and whether optional days off close
     * @return the date reached
     * @throws IllegalArgumentException when {@code date} is not a {@code yyyy-mm-dd} calendar date
     *     from 1950 to 9999, the walk leaves those years or the state is unknown
     */
    public static LocalDate addBusinessDays(String date, int amount, BusinessDayOptions options) {
        return walk(parseDate(date), amount, options);
    }

    /**
     * Business days from {@code start} to {@code end}: walks from {@code start} towards {@code end}
     * and counts the business days it steps on, leaving {@code start} out and counting {@code end}.
     * The count is negative when {@code end} comes before {@code start}, so {@code
     * businessDaysBetween(d, addBusinessDays(d, n))} is {@code n} for any {@code n}.
     *
     * @param start the first date, not counted
     * @param end the last date, counted
     * @return the signed count
     * @throws IllegalArgumentException when a date is {@code null} or out of 1950 to 9999
     */
    public static int businessDaysBetween(LocalDate start, LocalDate end) {
        return businessDaysBetween(start, end, BusinessDayOptions.defaults());
    }

    /**
     * Business days from {@code start} to {@code end}, with the rules of {@link
     * #isBusinessDay(LocalDate, BusinessDayOptions)}.
     *
     * @param start the first date, not counted
     * @param end the last date, counted
     * @param options the state and whether optional days off close
     * @return the signed count
     * @throws IllegalArgumentException when a date is {@code null} or out of 1950 to 9999, or the
     *     state is unknown
     */
    public static int businessDaysBetween(
            LocalDate start, LocalDate end, BusinessDayOptions options) {
        return count(checkDate(start), checkDate(end), options);
    }

    /**
     * Business days from {@code start} to {@code end}, both {@code yyyy-mm-dd} strings.
     *
     * @param start the first date, not counted
     * @param end the last date, counted
     * @return the signed count
     * @throws IllegalArgumentException when a date is not a {@code yyyy-mm-dd} calendar date from
     *     1950 to 9999
     */
    public static int businessDaysBetween(String start, String end) {
        return businessDaysBetween(start, end, BusinessDayOptions.defaults());
    }

    /**
     * Business days from {@code start} to {@code end}, both {@code yyyy-mm-dd} strings, with the
     * rules of {@link #isBusinessDay(LocalDate, BusinessDayOptions)}.
     *
     * @param start the first date, not counted
     * @param end the last date, counted
     * @param options the state and whether optional days off close
     * @return the signed count
     * @throws IllegalArgumentException when a date is not a {@code yyyy-mm-dd} calendar date from
     *     1950 to 9999, or the state is unknown
     */
    public static int businessDaysBetween(String start, String end, BusinessDayOptions options) {
        return count(parseDate(start), parseDate(end), options);
    }

    /**
     * The first business day after {@code date} (the date itself is not included).
     *
     * @param date the calendar date
     * @return the next business day
     * @throws IllegalArgumentException when {@code date} is {@code null} or the walk leaves 1950 to
     *     9999
     */
    public static LocalDate nextBusinessDay(LocalDate date) {
        return addBusinessDays(date, 1);
    }

    /**
     * The first business day after {@code date}, with the rules of {@link #isBusinessDay(LocalDate,
     * BusinessDayOptions)}.
     *
     * @param date the calendar date
     * @param options the state and whether optional days off close
     * @return the next business day
     * @throws IllegalArgumentException when {@code date} is {@code null}, the walk leaves 1950 to
     *     9999 or the state is unknown
     */
    public static LocalDate nextBusinessDay(LocalDate date, BusinessDayOptions options) {
        return addBusinessDays(date, 1, options);
    }

    /**
     * The first business day after {@code date}, a {@code yyyy-mm-dd} string.
     *
     * @param date the calendar date as {@code yyyy-mm-dd}
     * @return the next business day
     * @throws IllegalArgumentException when {@code date} is not a {@code yyyy-mm-dd} calendar date
     *     from 1950 to 9999, or the walk leaves those years
     */
    public static LocalDate nextBusinessDay(String date) {
        return addBusinessDays(date, 1);
    }

    /**
     * The first business day after {@code date}, a {@code yyyy-mm-dd} string, with the rules of
     * {@link #isBusinessDay(LocalDate, BusinessDayOptions)}.
     *
     * @param date the calendar date as {@code yyyy-mm-dd}
     * @param options the state and whether optional days off close
     * @return the next business day
     * @throws IllegalArgumentException when {@code date} is not a {@code yyyy-mm-dd} calendar date
     *     from 1950 to 9999, the walk leaves those years or the state is unknown
     */
    public static LocalDate nextBusinessDay(String date, BusinessDayOptions options) {
        return addBusinessDays(date, 1, options);
    }

    private static LocalDate walk(LocalDate date, int amount, BusinessDayOptions options) {
        Objects.requireNonNull(options, "options");
        LocalDate day = date;
        int step = Integer.signum(amount);
        for (long left = Math.abs((long) amount); left > 0; ) {
            day = day.plusDays(step);
            if (isOpen(day, options)) {
                left--;
            }
        }
        return day;
    }

    private static int count(LocalDate start, LocalDate last, BusinessDayOptions options) {
        Objects.requireNonNull(options, "options");
        LocalDate day = start;
        int step = last.isAfter(start) ? 1 : -1;
        int count = 0;
        while (!day.equals(last)) {
            day = day.plusDays(step);
            if (isOpen(day, options)) {
                count += step;
            }
        }
        return count;
    }

    /** Monday to Friday and not a holiday. */
    private static boolean isOpen(LocalDate day, BusinessDayOptions options) {
        DayOfWeek weekday = day.getDayOfWeek();
        if (weekday == DayOfWeek.SATURDAY || weekday == DayOfWeek.SUNDAY) {
            return false;
        }
        return !Feriados.isHoliday(
                day,
                HolidayOptions.defaults().withUf(options.uf()).withOptional(options.optional()));
    }

    /** {@code date}, checked: not {@code null}, from 1950 to 9999. */
    private static LocalDate checkDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("Expected a yyyy-mm-dd string or a LocalDate.");
        }
        return checkYear(date);
    }

    /** Reads a {@code yyyy-mm-dd} calendar date, from 1950 to 9999. */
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

    /** {@code date}, when its year is from 1950 to 9999. */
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
