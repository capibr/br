import { describe, it, expect } from 'vitest';
import { format, generate, isValid, strip, validate } from '../src/functions.js';

describe('functional helpers', () => {
    it('isValid()', () => {
        expect(isValid('6039090855-3')).toBe(true);
        expect(isValid('6039090855-0')).toBe(false);
    });

    it('validate()', () => {
        expect(validate('6039090855-3')).toEqual({
            valid: true,
            reason: null,
            normalized: '60390908553',
            meta: null,
        });
        expect(validate('111.111.111-11').reason).toBe('known_invalid');
    });

    it('format()', () => {
        expect(format('6039090855-3')).toBe('60390908553');
    });

    it('strip()', () => {
        expect(strip('  6039090855-3 ')).toBe('60390908553');
    });

    it('generate()', () => {
        const value = generate();
        expect(value).toMatch(/^\d{11}$/);
        expect(isValid(value)).toBe(true);
    });
});
