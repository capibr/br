<?php

declare(strict_types=1);

namespace Capibr\BusinessDays;

use Capibr\Holidays\Holidays;
use DateTimeInterface;

/**
 * Dias úteis no Brasil: de segunda a sexta, exceto os feriados nacionais, os feriados
 * estaduais de $uf e, com $optional, os pontos facultativos federais. As datas são datas de
 * calendário (Y-m-d), anos de 1950 a 9999.
 *
 * Funções estáticas que espelham as do TypeScript:
 *
 * | PHP                                                       | TypeScript                                       |
 * | --------------------------------------------------------- | ------------------------------------------------ |
 * | `BusinessDays::isBusinessDay($date, $uf, $optional)`         | `isBusinessDay(date, { uf, optional })`          |
 * | `BusinessDays::addBusinessDays($date, $n, $uf, $optional)`   | `addBusinessDays(date, n, { uf, optional })`     |
 * | `BusinessDays::businessDaysBetween($a, $b, $uf, $optional)`  | `businessDaysBetween(a, b, { uf, optional })`    |
 * | `BusinessDays::nextBusinessDay($date, $uf, $optional)`       | `nextBusinessDay(date, { uf, optional })`        |
 *
 * @api
 */
final class BusinessDays
{
    /** True quando $date (uma string Y-m-d ou um DateTimeInterface) é dia útil. */
    public static function isBusinessDay(string|DateTimeInterface $date, ?string $uf = null, bool $optional = false): bool
    {
        return self::isOpen(Dates::toDayNumber($date), $uf, $optional);
    }

    /**
     * A data $amount dias úteis depois de $date (antes dela quando $amount é negativo); a própria
     * $date nunca é contada, então $amount 0 devolve $date sem alteração.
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
     * Dias úteis de $start a $end: anda de $start em direção a $end e conta os dias úteis em que
     * pisa, deixando $start de fora e contando $end. A contagem é negativa quando $end vem antes
     * de $start. Assim, businessDaysBetween($d, addBusinessDays($d, $n)) é $n para qualquer $n.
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

    /** O primeiro dia útil depois de $date (a própria data não entra). */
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

        return !Holidays::isHoliday(Dates::toIsoDate($day), $uf, $optional);
    }
}
