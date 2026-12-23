<?php

declare(strict_types=1);

namespace Capibr\DiasUteis;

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
    /** First and last years capibr/feriados knows. */
    public const MIN_YEAR = 1950;
    public const MAX_YEAR = 9999;

    /**
     * Reads a calendar date from a Y-m-d string or a DateTimeInterface (its own year, month and
     * day) and returns its day number (days since 1970-01-01).
     */
    public static function toDayNumber(string|DateTimeInterface $value): int
    {
        $text = $value instanceof DateTimeInterface ? $value->format('Y-m-d') : $value;
        if (preg_match('/^\d{4}-\d{2}-\d{2}$/D', $text) !== 1) {
            throw new InvalidArgumentException(sprintf('Expected a date as Y-m-d, got "%s".', $text));
        }
        [$year, $month, $day] = array_map(intval(...), explode('-', $text));
        if ($month < 1 || $month > 12 || $day < 1 || $day > self::daysInMonth($year, $month)) {
            throw new InvalidArgumentException(sprintf('%s is not a calendar date.', $text));
        }
        if ($year < self::MIN_YEAR || $year > self::MAX_YEAR) {
            throw new InvalidArgumentException(sprintf(
                'The year must be between %d and %d, got %d.',
                self::MIN_YEAR,
                self::MAX_YEAR,
                $year,
            ));
        }
        return intdiv((new DateTimeImmutable(sprintf('%04d-%02d-%02d UTC', $year, $month, $day)))->getTimestamp(), 86400);
    }

    /** The Y-m-d date of a day number from year 1000 to 9999. */
    public static function toIsoDate(int $dayNumber): string
    {
        return (new DateTimeImmutable('@' . $dayNumber * 86400))->format('Y-m-d');
    }

    /** Day of the week of a day number: 0 is Sunday, 6 is Saturday. */
    public static function weekday(int $dayNumber): int
    {
        return (int) (new DateTimeImmutable('@' . $dayNumber * 86400))->format('w');
    }

    private static function daysInMonth(int $year, int $month): int
    {
        if ($month === 2) {
            return $year % 4 === 0 && ($year % 100 !== 0 || $year % 400 === 0) ? 29 : 28;
        }

        return $month === 4 || $month === 6 || $month === 9 || $month === 11 ? 30 : 31;
    }
}
