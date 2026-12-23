import { describe, it, expect } from 'vitest';
import { format, generate, isValid, parse, strip, validate } from '../src/functions.js';

/** O exemplo resolvido do MOC (Manual de Orientação do Contribuinte) da NF-e e da NFC-e. */
const MOC = '52060433009911002506550120000007800267301615';

describe('functional helpers', () => {
    it('isValid()', () => {
        expect(isValid(MOC)).toBe(true);
        expect(isValid('52060433009911002506550120000007800267301616')).toBe(false);
    });

    it('validate()', () => {
        expect(validate(MOC)).toEqual({
            valid: true,
            reason: null,
            normalized: MOC,
            meta: {
                uf: 'GO',
                type: 'nfe',
                brand: null,
                keyType: null,
                isHeadOffice: null,
                isAlphanumeric: false,
                pattern: null,
            },
        });
        expect(validate('123').reason).toBe('wrong_length');
    });

    it('format() and strip()', () => {
        expect(format(MOC)).toBe('5206 0433 0099 1100 2506 5501 2000 0007 8002 6730 1615');
        expect(strip('5206 0433 0099 1100 2506 5501 2000 0007 8002 6730 1615')).toBe(MOC);
        expect(format('520')).toBe('520');
    });

    it('parse()', () => {
        expect(parse(MOC)?.issuer).toBe('33009911002506');
        expect(parse('123')).toBeNull();
    });

    it('generate()', () => {
        expect(generate()).toMatch(/^\d{20}55\d{22}$/);
        expect(generate('57')).toMatch(/^\d{20}57\d{22}$/);
        expect(generate('65', true)).toMatch(/^(\d{4} ){10}\d{4}$/);
        expect(generate('55', false, true)).toMatch(/^\d{6}[0-9A-Z]{12}\d{26}$/);
        expect(parse(generate('55', false, true))?.issuer).toMatch(/[A-Z]/);
        expect(parse(generate('55', false, false))?.issuer).toMatch(/^\d{14}$/);
    });
});
