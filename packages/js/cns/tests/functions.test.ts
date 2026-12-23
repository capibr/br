import { describe, it, expect } from 'vitest';
import { format, generate, isValid, strip, validate } from '../src/functions.js';

describe('functional helpers', () => {
    it('isValid()', () => {
        expect(isValid('700 0000 0000 0005')).toBe(true);
        expect(isValid('700 0000 0000 0004')).toBe(false);
    });

    it('validate()', () => {
        expect(validate('700 0000 0000 0005')).toEqual({
            valid: true,
            reason: null,
            normalized: '700000000000005',
            meta: {
                uf: null,
                type: 'provisional',
                brand: null,
                keyType: null,
                isHeadOffice: null,
                isAlphanumeric: null,
                pattern: null,
            },
        });
        expect(validate('300 0000 0000 0000').reason).toBe('invalid_format');
    });

    it('format()', () => {
        expect(format('700000000000005')).toBe('700 0000 0000 0005');
        expect(format('700')).toBe('700');
    });

    it('strip()', () => {
        expect(strip('700 0000 0000 0005')).toBe('700000000000005');
    });

    it('generate()', () => {
        expect(isValid(generate())).toBe(true);
        expect(generate()).toMatch(/^\d{15}$/);
        expect(generate(false)).toMatch(/^\d{15}$/);
        expect(generate(true)).toMatch(/^\d{3} \d{4} \d{4} \d{4}$/);
    });
});
