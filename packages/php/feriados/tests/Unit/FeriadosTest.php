<?php

declare(strict_types=1);

use Capibr\Feriados\Feriados;
use Capibr\Feriados\Holiday;
use Capibr\Feriados\HolidayType;

/** @param list<Holiday> $list @return list<Holiday> */
function feriadosOn(array $list, string $date): array
{
    return array_values(array_filter($list, fn (Holiday $h) => $h->date === $date));
}

it('lists the national holidays and optional days off of a year, sorted', function () {
    $list = Feriados::holidays(2026);
    $dates = array_map(fn (Holiday $h) => $h->date, $list);
    $sorted = $dates;
    sort($sorted);
    expect($list)->toHaveCount(13)
        ->and($list[0])->toEqual(new Holiday(
            '2026-01-01',
            'Confraternização Universal',
            HolidayType::National,
            null,
            'Lei nº 662/1949, art. 1º (redação da Lei nº 10.607/2002)',
        ))
        ->and($dates)->toBe($sorted);
});

it('adds the holidays of one state only', function () {
    $state = array_values(array_filter(Feriados::holidays(2026, 'SP'), fn (Holiday $h) => $h->type === HolidayType::State));
    expect(array_map(fn (Holiday $h) => $h->uf, $state))->toBe(['SP'])
        ->and(Feriados::holidays(2026, null))->toEqual(Feriados::holidays(2026));
});

it('reads the UF ignoring case and the whitespace trim() removes', function () {
    expect(Feriados::holidays(2026, "\t\n\r\0\x0B sp \x0B\0\r\n\t"))->toEqual(Feriados::holidays(2026, 'SP'))
        ->and(Feriados::holidays(2026, 'Sp'))->toEqual(Feriados::holidays(2026, 'SP'));
});

it('rejects an unknown UF', function () {
    expect(fn () => Feriados::holidays(2026, 'XX'))->toThrow(InvalidArgumentException::class, 'Unknown UF "XX".')
        ->and(fn () => Feriados::holidays(2026, ' '))->toThrow(InvalidArgumentException::class)
        ->and(fn () => Feriados::holidays(2026, 'S P'))->toThrow(InvalidArgumentException::class)
        ->and(fn () => Feriados::holidays(2026, 'ßP'))->toThrow(InvalidArgumentException::class);
});

it('keeps one entry per date: national, then state, then optional, then rule order', function () {
    $ac = feriadosOn(Feriados::holidays(2011, 'AC'), '2011-03-08');
    $y2000 = feriadosOn(Feriados::holidays(2000), '2000-04-21');
    $ap = feriadosOn(Feriados::holidays(2024, 'AP'), '2024-11-20');
    $ap2023 = feriadosOn(Feriados::holidays(2023, 'AP'), '2023-11-20');
    expect($ac)->toHaveCount(1)
        ->and($ac[0]->type)->toBe(HolidayType::State)
        ->and($ac[0]->name)->toBe('Dia Internacional da Mulher')
        ->and($y2000)->toHaveCount(1)
        ->and($y2000[0]->name)->toBe('Paixão de Cristo (Sexta-feira Santa)')
        ->and($ap)->toHaveCount(1)
        ->and($ap[0]->type)->toBe(HolidayType::National)
        ->and($ap2023)->toHaveCount(1)
        ->and($ap2023[0]->uf)->toBe('AP');
});

it('applies each rule from the date its law took effect', function () {
    $es2020 = array_values(array_filter(Feriados::holidays(2020, 'ES'), fn (Holiday $h) => $h->uf === 'ES'));
    expect(array_filter(Feriados::holidays(2019, 'ES'), fn (Holiday $h) => $h->uf === 'ES'))->toBe([])
        ->and(array_map(fn (Holiday $h) => $h->date, $es2020))->toBe(['2020-04-20'])
        ->and(feriadosOn(Feriados::holidays(2024, 'TO'), '2024-08-15'))->toBe([])
        ->and(feriadosOn(Feriados::holidays(2008, 'RJ'), '2008-04-23'))->toHaveCount(1)
        ->and(feriadosOn(Feriados::holidays(2007, 'RJ'), '2007-04-23'))->toBe([]);
});

