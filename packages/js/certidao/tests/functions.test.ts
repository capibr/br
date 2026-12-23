import { describe, it, expect } from 'vitest';
import { format, generate, isValid, strip, validate } from '../src/functions.js';

describe('functional helpers', () => {
    it('isValid()', () => {
        expect(isValid('00188301551987100018050000056665')).toBe(true);
        expect(isValid('00188301551987100018050000056600')).toBe(false);
    });

    it('validate()', () => {
        expect(validate('001883 01 55 1987 1 00018 050 0000566 65')).toEqual({
            valid: true,
            reason: null,
            normalized: '00188301551987100018050000056665',
            meta: {
                uf: null,
                type: 'birth',
                brand: null,
                keyType: null,
                isHeadOffice: null,
                isAlphanumeric: null,
                pattern: null,
            },
        });
        expect(validate('123').reason).toBe('wrong_length');
    });

    it('format()', () => {
        expect(format('001883 01 55 1987 1 00018 050 0000566 65')).toBe(
            '00188301551987100018050000056665',
        );
    });

    it('strip()', () => {
        expect(strip('001883-01')).toBe('00188301');
    });

    it('generate()', () => {
        const value = generate();
        expect(value).toMatch(/^\d{32}$/);
        expect(isValid(value)).toBe(true);
    });
});
