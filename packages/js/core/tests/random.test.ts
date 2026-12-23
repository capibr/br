import { afterEach, describe, it, expect, vi } from 'vitest';
import { randomDigits, randomInt } from '../src/support/random.js';

afterEach(() => {
    vi.restoreAllMocks();
});

describe(randomInt.name, () => {
    it('returns min when Math.random() returns 0', () => {
        vi.spyOn(Math, 'random').mockReturnValue(0);
        expect(randomInt(3, 7)).toBe(3);
    });

    it('returns max when Math.random() is just below 1', () => {
        vi.spyOn(Math, 'random').mockReturnValue(0.999999);
        expect(randomInt(3, 7)).toBe(7);
    });

    it('maps the middle of the range', () => {
        vi.spyOn(Math, 'random').mockReturnValue(0.5);
        expect(randomInt(0, 9)).toBe(5);
        expect(randomInt(10, 19)).toBe(15);
    });

    it('returns min when the range has one value', () => {
        expect(randomInt(4, 4)).toBe(4);
    });

    it('covers the whole inclusive range and nothing outside it', () => {
        const seen = new Set<number>();
        for (let i = 0; i < 2000; i++) {
            const n = randomInt(0, 9);
            expect(Number.isInteger(n)).toBe(true);
            expect(n).toBeGreaterThanOrEqual(0);
            expect(n).toBeLessThanOrEqual(9);
            seen.add(n);
        }
        expect(seen.size).toBe(10);
    });
});

describe(randomDigits.name, () => {
    it('returns exactly `length` digits', () => {
        expect(randomDigits(9)).toMatch(/^\d{9}$/);
        expect(randomDigits(1)).toMatch(/^\d$/);
    });

    it('returns an empty string for length 0', () => {
        expect(randomDigits(0)).toBe('');
    });

    it('keeps the prefix and fills up to `length` in total', () => {
        const value = randomDigits(8, '78');
        expect(value).toMatch(/^78\d{6}$/);
    });

    it('returns the prefix unchanged when it is already `length` long or longer', () => {
        expect(randomDigits(2, '78')).toBe('78');
        expect(randomDigits(1, '78')).toBe('78');
    });

    it('draws each digit from randomInt(0, 9)', () => {
        vi.spyOn(Math, 'random').mockReturnValue(0.999999);
        expect(randomDigits(4)).toBe('9999');
    });
});
