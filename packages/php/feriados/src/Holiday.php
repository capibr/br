<?php

declare(strict_types=1);

namespace Capibr\Feriados;

use DateTimeImmutable;

/** A holiday or optional day off on one calendar date. */
final class Holiday
{
    /**
     * @param string $date The calendar date, Y-m-d.
     * @param string|null $uf The state of a state holiday; null for the national ones.
     * @param string $law The legal basis, as the official source names it.
     */
    public function __construct(
        public readonly string $date,
        public readonly string $name,
        public readonly HolidayType $type,
        public readonly ?string $uf,
        public readonly string $law,
    ) {
    }

    /** The date at midnight in the default time zone (the calendar date does not change). */
    public function dateTime(): DateTimeImmutable
    {
        return new DateTimeImmutable($this->date);
    }
}
