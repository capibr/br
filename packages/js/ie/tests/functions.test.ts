import { describe, it, expect } from 'vitest';
import { format, generate, isValid, strip, validate } from '../src/functions.js';
import { InvalidStateRuleException } from '../src/invalid-state-rule-exception.js';

describe('functional helpers', () => {
    it('isValid()', () => {
        expect(isValid('343.173.196.450', 'SP')).toBe(true);
        expect(isValid('343.173.196.451', 'SP')).toBe(false);
        expect(() => isValid('343173196450', 'XX')).toThrow(InvalidStateRuleException);
    });

    it('validate()', () => {
        expect(validate('062.307.904/0081', 'MG')).toEqual({
            valid: true,
            reason: null,
            normalized: '0623079040081',
            meta: {
                uf: 'MG',
                type: null,
                brand: null,
                keyType: null,
                isHeadOffice: null,
                isAlphanumeric: null,
                pattern: null,
            },
        });
        expect(validate('0623079040082', 31).reason).toBe('bad_check_digit');
    });

    it('format()', () => {
        expect(format('062.307.904/0081', 'MG')).toBe('0623079040081');
        expect(() => format('0623079040081', 'XX')).toThrow(InvalidStateRuleException);
    });

    it('strip()', () => {
        expect(strip('P-01100424.3/002')).toBe('011004243002');
        expect(strip(null as unknown as string)).toBe('');
    });

    it('generate()', () => {
        const value = generate('ba');
        expect(value).toMatch(/^\d{8,9}$/);
        expect(isValid(value, 'BA')).toBe(true);
    });
});
