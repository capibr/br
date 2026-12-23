import { describe, it, expect } from 'vitest';
import { format, generate, info, isValid, strip, validate } from '../src/functions.js';

describe('functional helpers', () => {
    it('isValid()', () => {
        expect(isValid('12.345.678-9')).toBe(true);
        expect(isValid('12.345.678-9', { uf: 'XX' })).toBe(false);
        expect(isValid('529.982.247-24', { cin: true })).toBe(false);
    });

    it('validate()', () => {
        expect(validate('12.345.678-x', { uf: 'sp' })).toEqual({
            valid: true,
            reason: null,
            normalized: '12345678X',
            meta: {
                uf: 'SP',
                type: 'rg',
                brand: null,
                keyType: null,
                isHeadOffice: null,
                isAlphanumeric: null,
                pattern: null,
            },
        });
        expect(validate('1234').reason).toBe('wrong_length');
    });

    it('info()', () => {
        expect(info('52998224725', { cin: true })).toEqual({
            type: 'cin',
            uf: null,
            checked: true,
        });
        expect(info('1234')).toBeNull();
    });

    it('format() and strip()', () => {
        expect(format('52998224725', { cin: true })).toBe('529.982.247-25');
        expect(format('12.345.678-9')).toBe('123456789');
        expect(strip('12.345.678-x')).toBe('12345678X');
        expect(strip('529.982.247-25X', { cin: true })).toBe('52998224725');
    });

    it('generate()', () => {
        expect(generate()).toMatch(/^\d{9}$/);
        expect(generate({ cin: true })).toMatch(/^\d{11}$/);
        expect(generate({ cin: true, formatted: true })).toMatch(/^\d{3}\.\d{3}\.\d{3}-\d{2}$/);
    });
});
