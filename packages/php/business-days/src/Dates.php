<?php

declare(strict_types=1);

namespace Capibr\BusinessDays;

use DateTimeImmutable;
use DateTimeInterface;
use InvalidArgumentException;

/**
 * Datas de calendário como inteiros (dias desde 1970-01-01, em UTC), para que nenhum fuso
 * horário possa mover uma data.
 *
 * @internal
 */
final class Dates
{
    /** Primeiro e último anos que o capibr/holidays conhece. */
    public const MIN_YEAR = 1950;
    public const MAX_YEAR = 9999;

    /**
     * Lê uma data de calendário de uma string Y-m-d ou de um DateTimeInterface (o próprio ano,
     * mês e dia) e devolve o número do dia (dias desde 1970-01-01).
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

    /** A data Y-m-d de um número de dia, do ano 1000 ao 9999. */
    public static function toIsoDate(int $dayNumber): string
    {
        return (new DateTimeImmutable('@' . $dayNumber * 86400))->format('Y-m-d');
    }

    /**
     * Dia da semana de um número de dia: 0 é domingo, 6 é sábado. O dia 0 (1970-01-01) foi uma
     * quinta-feira (4); o resto em PHP leva o sinal do dividendo, então os dias antes de 1970
     * dão um resto de -6 a 0, que o + 11 traz de volta para 0 a 6.
     */
    public static function weekday(int $dayNumber): int
    {
        return ($dayNumber % 7 + 11) % 7;
    }

    private static function daysInMonth(int $year, int $month): int
    {
        if ($month === 2) {
            return $year % 4 === 0 && ($year % 100 !== 0 || $year % 400 === 0) ? 29 : 28;
        }

        return $month === 4 || $month === 6 || $month === 9 || $month === 11 ? 30 : 31;
    }
}
