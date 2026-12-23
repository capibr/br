<?php

declare(strict_types=1);

namespace Capibr\DiasUteis;

use Capibr\Feriados\Feriados;
use DateTimeInterface;

/**
 * Business days in Brazil: Monday to Friday, except the national holidays, the state holidays
 * of $uf and, with $optional, the federal optional days off (pontos facultativos). Dates are
 * calendar dates (Y-m-d), years 1950 to 9999.
 */
final class DiasUteis
{
    /** True when $date (a Y-m-d string or a DateTimeInterface) is a business day. */
    public static function isBusinessDay(string|DateTimeInterface $date, ?string $uf = null, bool $optional = false): bool
    {
        return self::isOpen(Dates::toDayNumber($date), $uf, $optional);
    }

    /**
     * The date $amount business days after $date (before it when $amount is negative); $date
     * itself is never counted, so $amount 0 returns $date unchanged.
     */
    public static function addBusinessDays(
        string|DateTimeInterface $date,
        int $amount,
        ?string $uf = null,
        bool $optional = false,
    ): string {
        $day = Dates::toDayNumber($date);
        $step = $amount <=> 0;
        for ($left = abs($amount); $left > 0;) {
            $day += $step;
            if (self::isOpen($day, $uf, $optional)) {
                $left--;
            }
        }

        return Dates::toIsoDate($day);
    }

    /**
     * Business days from $start to $end: walks from $start towards $end and counts the business
     * days it steps on, leaving $start out and counting $end. The count is negative when $end
     * comes before $start. So businessDaysBetween($d, addBusinessDays($d, $n)) is $n for any $n.
     */
    public static function businessDaysBetween(
        string|DateTimeInterface $start,
        string|DateTimeInterface $end,
        ?string $uf = null,
        bool $optional = false,
    ): int {
        $last = Dates::toDayNumber($end);
        $day = Dates::toDayNumber($start);
        $step = $last <=> $day;
        $count = 0;
        while ($day !== $last) {
            $day += $step;
            if (self::isOpen($day, $uf, $optional)) {
                $count += $step;
            }
        }

        return $count;
    }

    /** The first business day after $date (the date itself is not included). */
    public static function nextBusinessDay(string|DateTimeInterface $date, ?string $uf = null, bool $optional = false): string
    {
        return self::addBusinessDays($date, 1, $uf, $optional);
    }

    private static function isOpen(int $day, ?string $uf, bool $optional): bool
    {
        $weekday = Dates::weekday($day);
        if ($weekday === 0 || $weekday === 6) {
            return false;
        }

        return !Feriados::isHoliday(Dates::toIsoDate($day), $uf, $optional);
    }
}
