import { describe, it, expect } from 'vitest';
import { format, generate, isValid, strip, validate } from '../src/functions.js';

describe('functional helpers', () => {
    it('isValid()', () => {
        expect(isValid('529.982.247-25')).toBe(true);
        expect(isValid('529.982.247-24')).toBe(false);
    });

    it('validate()', () => {
        expect(validate('529.982.247-25')).toEqual({
            valid: true,
            reason: null,
            normalized: '52998224725',
            meta: {
                uf: 'ES-RJ',
                type: null,
                brand: null,
                keyType: null,
                isHeadOffice: null,
                isAlphanumeric: null,
                pattern: null,
            },
        });
        expect(validate('111.111.111-11').reason).toBe('known_invalid');
    });

    it('format()', () => {
        expect(format('52998224725')).toBe('529.982.247-25');
        expect(format('529')).toBe('529');
    });

    it('strip()', () => {
        expect(strip('529.982.247-25')).toBe('52998224725');
    });

    it('generate()', () => {
        expect(isValid(generate())).toBe(true);
        expect(generate()).toMatch(/^\d{11}$/);
        expect(generate(false)).toMatch(/^\d{11}$/);
        expect(generate(true)).toMatch(/^\d{3}\.\d{3}\.\d{3}-\d{2}$/);
    });
});
