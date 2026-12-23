import { describe, expect, it } from 'vitest';
import {
    assertYear,
    daysInMonth,
    formatDate,
    fromDayNumber,
    isLeapYear,
    MAX_YEAR,
    MIN_YEAR,
    parseDate,
    toDayNumber,
} from '../src/dates.js';

describe('dates', () => {
    it('knows the leap years of the Gregorian calendar', () => {
        expect([1996, 2000, 2024, 2400].map(isLeapYear)).toEqual([true, true, true, true]);
        expect([1900, 2023, 2100, 2025].map(isLeapYear)).toEqual([false, false, false, false]);
    });

    it('knows the length of every month', () => {
        expect([1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12].map((m) => daysInMonth(2023, m))).toEqual([
            31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31,
        ]);
        expect(daysInMonth(2024, 2)).toBe(29);
    });

    it('checks the year range', () => {
        expect(MIN_YEAR).toBe(1950);
        expect(MAX_YEAR).toBe(9999);
        expect(() => assertYear(1950)).not.toThrow();
        expect(() => assertYear(9999)).not.toThrow();
        expect(() => assertYear(1949)).toThrow(
            new RangeError('The year must be between 1950 and 9999, got 1949.'),
        );
        expect(() => assertYear(10000)).toThrow(RangeError);
        expect(() => assertYear(2026.5)).toThrow(new TypeError('The year must be an integer.'));
        expect(() => assertYear('2026')).toThrow(TypeError);
    });

    it('parses yyyy-mm-dd strings', () => {
        expect(parseDate('2026-04-21')).toEqual({ year: 2026, month: 4, day: 21 });
        expect(parseDate('2024-02-29')).toEqual({ year: 2024, month: 2, day: 29 });
        expect(parseDate('2026-12-31')).toEqual({ year: 2026, month: 12, day: 31 });
        expect(parseDate('2026-01-01')).toEqual({ year: 2026, month: 1, day: 1 });
        expect(() => parseDate('2026-4-21')).toThrow(
            new RangeError('Expected a date as yyyy-mm-dd, got "2026-4-21".'),
        );
        expect(() => parseDate('x2026-04-21')).toThrow(RangeError);
        expect(() => parseDate('2026-04-21x')).toThrow(RangeError);
        expect(() => parseDate('2026-02-29')).toThrow(
            new RangeError('2026-02-29 is not a calendar date.'),
        );
        expect(() => parseDate('2026-00-01')).toThrow(RangeError);
        expect(() => parseDate('2026-13-01')).toThrow(RangeError);
        expect(() => parseDate('2026-01-00')).toThrow(RangeError);
        expect(() => parseDate('2026-01-32')).toThrow(RangeError);
        expect(() => parseDate('1900-01-01')).toThrow(RangeError);
    });

    it('reads a Date with its local calendar day', () => {
        expect(parseDate(new Date(2026, 3, 21, 23, 59))).toEqual({ year: 2026, month: 4, day: 21 });
        expect(parseDate(new Date(2026, 0, 1, 0, 0))).toEqual({ year: 2026, month: 1, day: 1 });
        expect(() => parseDate(new Date(Number.NaN))).toThrow(new RangeError('Invalid Date.'));
        expect(() => parseDate(new Date(1900, 0, 1))).toThrow(RangeError);
    });

    it('rejects other types', () => {
        expect(() => parseDate(20260421)).toThrow(
            new TypeError('Expected a yyyy-mm-dd string or a Date.'),
        );
        expect(() => parseDate(null)).toThrow(TypeError);
    });

    it('formats with zero padding', () => {
        expect(formatDate({ year: 2026, month: 4, day: 3 })).toBe('2026-04-03');
        expect(formatDate({ year: 999, month: 12, day: 25 })).toBe('0999-12-25');
    });

    it('counts days from 1970-01-01 and back', () => {
        expect(toDayNumber({ year: 1970, month: 1, day: 1 })).toBe(0);
        expect(toDayNumber({ year: 2000, month: 3, day: 1 })).toBe(11017);
        expect(toDayNumber({ year: 2000, month: 2, day: 29 })).toBe(11016);
        expect(toDayNumber({ year: 1950, month: 1, day: 1 })).toBe(-7305);
        expect(toDayNumber({ year: 9999, month: 12, day: 31 })).toBe(2932896);
        expect(fromDayNumber(0)).toEqual({ year: 1970, month: 1, day: 1 });
        expect(fromDayNumber(11016)).toEqual({ year: 2000, month: 2, day: 29 });
        expect(fromDayNumber(2932896)).toEqual({ year: 9999, month: 12, day: 31 });
        // Todo dia de um ciclo de 400 anos vai e volta e concorda com Date.UTC.
        const start = toDayNumber({ year: 2000, month: 1, day: 1 });
        const wrong: number[] = [];
        for (let n = start; n < start + 146097; n++) {
            const date = fromDayNumber(n);
            if (
                toDayNumber(date) !== n ||
                Date.UTC(date.year, date.month - 1, date.day) / 86400000 !== n
            ) {
                wrong.push(n);
            }
        }
        expect(wrong).toEqual([]);
    });
});
