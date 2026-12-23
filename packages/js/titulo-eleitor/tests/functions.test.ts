import { describe, it, expect } from 'vitest';
import { format, generate, isValid, strip, validate } from '../src/functions.js';

describe('functional helpers', () => {
    it('isValid()', () => {
        expect(isValid('1234 5678 1295')).toBe(true);
        expect(isValid('1234 5678 1294')).toBe(false);
    });

    it('validate()', () => {
        expect(validate('1234 5678 1295')).toEqual({
            valid: true,
            reason: null,
            normalized: '123456781295',
            meta: null,
        });
        expect(validate('1111 1111 1111').reason).toBe('known_invalid');
    });

    it('format()', () => {
        expect(format('1234 5678 1295')).toBe('123456781295');
        expect(format('123')).toBe('123');
    });

    it('strip()', () => {
        expect(strip('1234 5678 1295')).toBe('123456781295');
    });

    it('generate()', () => {
        expect(isValid(generate())).toBe(true);
        expect(generate()).toMatch(/^\d{12}$/);
        expect(generate(false)).toMatch(/^\d{12}$/);
        expect(generate(true)).toMatch(/^\d{12}$/);
    });
});
