import { describe, it, expect } from 'vitest';
import { format, generate, isValid, strip, validate } from '../src/functions.js';

describe('functional helpers', () => {
    it('isValid()', () => {
        expect(isValid('bra-1a23')).toBe(true);
        expect(isValid('bra-1a2')).toBe(false);
    });

    it('validate()', () => {
        expect(validate('bra-1a23')).toEqual({
            valid: true,
            reason: null,
            normalized: 'BRA1A23',
            meta: {
                uf: null,
                type: null,
                brand: null,
                keyType: null,
                isHeadOffice: null,
                isAlphanumeric: null,
                pattern: 'mercosul',
            },
        });
        expect(validate('BRAAA23').reason).toBe('invalid_format');
    });

    it('format()', () => {
        expect(format('bra-1a23')).toBe('BRA1A23');
        expect(format('abc1234')).toBe('ABC-1234');
    });

    it('strip()', () => {
        expect(strip(' bra-1a23 ')).toBe('BRA1A23');
    });

    it('generate()', () => {
        for (const value of [generate(), generate(false), generate(true), generate(true, false)]) {
            expect(value).toMatch(/^[A-Z]{3}[0-9][A-Z][0-9]{2}$/);
            expect(isValid(value)).toBe(true);
        }
        expect(generate(false, true)).toMatch(/^[A-Z]{3}[0-9]{4}$/);
        expect(generate(undefined, true)).toMatch(/^[A-Z]{3}[0-9]{4}$/);
        expect(generate(true, true)).toMatch(/^[A-Z]{3}-[0-9]{4}$/);
        expect(validate('ABC-1234').meta?.pattern).toBe('old');
    });
});
