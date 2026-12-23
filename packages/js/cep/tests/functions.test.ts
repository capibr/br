import { describe, it, expect } from 'vitest';
import { format, generate, isValid, strip, validate } from '../src/functions.js';

describe('functional helpers', () => {
    it('isValid()', () => {
        expect(isValid('78000-000')).toBe(true);
        expect(isValid('78000-00')).toBe(false);
    });

    it('validate()', () => {
        expect(validate('78000-000')).toEqual({
            valid: true,
            reason: null,
            normalized: '78000000',
            meta: null,
        });
        expect(validate('78000-00')).toEqual({
            valid: false,
            reason: 'wrong_length',
            normalized: '7800000',
            meta: null,
        });
    });

    it('format()', () => {
        expect(format('78000000')).toBe('78000-000');
        expect(format('780')).toBe('780');
    });

    it('strip()', () => {
        expect(strip('78000-000')).toBe('78000000');
    });

    it('generate()', () => {
        expect(isValid(generate())).toBe(true);
        expect(generate()).toMatch(/^\d{8}$/);
        expect(generate(false)).toMatch(/^\d{8}$/);
        expect(generate(true)).toMatch(/^\d{5}-\d{3}$/);
    });
});