it('ranks the types', function () {
    expect(HolidayType::National->rank())->toBe(0)
        ->and(HolidayType::State->rank())->toBe(1)
        ->and(HolidayType::Optional->rank())->toBe(2);
});

it('answers isHoliday for national, state and optional days', function () {
    expect(Feriados::isHoliday('2026-04-21'))->toBeTrue()
        ->and(Feriados::isHoliday('2026-04-22'))->toBeFalse()
        ->and(Feriados::isHoliday('2026-02-16'))->toBeFalse()
        ->and(Feriados::isHoliday('2026-02-16', optional: true))->toBeTrue()
        ->and(Feriados::isHoliday('2026-04-21', optional: true))->toBeTrue()
        ->and(Feriados::isHoliday('2026-07-09', 'SP'))->toBeTrue()
        ->and(Feriados::isHoliday('2026-07-09'))->toBeFalse()
        ->and(Feriados::isHoliday(new DateTimeImmutable('2026-12-25 23:30')))->toBeTrue()
        ->and(Feriados::isHoliday(new DateTimeImmutable('2026-12-26 00:30')))->toBeFalse()
        ->and(fn () => Feriados::isHoliday('2026-02-30'))->toThrow(InvalidArgumentException::class);
});

it('finds the next holiday after a date', function () {
    expect(Feriados::nextHoliday('2026-04-20')->date)->toBe('2026-04-21')
        ->and(Feriados::nextHoliday('2026-04-21')->date)->toBe('2026-05-01')
        ->and(Feriados::nextHoliday('2026-12-25')->date)->toBe('2027-01-01')
        ->and(Feriados::nextHoliday(new DateTimeImmutable('2026-12-24'))->date)->toBe('2026-12-25')
        ->and(Feriados::nextHoliday('2026-02-01')->date)->toBe('2026-04-03')
        ->and(Feriados::nextHoliday('2026-02-01', optional: true)->date)->toBe('2026-02-16')
        ->and(Feriados::nextHoliday('2026-07-01', 'SP')->uf)->toBe('SP')
        ->and(Feriados::nextHoliday('2026-07-01')->date)->toBe('2026-09-07')
        ->and(Feriados::nextHoliday('9999-12-24')->date)->toBe('9999-12-25')
        ->and(fn () => Feriados::nextHoliday('9999-12-25'))
        ->toThrow(OutOfRangeException::class, 'No holiday after 9999-12-25 up to the year 9999.');
});

it('gives the date as a DateTimeImmutable', function () {
    $holiday = Feriados::nextHoliday('2026-12-24');
    expect($holiday->dateTime()->format('Y-m-d H:i:s'))->toBe('2026-12-25 00:00:00');
});

it('knows the 27 UFs and accepts each one', function () {
    expect(Feriados::UFS)->toBe([
        'AC', 'AL', 'AM', 'AP', 'BA', 'CE', 'DF', 'ES', 'GO', 'MA', 'MG', 'MS', 'MT', 'PA',
        'PB', 'PE', 'PI', 'PR', 'RJ', 'RN', 'RO', 'RR', 'RS', 'SC', 'SE', 'SP', 'TO',
    ]);
    foreach (Feriados::UFS as $uf) {
        expect(Feriados::holidays(2026, strtolower($uf)))->toEqual(Feriados::holidays(2026, $uf));
    }
    // GO, MG, PR and SC have no state holiday of their own.
    foreach (['GO', 'MG', 'PR', 'SC'] as $uf) {
        expect(Feriados::holidays(2026, $uf))->toEqual(Feriados::holidays(2026));
    }
});
