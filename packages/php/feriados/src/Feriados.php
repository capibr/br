<?php

declare(strict_types=1);

namespace Capibr\Feriados;

use DateTimeInterface;
use InvalidArgumentException;
use OutOfRangeException;

/**
 * National and state holidays of Brazil and the federal optional days off (pontos
 * facultativos), for the years 1950 to 9999. Dates are calendar dates (Y-m-d): no time of day
 * and no time zone.
 */
final class Feriados
{
    /** The 26 states and the Federal District, in alphabetical order. */
    public const UFS = [
        'AC', 'AL', 'AM', 'AP', 'BA', 'CE', 'DF', 'ES', 'GO', 'MA', 'MG', 'MS', 'MT', 'PA',
        'PB', 'PE', 'PI', 'PR', 'RJ', 'RN', 'RO', 'RR', 'RS', 'SC', 'SE', 'SP', 'TO',
    ];

    /**
     * Every holiday and optional day off of $year, sorted by date: the national ones, plus the
     * state ones of $uf when given. One entry per date: when two rules fall on the same day, a
     * national holiday beats a state one, which beats an optional day off; between two of the
     * same type, the one listed first in the rules wins.
     *
     * @return list<Holiday>
     */
    public static function holidays(int $year, ?string $uf = null): array
    {
        Dates::assertYear($year);
        $uf = self::normalizeUf($uf);
        [$easterMonth, $easterDay] = Dates::easter($year);
        $easter = Dates::toDayNumber($year, $easterMonth, $easterDay);
        $found = [];
        foreach (Rules::ALL as $rule) {
            if ($year < $rule['since'] || ($rule['uf'] !== null && $rule['uf'] !== $uf)) {
                continue;
            }
            $day = $rule['easter'] === null
                ? Dates::toDayNumber($year, $rule['month'], $rule['day'])
                : $easter + $rule['easter'];
            $type = HolidayType::from($rule['type']);
            $date = Dates::format(...Dates::fromDayNumber($day));
            $found[] = [
                'holiday' => new Holiday($date, $rule['name'], $type, $rule['uf'], $rule['law']),
                'day' => $day,
                'rank' => $type->rank(),
            ];
        }
        // usort() is stable since PHP 8.0, so equal entries keep the order of the rules.
        usort($found, static fn (array $a, array $b): int => [$a['day'], $a['rank']] <=> [$b['day'], $b['rank']]);
        $result = [];
        $last = null;
        foreach ($found as ['holiday' => $holiday]) {
            if ($holiday->date !== $last) {
                $result[] = $holiday;
                $last = $holiday->date;
            }
        }

        return $result;
    }

    /**
     * True when $date (a Y-m-d string or a DateTimeInterface, read as a calendar date) is a
     * national holiday, or a state holiday of $uf. Optional days off count only with $optional.
     */
    public static function isHoliday(string|DateTimeInterface $date, ?string $uf = null, bool $optional = false): bool
    {
        [$year, $month, $day] = Dates::parse($date);
        $iso = Dates::format($year, $month, $day);
        foreach (self::holidays($year, $uf) as $holiday) {
            if ($holiday->date === $iso && self::counts($holiday, $optional)) {
                return true;
            }
        }

        return false;
    }

    /**
     * The first holiday after $date (the date itself is not included), with the same rules as
     * isHoliday(). Throws OutOfRangeException when there is none up to the year 9999.
     */
    public static function nextHoliday(string|DateTimeInterface $date, ?string $uf = null, bool $optional = false): Holiday
    {
        [$year, $month, $day] = Dates::parse($date);
        $iso = Dates::format($year, $month, $day);
        for (; $year <= Dates::MAX_YEAR; $year++) {
            foreach (self::holidays($year, $uf) as $holiday) {
                if ($holiday->date > $iso && self::counts($holiday, $optional)) {
                    return $holiday;
                }
            }
        }

        throw new OutOfRangeException(sprintf('No holiday after %s up to the year %d.', $iso, Dates::MAX_YEAR));
    }

    /** Easter Sunday of $year as Y-m-d (years 1950 to 9999). */
    public static function easter(int $year): string
    {
        Dates::assertYear($year);

        return Dates::format($year, ...Dates::easter($year));
    }

    private static function counts(Holiday $holiday, bool $optional): bool
    {
        return $holiday->type !== HolidayType::Optional || $optional;
    }

    /**
     * Reads a state code: surrounding whitespace (what trim() removes) and the case of ASCII
     * letters are ignored. null means no state.
     */
    private static function normalizeUf(?string $value): ?string
    {
        if ($value === null) {
            return null;
        }
        $code = strtoupper(trim($value));
        // UFS holds letters only, so a loose comparison is a plain string comparison.
        if (!in_array($code, self::UFS)) {
            throw new InvalidArgumentException(sprintf('Unknown UF "%s".', $value));
        }

        return $code;
    }
}
