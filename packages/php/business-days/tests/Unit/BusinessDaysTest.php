<?php

declare(strict_types=1);

use Capibr\BusinessDays\DiasUteis;

it('closes weekends and holidays', function () {
    expect(DiasUteis::isBusinessDay('2026-12-23'))->toBeTrue()
        ->and(DiasUteis::isBusinessDay('2026-12-25'))->toBeFalse()
        ->and(DiasUteis::isBusinessDay('2026-12-26'))->toBeFalse()
        ->and(DiasUteis::isBusinessDay('2026-12-27'))->toBeFalse()
        ->and(DiasUteis::isBusinessDay('2026-12-28'))->toBeTrue()
        ->and(DiasUteis::isBusinessDay(new DateTimeImmutable('2026-12-25 12:00')))->toBeFalse();
});

it('closes optional days off and state holidays only when asked', function () {
    expect(DiasUteis::isBusinessDay('2026-02-17'))->toBeTrue()
        ->and(DiasUteis::isBusinessDay('2026-02-17', optional: true))->toBeFalse()
        ->and(DiasUteis::isBusinessDay('2026-07-09', 'SP'))->toBeFalse()
        ->and(DiasUteis::isBusinessDay('2026-07-09'))->toBeTrue();
});

it('adds business days forward and backward', function () {
    expect(DiasUteis::addBusinessDays('2026-12-23', 1))->toBe('2026-12-24')
        ->and(DiasUteis::addBusinessDays('2026-12-23', 2))->toBe('2026-12-28')
        ->and(DiasUteis::addBusinessDays('2026-12-28', -1))->toBe('2026-12-24')
        ->and(DiasUteis::addBusinessDays('2026-12-28', -2))->toBe('2026-12-23')
        ->and(DiasUteis::addBusinessDays('2026-12-26', 0))->toBe('2026-12-26')
        ->and(DiasUteis::addBusinessDays('2026-07-08', 1, 'SP'))->toBe('2026-07-10')
        ->and(DiasUteis::addBusinessDays('2026-02-13', 1, optional: true))->toBe('2026-02-18');
});

it('stops at the ends of the calendar', function () {
    expect(DiasUteis::addBusinessDays('9999-12-30', 1))->toBe('9999-12-31')
        ->and(fn () => DiasUteis::addBusinessDays('9999-12-30', 2))->toThrow(InvalidArgumentException::class)
        ->and(DiasUteis::addBusinessDays('1950-01-03', -1))->toBe('1950-01-02')
        ->and(fn () => DiasUteis::addBusinessDays('1950-01-03', -2))->toThrow(InvalidArgumentException::class);
});

it('walks from the start to the end, leaving the start out and counting the end', function () {
    expect(DiasUteis::businessDaysBetween('2026-12-23', '2026-12-24'))->toBe(1)
        ->and(DiasUteis::businessDaysBetween('2026-12-23', '2026-12-28'))->toBe(2)
        ->and(DiasUteis::businessDaysBetween('2026-12-28', '2026-12-23'))->toBe(-2)
        ->and(DiasUteis::businessDaysBetween('2026-12-26', '2026-12-24'))->toBe(-1)
        ->and(DiasUteis::businessDaysBetween('2026-12-24', '2026-12-26'))->toBe(0)
        ->and(DiasUteis::businessDaysBetween('2026-12-23', '2026-12-23'))->toBe(0)
        ->and(DiasUteis::businessDaysBetween('2026-07-08', '2026-07-10', 'SP'))->toBe(1)
        ->and(DiasUteis::businessDaysBetween('2026-02-13', '2026-02-18', optional: true))->toBe(1);
});

it('undoes addBusinessDays', function () {
    foreach (['2026-02-12', '2026-02-14', '2026-02-16', '2026-04-23'] as $start) {
        foreach ([-30, -7, -1, 0, 1, 5, 23, 60] as $n) {
            $end = DiasUteis::addBusinessDays($start, $n, 'RJ', true);
            expect(DiasUteis::businessDaysBetween($start, $end, 'RJ', true))->toBe($n);
        }
    }
});

it('finds the next business day', function () {
    expect(DiasUteis::nextBusinessDay('2026-12-23'))->toBe('2026-12-24')
        ->and(DiasUteis::nextBusinessDay('2026-12-24'))->toBe('2026-12-28')
        ->and(DiasUteis::nextBusinessDay('2026-07-08', 'SP'))->toBe('2026-07-10')
        ->and(DiasUteis::nextBusinessDay('2026-02-13', optional: true))->toBe('2026-02-18');
});

it('keeps optional days off open by default', function () {
    expect(DiasUteis::addBusinessDays('2026-02-13', 1))->toBe('2026-02-16')
        ->and(DiasUteis::businessDaysBetween('2026-02-13', '2026-02-18'))->toBe(3)
        ->and(DiasUteis::nextBusinessDay('2026-02-13'))->toBe('2026-02-16')
        ->and(DiasUteis::isBusinessDay('2026-02-16'))->toBeTrue();
});
