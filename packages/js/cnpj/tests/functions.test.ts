import { describe, it, expect } from 'vitest';
import { format, generate, isValid, strip, validate } from '../src/functions.js';

describe('functional helpers', () => {
    it('isValid()', () => {
        expect(isValid('84.773.274/0001-03')).toBe(true);
        expect(isValid('12.ABC.345/01DE-35')).toBe(true);
        expect(isValid('84.773.274/0001-04')).toBe(false);
    });

    it('validate()', () => {
        expect(validate('12.abc.345/01de-35')).toEqual({
            valid: true,
            reason: null,
            normalized: '12ABC34501DE35',
            meta: {
                uf: null,
                type: null,
                brand: null,
                keyType: null,
                isHeadOffice: false,
                isAlphanumeric: true,
                pattern: null,
            },
        });
        expect(validate('11.111.111/1111-11').reason).toBe('known_invalid');
    });

    it('format()', () => {
        expect(format('84773274000103')).toBe('84.773.274/0001-03');
        expect(format('12abc34501de35')).toBe('12.ABC.345/01DE-35');
        expect(format('847')).toBe('847');
    });

    it('strip()', () => {
        expect(strip('12.abc.345/01de-35')).toBe('12ABC34501DE35');
    });

    it('generate()', () => {
        expect(isValid(generate())).toBe(true);
        expect(generate()).toMatch(/^\d{14}$/);
        expect(generate(false)).toMatch(/^\d{14}$/);
        expect(generate(true)).toMatch(/^\d{2}\.\d{3}\.\d{3}\/\d{4}-\d{2}$/);
        expect(generate(false, false)).toMatch(/^\d{14}$/);
        const alpha = generate(false, true);
        expect(alpha).toMatch(/^[0-9A-Z]{12}\d{2}$/);
        expect(alpha).toMatch(/[A-Z]/);
        expect(validate(alpha).meta?.isAlphanumeric).toBe(true);
        expect(generate(true, true)).toMatch(
            /^[0-9A-Z]{2}\.[0-9A-Z]{3}\.[0-9A-Z]{3}\/[0-9A-Z]{4}-\d{2}$/,
        );
    });
});
