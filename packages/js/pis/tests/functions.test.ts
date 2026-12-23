import { describe, it, expect } from 'vitest';
import { format, generate, isValid, strip, validate } from '../src/functions.js';

describe('functional helpers', () => {
    it('isValid()', () => {
        expect(isValid('329.95061.58-9')).toBe(true);
        expect(isValid('329.95061.58-0')).toBe(false);
    });

    it('validate()', () => {
        expect(validate('329.95061.58-9')).toEqual({
            valid: true,
            reason: null,
            normalized: '32995061589',
            meta: null,
        });
        expect(validate('111.11111.11-1').reason).toBe('known_invalid');
    });

    it('format()', () => {
        expect(format('32995061589')).toBe('329.95061.58-9');
        expect(format('329')).toBe('329');
    });

    it('strip()', () => {
        expect(strip('329.95061.58-9')).toBe('32995061589');
    });

    it('generate()', () => {
        expect(isValid(generate())).toBe(true);
        expect(generate()).toMatch(/^\d{11}$/);
        expect(generate(false)).toMatch(/^\d{11}$/);
        expect(generate(true)).toMatch(/^\d{3}\.\d{5}\.\d{2}-\d$/);
    });
});
