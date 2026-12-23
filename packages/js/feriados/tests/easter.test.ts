import { createHash } from 'node:crypto';
import { describe, expect, it } from 'vitest';
import { easter } from '../src/easter.js';

describe('easter', () => {
    it('gives Easter Sunday', () => {
        expect(easter(2026)).toBe('2026-04-05');
        expect(easter(2025)).toBe('2025-04-20');
        expect(easter(2285)).toBe('2285-03-22');
        expect(easter(2038)).toBe('2038-04-25');
    });

    it('matches python-dateutil (dateutil.easter.easter) for every year from 1950 to 9999', () => {
        const dates: string[] = [];
        for (let year = 1950; year <= 9999; year++) {
            dates.push(easter(year));
        }
        // sha256 da mesma lista separada por vírgulas, montada com python-dateutil 2.9.0.
        expect(createHash('sha256').update(dates.join(',')).digest('hex')).toBe(
            '2a6394b4bf21b6add8d9aa6d891eb69895a6252e9fc7694a6ef44153c664a46b',
        );
    });

    it('checks the year', () => {
        expect(() => easter(1949)).toThrow(RangeError);
        expect(() => easter(10000)).toThrow(RangeError);
    });
});
