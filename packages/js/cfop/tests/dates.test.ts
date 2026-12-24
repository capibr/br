import { afterEach, describe, it, expect, vi } from 'vitest';
import { referenceDate } from '../src/dates.js';

describe('referenceDate()', () => {
    afterEach(() => {
        vi.useRealTimers();
    });

    it('takes a yyyy-mm-dd calendar date as it is', () => {
        for (const day of [
            '2026-12-24',
            '0001-01-01',
            '9999-12-31',
            '0909-09-09',
            '2000-10-20',
            '2024-02-29',
            '2000-02-29',
            '2026-01-31',
            '2026-03-31',
            '2026-04-30',
            '2026-05-31',
            '2026-06-30',
            '2026-07-31',
            '2026-08-31',
            '2026-09-30',
            '2026-10-31',
            '2026-11-30',
            '2026-12-31',
            '2026-02-28',
        ]) {
            expect(referenceDate(day), day).toBe(day);
        }
    });

    it('rejects a day that is not in the calendar', () => {
        for (const day of [
            '2026-02-29',
            '2023-02-29',
            '1900-02-29',
            '2100-02-29',
            '2024-02-30',
            '2026-04-31',
            '2026-06-31',
            '2026-09-31',
            '2026-11-31',
            '2026-01-32',
            '2026-13-01',
            '2026-00-10',
            '2026-01-00',
            '0000-01-01',
        ]) {
            expect(() => referenceDate(day), day).toThrow(
                new RangeError(`${day} is not a calendar date.`),
            );
        }
    });

    it('rejects a string that is not yyyy-mm-dd', () => {
        for (const day of [
            '',
            '24/12/2026',
            '2026-12-24 ',
            ' 2026-12-24',
            'x2026-12-24',
            '2026-12-24x',
            '2026-1-05',
            '2026-01-5',
            '026-01-01',
            '20261-01-01',
            '2026-001-01',
            '2026-01-001',
            '2026/01/01',
            '20260101',
            '２０２６-12-24',
            '2026-12-24\n',
        ]) {
            expect(() => referenceDate(day), JSON.stringify(day)).toThrow(
                new RangeError(`Expected a date as yyyy-mm-dd, got "${day}".`),
            );
        }
    });

    it('reads a Date with its local year, month and day', () => {
        expect(referenceDate(new Date(2026, 0, 5, 23, 59, 59))).toBe('2026-01-05');
        expect(referenceDate(new Date(2026, 11, 24, 0, 0, 0))).toBe('2026-12-24');
        const early = new Date(2026, 8, 9);
        early.setFullYear(500);
        expect(referenceDate(early)).toBe('0500-09-09');
        const first = new Date(2026, 0, 1);
        first.setFullYear(1);
        expect(referenceDate(first)).toBe('0001-01-01');
        expect(referenceDate(new Date(9999, 11, 31))).toBe('9999-12-31');
    });

    it('rejects an invalid Date and a year out of 1 to 9999', () => {
        expect(() => referenceDate(new Date(Number.NaN))).toThrow(new RangeError('Invalid Date.'));
        const zero = new Date(2026, 0, 1);
        zero.setFullYear(0);
        expect(() => referenceDate(zero)).toThrow(
            new RangeError('The year must be between 1 and 9999, got 0.'),
        );
        expect(() => referenceDate(new Date(10000, 0, 1))).toThrow(
            new RangeError('The year must be between 1 and 9999, got 10000.'),
        );
    });

    it('rejects any other type', () => {
        for (const value of [null, 20261224, {}, ['2026-12-24'], true]) {
            expect(() => referenceDate(value)).toThrow(
                new TypeError('Expected a yyyy-mm-dd string or a Date.'),
            );
        }
    });

    it('is today in the local time zone when the date is left out', () => {
        vi.useFakeTimers();
        vi.setSystemTime(new Date(2019, 10, 30, 23, 59, 59));
        expect(referenceDate(undefined)).toBe('2019-11-30');
        vi.setSystemTime(new Date(2019, 11, 1, 0, 0, 0));
        expect(referenceDate(undefined)).toBe('2019-12-01');
    });
});
