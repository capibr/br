import { describe, expect, it } from 'vitest';
import {
    addBusinessDays,
    businessDaysBetween,
    isBusinessDay,
    nextBusinessDay,
} from '../src/business-days.js';

describe('isBusinessDay', () => {
    it('closes weekends and holidays', () => {
        expect(isBusinessDay('2026-12-23')).toBe(true);
        expect(isBusinessDay('2026-12-25')).toBe(false);
        expect(isBusinessDay('2026-12-26')).toBe(false);
        expect(isBusinessDay('2026-12-27')).toBe(false);
        expect(isBusinessDay('2026-12-28')).toBe(true);
    });

    it('closes optional days off only when asked', () => {
        expect(isBusinessDay('2026-02-17')).toBe(true);
        expect(isBusinessDay('2026-02-17', { optional: false })).toBe(true);
        expect(isBusinessDay('2026-02-17', { optional: true })).toBe(false);
    });

    it('closes the state holidays of the UF', () => {
        expect(isBusinessDay('2026-07-09', { uf: 'SP' })).toBe(false);
        expect(isBusinessDay('2026-07-09', { uf: null })).toBe(true);
        expect(isBusinessDay('2026-07-09')).toBe(true);
    });

    it('takes a Date', () => {
        expect(isBusinessDay(new Date(2026, 11, 25, 12))).toBe(false);
        expect(isBusinessDay(new Date(2026, 11, 24, 12))).toBe(true);
    });
});

describe('addBusinessDays', () => {
    it('moves forward and backward', () => {
        expect(addBusinessDays('2026-12-23', 1)).toBe('2026-12-24');
        expect(addBusinessDays('2026-12-23', 2)).toBe('2026-12-28');
        expect(addBusinessDays('2026-12-28', -1)).toBe('2026-12-24');
        expect(addBusinessDays('2026-12-28', -2)).toBe('2026-12-23');
        expect(addBusinessDays('2026-12-26', 0)).toBe('2026-12-26');
        expect(addBusinessDays(new Date(2026, 11, 23), 1)).toBe('2026-12-24');
    });

    it('closes what the options close', () => {
        expect(addBusinessDays('2026-07-08', 1, { uf: 'SP' })).toBe('2026-07-10');
        expect(addBusinessDays('2026-02-13', 1, { optional: true })).toBe('2026-02-18');
    });

    it('wants an integer amount', () => {
        expect(() => addBusinessDays('2026-12-23', 1.5)).toThrow(
            new TypeError('The amount of business days must be an integer.'),
        );
        expect(() => addBusinessDays('2026-12-23', Number.NaN)).toThrow(TypeError);
        expect(() => addBusinessDays('2026-12-23', 2 ** 53)).toThrow(TypeError);
    });

    it('stops at the ends of the calendar', () => {
        expect(addBusinessDays('9999-12-30', 1)).toBe('9999-12-31');
        expect(() => addBusinessDays('9999-12-30', 2)).toThrow(RangeError);
        expect(addBusinessDays('1950-01-03', -1)).toBe('1950-01-02');
        expect(() => addBusinessDays('1950-01-03', -2)).toThrow(RangeError);
    });
});

describe('businessDaysBetween', () => {
    it('walks from the start to the end, leaving the start out and counting the end', () => {
        expect(businessDaysBetween('2026-12-23', '2026-12-24')).toBe(1);
        expect(businessDaysBetween('2026-12-23', '2026-12-28')).toBe(2);
        expect(businessDaysBetween('2026-12-28', '2026-12-23')).toBe(-2);
        expect(businessDaysBetween('2026-12-26', '2026-12-24')).toBe(-1);
        expect(businessDaysBetween('2026-12-24', '2026-12-26')).toBe(0);
        expect(businessDaysBetween('2026-12-23', '2026-12-23')).toBe(0);
        expect(Object.is(businessDaysBetween('2026-12-27', '2026-12-26'), 0)).toBe(true);
        expect(businessDaysBetween('2026-07-08', '2026-07-10', { uf: 'SP' })).toBe(1);
        expect(businessDaysBetween('2026-02-13', '2026-02-18', { optional: true })).toBe(1);
    });

    it('undoes addBusinessDays', () => {
        const options = { uf: 'RJ', optional: true };
        for (const start of ['2026-02-12', '2026-02-14', '2026-02-16', '2026-04-23']) {
            for (const n of [-30, -7, -1, 0, 1, 5, 23, 60]) {
                const end = addBusinessDays(start, n, options);
                expect(businessDaysBetween(start, end, options)).toBe(n);
            }
        }
    });
});

describe('defaults', () => {
    it('keeps optional days off open', () => {
        expect(addBusinessDays('2026-02-13', 1)).toBe('2026-02-16');
        expect(businessDaysBetween('2026-02-13', '2026-02-18')).toBe(3);
        expect(nextBusinessDay('2026-02-13')).toBe('2026-02-16');
    });
});

describe('nextBusinessDay', () => {
    it('skips the date itself, weekends and holidays', () => {
        expect(nextBusinessDay('2026-12-23')).toBe('2026-12-24');
        expect(nextBusinessDay('2026-12-24')).toBe('2026-12-28');
        expect(nextBusinessDay('2026-07-08', { uf: 'SP' })).toBe('2026-07-10');
    });
});

describe('long spans', () => {
    it('adds one million business days quickly, with the same answer as day by day', () => {
        const started = performance.now();
        expect(addBusinessDays('2026-01-01', 1_000_000)).toBe('5971-03-03');
        expect(businessDaysBetween('2026-01-01', '5971-03-03')).toBe(1_000_000);
        // Sem o cache, cada chamada levava segundos; o limite é folgado para máquinas lentas.
        expect(performance.now() - started).toBeLessThan(10_000);
    });
});
