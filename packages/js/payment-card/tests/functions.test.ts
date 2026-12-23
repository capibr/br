import { describe, it, expect } from 'vitest';
import { format, generate, isValid, strip, validate } from '../src/functions.js';

describe('functional helpers', () => {
    it('isValid()', () => {
        expect(isValid('4111 1111 1111 1111')).toBe(true);
        expect(isValid('4111 1111 1111 1112')).toBe(false);
    });

    it('validate()', () => {
        expect(validate('4111-1111-1111-1111')).toEqual({
            valid: true,
            reason: null,
            normalized: '4111111111111111',
            meta: {
                uf: null,
                type: null,
                brand: 'visa',
                keyType: null,
                isHeadOffice: null,
                isAlphanumeric: null,
                pattern: null,
            },
        });
        expect(validate('0000000000000000').reason).toBe('known_invalid');
    });

    it('format()', () => {
        expect(format('4111111111111111')).toBe('4111 1111 1111 1111');
        expect(format('378282246310005')).toBe('3782 822463 10005');
        expect(format('1234')).toBe('1234');
    });

    it('strip()', () => {
        expect(strip('4111 1111-1111 1111')).toBe('4111111111111111');
    });

    it('generate()', () => {
        expect(generate()).toMatch(/^4\d{15}$/);
        expect(isValid(generate())).toBe(true);
        expect(generate('amex')).toMatch(/^3[47]\d{13}$/);
        expect(generate('mastercard', true)).toMatch(/^5[1-4]\d{2} \d{4} \d{4} \d{4}$/);
        expect(validate(generate('elo')).meta?.brand).toBe('elo');
    });
});
