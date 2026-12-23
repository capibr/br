<?php

declare(strict_types=1);

namespace Capibr\Gerador;

/**
 * Calendar dates as whole days since 1970-01-01 (UTC), the form the generators draw on.
 *
 * @internal
 */
final class Dates
{
    private const DAY_SECONDS = 86400;

    /** Today, in UTC. */
    public static function today(): int
    {
        return intdiv(time(), self::DAY_SECONDS);
    }

    /**
     * Reads an ISO date (YYYY-MM-DD) of a real calendar day from year 1900 on.
     *
     * @throws \InvalidArgumentException When $value is not such a date.
     */
    public static function parse(string $value): int
    {
        $parts = explode('-', $value);
        if (count($parts) === 3) {
            [$year, $month, $day] = array_map('intval', $parts);
            $days = self::fromCivil($year, $month, $day);
            // The ISO form of the day read must give back the input: that rejects other shapes
            // ('2026-1-01') and days that do not exist ('2026-02-30').
            if ($year >= 1900 && self::toIso($days) === $value) {
                return $days;
            }
        }

        throw new \InvalidArgumentException(
            'gerador: the reference date must be a YYYY-MM-DD date from 1900 on, got "' . $value . '"',
        );
    }

    /** The ISO form (YYYY-MM-DD) of a day. */
    public static function toIso(int $days): string
    {
        return self::at($days)->format('Y-m-d');
    }

    /** The year of a day. */
    public static function yearOf(int $days): int
    {
        return (int) self::at($days)->format('Y');
    }

    /** The same month and day $years years earlier; 29 February becomes the 28th when needed. */
    public static function minusYears(int $days, int $years): int
    {
        $date = self::at($days);
        $year = (int) $date->format('Y') - $years;
        $month = (int) $date->format('n');
        $lastDay = (int) (new \DateTimeImmutable('@0'))->setDate($year, $month, 1)->format('t');

        return self::fromCivil($year, $month, min((int) $date->format('j'), $lastDay));
    }

    /** The day of a year, month and day; out-of-range months and days carry over. */
    private static function fromCivil(int $year, int $month, int $day): int
    {
        return intdiv((new \DateTimeImmutable('@0'))->setDate($year, $month, $day)->getTimestamp(), self::DAY_SECONDS);
    }

    private static function at(int $days): \DateTimeImmutable
    {
        return new \DateTimeImmutable('@' . ($days * self::DAY_SECONDS));
    }
}
