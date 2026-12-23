<?php

declare(strict_types=1);

namespace Capibr\Feriados;

use DateTimeImmutable;

/**
 * Um feriado ou ponto facultativo numa data de calendário.
 *
 * @api
 */
final class Holiday
{
    /**
     * @param string $date A data de calendário, Y-m-d.
     * @param string|null $uf O estado de um feriado estadual; null nos nacionais.
     * @param string $law O fundamento legal, como a fonte oficial o nomeia.
     */
    public function __construct(
        public readonly string $date,
        public readonly string $name,
        public readonly HolidayType $type,
        public readonly ?string $uf,
        public readonly string $law,
    ) {
    }

    /** A data à meia-noite no fuso horário padrão (a data de calendário não muda). */
    public function dateTime(): DateTimeImmutable
    {
        return new DateTimeImmutable($this->date);
    }
}
