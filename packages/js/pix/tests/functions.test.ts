import { describe, it, expect } from 'vitest';
import { format, generate, isValid, strip, validate } from '../src/functions.js';

describe('functional helpers', () => {
    it('isValid()', () => {
        expect(isValid('pix@bcb.gov.br')).toBe(true);
        expect(isValid('52998224724')).toBe(false);
    });

    it('validate()', () => {
        expect(validate(' +5511987654321 ')).toEqual({
            valid: true,
            reason: null,
            normalized: '+5511987654321',
            meta: {
                uf: null,
                type: null,
                brand: null,
                keyType: 'phone',
                isHeadOffice: null,
                isAlphanumeric: null,
                pattern: null,
            },
        });
        expect(validate('abc').reason).toBe('invalid_format');
    });

    it('format()', () => {
        expect(format(' 52998224725 ')).toBe('52998224725');
    });

    it('strip()', () => {
        expect(strip('\tpix@bcb.gov.br\n')).toBe('pix@bcb.gov.br');
    });

    it('generate()', () => {
        expect(validate(generate()).meta?.keyType).toBe('evp');
        expect(validate(generate('evp')).meta?.keyType).toBe('evp');
        expect(validate(generate('cpf')).meta?.keyType).toBe('cpf');
        expect(validate(generate('cnpj')).meta?.keyType).toBe('cnpj');
        expect(validate(generate('email')).meta?.keyType).toBe('email');
        expect(validate(generate('phone')).meta?.keyType).toBe('phone');
    });
});
