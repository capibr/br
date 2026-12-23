import { describe, it, expect } from 'vitest';
import { format, generate, isValid, strip, validate } from '../src/functions.js';

describe('functional helpers', () => {
    it('isValid()', () => {
        expect(isValid('225.227.915-08')).toBe(true);
        expect(isValid('225.227.915-09')).toBe(false);
    });

    it('validate()', () => {
        expect(validate('225.227.915-08')).toEqual({
            valid: true,
            reason: null,
            normalized: '22522791508',
            meta: null,
        });
        expect(validate('111.111.111-11').reason).toBe('known_invalid');
    });

    it('format()', () => {
        expect(format('225.227.915-08')).toBe('22522791508');
    });

    it('strip()', () => {
        expect(strip(' 225.227.915-08 ')).toBe('22522791508');
    });

    it('generate()', () => {
        const value = generate();
        expect(value).toMatch(/^\d{11}$/);
        expect(isValid(value)).toBe(true);
    });
});
