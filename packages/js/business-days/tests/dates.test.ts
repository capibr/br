import { describe, expect, it } from 'vitest';
import { MAX_YEAR, MIN_YEAR, toDayNumber, toIsoDate, weekday } from '../src/dates.js';

describe('dates', () => {
    it('knows its year range', () => {
        expect([MIN_YEAR, MAX_YEAR]).toEqual([1950, 9999]);
    });

    it('reads yyyy-mm-dd strings and Dates into day numbers', () => {
        expect(toDayNumber('1970-01-01')).toBe(0);
        expect(toDayNumber('2000-03-01')).toBe(11017);
        expect(toDayNumber('2000-02-29')).toBe(11016);
        expect(toDayNumber('1950-01-01')).toBe(-7305);
        expect(toDayNumber('9999-12-31')).toBe(2932896);
        expect(toDayNumber(new Date(2026, 3, 21, 23, 59))).toBe(toDayNumber('2026-04-21'));
        expect(toDayNumber(new Date(2026, 0, 1, 0, 0))).toBe(toDayNumber('2026-01-01'));
    });

    it('checks the month length, leap years included', () => {
        const months = ['01', '02', '03', '04', '05', '06', '07', '08', '09', '10', '11', '12'];
        const lengths = [31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31];
        months.forEach((month, i) => {
            expect(() => toDayNumber(`2023-${month}-${lengths[i]}`)).not.toThrow();
            expect(() => toDayNumber(`2023-${month}-${(lengths[i] as number) + 1}`)).toThrow(
                new RangeError(
                    `2023-${month}-${(lengths[i] as number) + 1} is not a calendar date.`,
                ),
            );
        });
        expect(() => toDayNumber('2024-02-29')).not.toThrow();
        expect(() => toDayNumber('2000-02-29')).not.toThrow();
        expect(() => toDayNumber('2100-02-29')).toThrow(RangeError);
        expect(() => toDayNumber('2024-02-30')).toThrow(RangeError);
        expect(() => toDayNumber('2026-00-01')).toThrow(RangeError);
        expect(() => toDayNumber('2026-13-01')).toThrow(RangeError);
        expect(() => toDayNumber('2026-01-00')).toThrow(RangeError);
    });

    it('rejects anything else', () => {
        expect(() => toDayNumber('2026-1-01')).toThrow(
            new RangeError('Expected a date as yyyy-mm-dd, got "2026-1-01".'),
        );
        expect(() => toDayNumber('x2026-01-01')).toThrow(RangeError);
        expect(() => toDayNumber('2026-01-01x')).toThrow(RangeError);
        expect(() => toDayNumber('1949-12-31')).toThrow(
            new RangeError('The year must be between 1950 and 9999, got 1949.'),
        );
        expect(() => toDayNumber('1950-01-01')).not.toThrow();
        expect(() => toDayNumber(new Date(Number.NaN))).toThrow(new RangeError('Invalid Date.'));
        expect(() => toDayNumber(new Date(10000, 0, 1))).toThrow(
            new RangeError('The year must be between 1950 and 9999, got 10000.'),
        );
        expect(() => toDayNumber(new Date(1949, 11, 31))).toThrow(RangeError);
        expect(() => toDayNumber(20260101)).toThrow(
            new TypeError('Expected a yyyy-mm-dd string or a Date.'),
        );
    });

    it('writes day numbers back as dates, for a whole 400-year cycle', () => {
        expect(toIsoDate(0)).toBe('1970-01-01');
        expect(toIsoDate(11016)).toBe('2000-02-29');
        expect(toIsoDate(2932896)).toBe('9999-12-31');
        expect(toIsoDate(2932897)).toBe('10000-01-01');
        const start = toDayNumber('2000-01-01');
        const wrong: number[] = [];
        for (let n = start; n < start + 146097; n++) {
            const iso = toIsoDate(n);
            const utc = new Date(n * 86400000);
            const expected = `${utc.getUTCFullYear()}-${String(utc.getUTCMonth() + 1).padStart(2, '0')}-${String(utc.getUTCDate()).padStart(2, '0')}`;
            if (toDayNumber(iso) !== n || iso !== expected) {
                wrong.push(n);
            }
        }
        expect(wrong).toEqual([]);
    });

    it('gives the day of the week, before and after 1970', () => {
        expect(weekday(toDayNumber('2026-12-27'))).toBe(0);
        expect(weekday(toDayNumber('2026-12-23'))).toBe(3);
        expect(weekday(toDayNumber('1969-12-27'))).toBe(6);
        expect(weekday(toDayNumber('1969-12-28'))).toBe(0);
        const wrong: number[] = [];
        for (let n = -8000; n < 8000; n++) {
            if (weekday(n) !== new Date(n * 86400000).getUTCDay()) {
                wrong.push(n);
            }
        }
        expect(wrong).toEqual([]);
    });
});
