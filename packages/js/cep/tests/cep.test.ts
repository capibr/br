import { afterEach, describe, it, expect, vi } from 'vitest';
import { ValidationException } from '@capibr/core';
import { Cep } from '../src/cep.js';

afterEach(() => {
    vi.restoreAllMocks();
});

describe(Cep.name, () => {
    it('accepts CEP masked and unmasked', () => {
        expect(new Cep('78000-000').isValid()).toBe(true);
        expect(new Cep('01310923').isValid()).toBe(true);
    });

    it('rejects wrong length or empty', () => {
        expect(new Cep('78000-00').isValid()).toBe(false);
        expect(new Cep('013109230').isValid()).toBe(false);
        expect(new Cep('').isValid()).toBe(false);
    });

    it('ignores non-digits before validating', () => {
        expect(new Cep('  78000-000 ').isValid()).toBe(true);
        expect(new Cep('78000000').isValid()).toBe(true);
        expect(new Cep('78.000-000').isValid()).toBe(true);
        expect(new Cep('CEP 78000-000').isValid()).toBe(true);
    });

    it('checks the format only: any 8 digits pass, with no range check', () => {
        expect(new Cep('00000-000').isValid()).toBe(true);
        expect(new Cep('99999-999').isValid()).toBe(true);
    });

    it('supports allow-list and deny-list short-circuits', () => {
        const wl = new Cep('00000-000').allowList(['00000-000']);
        expect(wl.isValid()).toBe(true);
        expect(wl.validateOrFail()).toBeUndefined();

        const bl = new Cep('78000-000').denyList(['78000-000']);
        expect(bl.isValid()).toBe(false);
        expect(() => bl.validateOrFail()).toThrow(ValidationException);
    });

    it('allow-list overrides a wrong length, and both lists ignore the mask', () => {
        expect(new Cep('123').allowList(['123']).isValid()).toBe(true);
        expect(new Cep('78000-000').denyList(['78000000']).validate().reason).toBe('denied');
        expect(new Cep('7800000').allowList(['78.000-00']).isValid()).toBe(true);
    });

    it('allow-listed values are valid but carry no metadata (meta is null)', () => {
        const r = new Cep('123').allowList(['123']).validate();
        expect(r.valid).toBe(true);
        expect(r.meta).toBeNull();
    });

    it('reports wrong_length and prefixes the reason with the document name', () => {
        expect(new Cep('78000-00').validate().reason).toBe('wrong_length');
        expect(() => new Cep('78000-00').validateOrFail()).toThrow('cep: wrong_length');
    });

    it('validate() returns a rich result with no metadata', () => {
        expect(new Cep('78000-000').validate()).toEqual({
            valid: true,
            reason: null,
            normalized: '78000000',
            meta: null,
        });
    });

    it('validateOrFail() throws with structured context', () => {
        try {
            new Cep('78000-00').validateOrFail();
            expect.unreachable();
        } catch (e) {
            expect(e).toBeInstanceOf(ValidationException);
            const ve = e as ValidationException;
            expect(ve.document).toBe('cep');
            expect(ve.reason).toBe('wrong_length');
            expect(ve.normalized).toBe('7800000');
            expect(ve.message).toBe('cep: wrong_length');
        }
    });

    it('validateOrFail() returns undefined when valid', () => {
        expect(new Cep('78000-000').validateOrFail()).toBeUndefined();
    });

    it('exposes the raw value via raw()', () => {
        expect(new Cep(' 78000-000 ').raw()).toBe(' 78000-000 ');
    });

    it('strip() returns the canonical unformatted value', () => {
        expect(new Cep('78000-000').strip()).toBe('78000000');
        expect(new Cep('78000000').strip()).toBe('78000000');
    });

    it('format() applies the 00000-000 mask and leaves ill-fitting values untouched', () => {
        expect(new Cep('78000000').format()).toBe('78000-000');
        expect(new Cep('78.000-000').format()).toBe('78000-000');
        expect(new Cep('7800-0000').format()).toBe('78000-000');
        expect(new Cep('7800000').format()).toBe('7800000');
        expect(new Cep('780000000').format()).toBe('780000000');
        expect(new Cep('').format()).toBe('');
    });

    it('reports a non-string input as invalid_format', () => {
        for (const input of [null, undefined, 78000000, { v: 1 }]) {
            const doc = new Cep(input as unknown as string);
            expect(doc.validate()).toEqual({
                valid: false,
                reason: 'invalid_format',
                normalized: '',
                meta: null,
            });
            expect(doc.format()).toBe('');
        }
    });

    it('answers a 1 MB input in linear time, without backtracking', () => {
        // Protege contra uma expressão regular com retrocesso: a execução levaria minutos.
        const MB = 1024 * 1024;
        for (const value of ['1'.repeat(MB), 'a'.repeat(MB), '1.'.repeat(MB / 2)]) {
            const cep = new Cep(value).denyList(['0']).allowList(['1']);
            const result = cep.validate();
            expect(result.reason).toBe('wrong_length');
            expect(result.normalized).toBe(value.replace(/\D/g, ''));
            expect(cep.format()).toBe(result.normalized);
        }
    });
});

describe('Cep.generate()', () => {
    it('returns an unmasked CEP by default and a masked one on request', () => {
        expect(Cep.generate()).toMatch(/^\d{8}$/);
        expect(Cep.generate(true)).toMatch(/^\d{5}-\d{3}$/);
    });

    it('generates valid numbers (500 samples)', () => {
        for (let i = 0; i < 500; i++) {
            const value = Cep.generate();
            expect(value).toMatch(/^\d{8}$/);
            expect(new Cep(value).isValid(), value).toBe(true);
        }
    });

    it('honors the formatted flag', () => {
        for (let i = 0; i < 50; i++) {
            const value = Cep.generate(true);
            expect(value).toMatch(/^\d{5}-\d{3}$/);
            expect(new Cep(value).isValid(), value).toBe(true);
        }
    });

    it('builds the number from eight random digits', () => {
        // floor(r * 10) gives the digit: 0.75 -> 7, 0.85 -> 8, 0.05 -> 0, ...
        const draws = [0.75, 0.85, 0.05, 0.05, 0.05, 0.15, 0.25, 0.35];
        const spy = vi.spyOn(Math, 'random');
        for (const r of draws) {
            spy.mockReturnValueOnce(r);
        }
        expect(Cep.generate()).toBe('78000123');
        expect(spy).toHaveBeenCalledTimes(8);
    });

    it('formats the generated number when asked', () => {
        const draws = [0.75, 0.85, 0.05, 0.05, 0.05, 0.15, 0.25, 0.35];
        const spy = vi.spyOn(Math, 'random');
        for (const r of draws) {
            spy.mockReturnValueOnce(r);
        }
        expect(Cep.generate(true)).toBe('78000-123');
    });
});
