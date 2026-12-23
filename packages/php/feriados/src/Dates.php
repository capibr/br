<?php

declare(strict_types=1);

namespace Capibr\Feriados;

use DateTimeImmutable;
use DateTimeInterface;
use InvalidArgumentException;

/**
 * Calendar dates as integers (days since 1970-01-01, in UTC), so no time zone can move a date.
 *
 * @internal
 */
final class Dates
{
    /** First year with a full calendar under Lei nº 662/1949, the base of the national holidays. */
    public const MIN_YEAR = 1950;

    /** Last year a Y-m-d date can hold. */
    public const MAX_YEAR = 9999;

    public static function isLeapYear(int $year): bool
    {
        return $year % 4 === 0 && ($year % 100 !== 0 || $year % 400 === 0);
    }

    public static function daysInMonth(int $year, int $month): int
    {
        if ($month === 2) {
            return self::isLeapYear($year) ? 29 : 28;
        }

        return $month === 4 || $month === 6 || $month === 9 || $month === 11 ? 30 : 31;
    }

    public static function assertYear(int $year): void
    {
        if ($year < self::MIN_YEAR || $year > self::MAX_YEAR) {
            throw new InvalidArgumentException(sprintf(
                'The year must be between %d and %d, got %d.',
                self::MIN_YEAR,
                self::MAX_YEAR,
                $year,
            ));
        }
    }

    /**
     * Reads a calendar date from a Y-m-d string or a DateTimeInterface, which is read with its
     * own year, month and day (format('Y-m-d') in its own time zone).
     *
     * @return array{int, int, int} year, month and day
     */
    public static function parse(string|DateTimeInterface $value): array
    {
        $text = $value instanceof DateTimeInterface ? $value->format('Y-m-d') : $value;
        if (preg_match('/^\d{4}-\d{2}-\d{2}$/D', $text) !== 1) {
            throw new InvalidArgumentException(sprintf('Expected a date as Y-m-d, got "%s".', $text));
        }
        [$year, $month, $day] = array_map(intval(...), explode('-', $text));
        if ($month < 1 || $month > 12 || $day < 1 || $day > self::daysInMonth($year, $month)) {
            throw new InvalidArgumentException(sprintf('%s is not a calendar date.', $text));
        }
        self::assertYear($year);

        return [$year, $month, $day];
    }

    public static function format(int $year, int $month, int $day): string
    {
        return sprintf('%04d-%02d-%02d', $year, $month, $day);
    }

    /** Days since 1970-01-01 of a date of the proleptic Gregorian calendar, in UTC. */
    public static function toDayNumber(int $year, int $month, int $day): int
    {
        return intdiv((new DateTimeImmutable(sprintf('%04d-%02d-%02d UTC', $year, $month, $day)))->getTimestamp(), 86400);
    }

    /**
     * The inverse of toDayNumber().
     *
     * @return array{int, int, int} year, month and day
     */
    public static function fromDayNumber(int $dayNumber): array
    {
        $date = new DateTimeImmutable('@' . $dayNumber * 86400);

        return [(int) $date->format('Y'), (int) $date->format('n'), (int) $date->format('j')];
    }

    /**
     * Easter Sunday of the Gregorian calendar: the "anonymous Gregorian algorithm" in Jean Meeus,
     * Astronomical Algorithms, 2nd ed., chapter 8, with its two steps f = (b + 8) / 25 and
     * g = (b - f + 1) / 3 folded into the equivalent g = (8b + 13) / 25.
     *
     * @return array{int, int} month and day
     */
    public static function easter(int $year): array
    {
        $a = $year % 19;
        $b = intdiv($year, 100);
        $c = $year % 100;
        $d = intdiv($b, 4);
        $e = $b % 4;
        $g = intdiv(8 * $b + 13, 25);
        $h = (19 * $a + $b - $d - $g + 15) % 30;
        $i = intdiv($c, 4);
        $k = $c % 4;
        $l = (32 + 2 * $e + 2 * $i - $h - $k) % 7;
        $m = intdiv($a + 11 * $h + 22 * $l, 451);
        $n = $h + $l - 7 * $m + 114;

        return [intdiv($n, 31), $n % 31 + 1];
    }
}
