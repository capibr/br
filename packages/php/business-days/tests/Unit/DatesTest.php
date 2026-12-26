<?php

declare(strict_types=1);

use Capibr\BusinessDays\Dates;

it('knows its year range', function () {
    expect([Dates::MIN_YEAR, Dates::MAX_YEAR])->toBe([1950, 9999]);
});

it('reads Y-m-d strings and DateTimeInterface values into day numbers', function () {
    expect(Dates::toDayNumber('1970-01-01'))->toBe(0)
        ->and(Dates::toDayNumber('2000-03-01'))->toBe(11017)
        ->and(Dates::toDayNumber('2000-02-29'))->toBe(11016)
        ->and(Dates::toDayNumber('1950-01-01'))->toBe(-7305)
        ->and(Dates::toDayNumber('9999-12-31'))->toBe(2932896)
        ->and(Dates::toDayNumber(new DateTimeImmutable('2026-04-21 23:59', new DateTimeZone('America/Cuiaba'))))
        ->toBe(Dates::toDayNumber('2026-04-21'));
});

it('checks the month length, leap years included', function () {
    $lengths = [31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31];
    foreach ($lengths as $i => $length) {
        $month = sprintf('%02d', $i + 1);
        Dates::toDayNumber("2023-{$month}-{$length}");
        $next = $length + 1;
        expect(fn () => Dates::toDayNumber("2023-{$month}-{$next}"))
            ->toThrow(InvalidArgumentException::class, "2023-{$month}-{$next} is not a calendar date.");
    }
    expect(Dates::toDayNumber('2024-02-29'))->toBe(19782)
        ->and(Dates::toDayNumber('2000-02-29'))->toBe(11016)
        ->and(fn () => Dates::toDayNumber('2100-02-29'))->toThrow(InvalidArgumentException::class)
        ->and(fn () => Dates::toDayNumber('2024-02-30'))->toThrow(InvalidArgumentException::class)
        ->and(fn () => Dates::toDayNumber('2026-00-01'))->toThrow(InvalidArgumentException::class)
        ->and(fn () => Dates::toDayNumber('2026-13-01'))->toThrow(InvalidArgumentException::class)
        ->and(fn () => Dates::toDayNumber('2026-01-00'))->toThrow(InvalidArgumentException::class);
});

it('rejects anything else', function () {
    expect(fn () => Dates::toDayNumber('2026-1-01'))
        ->toThrow(InvalidArgumentException::class, 'Expected a date as Y-m-d, got "2026-1-01".')
        ->and(fn () => Dates::toDayNumber('x2026-01-01'))->toThrow(InvalidArgumentException::class)
        ->and(fn () => Dates::toDayNumber('2026-01-01x'))->toThrow(InvalidArgumentException::class)
        ->and(fn () => Dates::toDayNumber("2026-01-01\n"))->toThrow(InvalidArgumentException::class)
        ->and(fn () => Dates::toDayNumber('1949-12-31'))
        ->toThrow(InvalidArgumentException::class, 'The year must be between 1950 and 9999, got 1949.')
        ->and(fn () => Dates::toDayNumber(new DateTimeImmutable('1949-12-31')))->toThrow(InvalidArgumentException::class)
        ->and(Dates::toDayNumber('1950-01-01'))->toBe(-7305);
});

it('writes day numbers back as dates, for a whole 400-year cycle', function () {
    expect(Dates::toIsoDate(0))->toBe('1970-01-01')
        ->and(Dates::toIsoDate(11016))->toBe('2000-02-29')
        ->and(Dates::toIsoDate(2932896))->toBe('9999-12-31')
        ->and(Dates::toIsoDate(2932897))->toBe('10000-01-01');
    $start = Dates::toDayNumber('2000-01-01');
    $wrong = [];
    for ($n = $start; $n < $start + 146097; $n++) {
        $iso = Dates::toIsoDate($n);
        if (Dates::toDayNumber($iso) !== $n || gmdate('Y-m-d', $n * 86400) !== $iso) {
            $wrong[] = $n;
        }
    }
    expect($wrong)->toBe([]);
});

it('gives the day of the week, before and after 1970', function () {
    expect(Dates::weekday(Dates::toDayNumber('2026-12-27')))->toBe(0)
        ->and(Dates::weekday(Dates::toDayNumber('2026-12-23')))->toBe(3)
        ->and(Dates::weekday(Dates::toDayNumber('1969-12-27')))->toBe(6)
        ->and(Dates::weekday(Dates::toDayNumber('1969-12-28')))->toBe(0);
    $wrong = [];
    for ($n = -8000; $n < 8000; $n++) {
        if (Dates::weekday($n) !== (int) gmdate('w', $n * 86400)) {
            $wrong[] = $n;
        }
    }
    expect($wrong)->toBe([]);
});
