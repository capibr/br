<?php

declare(strict_types=1);

namespace Capibr\Feriados;

/**
 * National: a national holiday (feriado nacional); State: a state holiday (feriado estadual);
 * Optional: a federal optional day off (ponto facultativo), which is not a holiday.
 */
enum HolidayType: string
{
    case National = 'national';
    case State = 'state';
    case Optional = 'optional';

    /** When two entries fall on the same date, the lower rank wins. */
    public function rank(): int
    {
        return match ($this) {
            self::National => 0,
            self::State => 1,
            self::Optional => 2,
        };
    }
}
