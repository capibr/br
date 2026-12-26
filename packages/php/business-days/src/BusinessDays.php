<?php

declare(strict_types=1);

namespace Capibr\BusinessDays;

use Capibr\Holidays\Holidays;
use Capibr\Holidays\HolidayType;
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
        return self::calendar($uf, $optional)(Dates::toDayNumber($date));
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
        $isOpen = self::calendar($uf, $optional);
        for ($left = abs($amount); $left > 0;) {
            $day += $step;
            if ($isOpen($day)) {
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
        $isOpen = self::calendar($uf, $optional);
        $count = 0;
        while ($day !== $last) {
            $day += $step;
            if ($isOpen($day)) {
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

    /**
     * Diz se um número de dia é dia útil sob $uf e $optional. Os dias fechados de cada ano saem
     * de uma só chamada a Holidays::holidays() por ano, guardada enquanto a closure vive (uma
     * chamada de addBusinessDays() ou businessDaysBetween()), para que intervalos de milhares de
     * anos não recalculem as regras de feriado a cada dia. Fora do intervalo de anos do
     * capibr/holidays, Holidays::holidays() lança a exceção, como antes.
     *
     * @return \Closure(int): bool
     */
    private static function calendar(?string $uf, bool $optional): \Closure
    {
        /** @var array<string, array<string, true>> $closed */
        $closed = [];

        return static function (int $day) use ($uf, $optional, &$closed): bool {
            $weekday = Dates::weekday($day);
            if ($weekday === 0 || $weekday === 6) {
                return false;
            }
            $date = Dates::toIsoDate($day);
            // O ano é tudo antes do último '-m-d' (o ano 10000 tem cinco dígitos).
            $year = substr($date, 0, -6);
            if (!isset($closed[$year])) {
                $closed[$year] = [];
                foreach (Holidays::holidays((int) $year, $uf) as $holiday) {
                    if ($optional || $holiday->type !== HolidayType::Optional) {
                        $closed[$year][$holiday->date] = true;
                    }
                }
            }

            return !isset($closed[$year][$date]);
        };
    }
}
