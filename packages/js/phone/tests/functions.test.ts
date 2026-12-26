import { describe, it, expect } from 'vitest';
import { format, formatE164, generate, info, isValid, strip, validate } from '../src/functions.js';

describe('functional helpers', () => {
    it('isValid()', () => {
        expect(isValid('(11) 98765-4321')).toBe(true);
        expect(isValid('(11) 18765-4321')).toBe(false);
    });

    it('validate()', () => {
        expect(validate('+55 (11) 2345-6789')).toEqual({
            valid: true,
            reason: null,
            normalized: '1123456789',
            meta: {
                uf: 'SP',
                type: 'landline',
                brand: null,
                keyType: null,
                isHeadOffice: null,
                isAlphanumeric: null,
                pattern: null,
            },
        });
    });

    it('info()', () => {
        expect(info('190')).toEqual({ type: 'emergency', ddd: null, uf: null });
        expect(info('12')).toBeNull();
    });

    it('format(), formatE164() and strip()', () => {
        expect(format('11987654321')).toBe('(11) 98765-4321');
        expect(formatE164('(11) 98765-4321')).toBe('+5511987654321');
        expect(strip('+55 (11) 98765-4321')).toBe('11987654321');
    });

    it('generate()', () => {
        expect(generate()).toMatch(/^[1-9]{2}9\d{8}$/);
        expect(generate('landline', '11')).toMatch(/^11[2-5]\d{7}$/);
        expect(generate('mobile', '11', true)).toMatch(/^\(11\) 9\d{4}-\d{4}$/);
        expect(info(generate('toll_free'))?.type).toBe('toll_free');
    });
});
