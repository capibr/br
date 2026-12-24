import { afterEach, describe, it, expect, vi } from 'vitest';
import { ValidationException } from '@capibr/core';
import { TituloEleitor } from '../src/titulo-eleitor.js';

afterEach(() => {
    vi.restoreAllMocks();
});

/** Faz Math.random() sortear `serial` com randomInt(1, 99999999) e `uf` com randomInt(1, 28). */
function draw(serial: number, uf: number): ReturnType<typeof vi.spyOn> {
    const spy = vi.spyOn(Math, 'random');
    spy.mockReturnValueOnce((serial - 1 + 0.5) / 99999999);
    spy.mockReturnValueOnce((uf - 1 + 0.5) / 28);
    return spy;
}

describe(TituloEleitor.name, () => {
    it('validates Voter Title (masked and unmasked) as true', () => {
        expect(new TituloEleitor('123456781295').isValid()).toBe(true);
        expect(new TituloEleitor('314159261260').isValid()).toBe(true);
        expect(new TituloEleitor('  1234 5678 12-95 ').isValid()).toBe(true);
        expect(new TituloEleitor('3141.5926.12-60').isValid()).toBe(true);
    });

    it('rejects wrong check digits (DV mismatch)', () => {
        expect(new TituloEleitor('123456781294').isValid()).toBe(false);
        expect(new TituloEleitor('314159261261').isValid()).toBe(false);
    });

    it('rejects wrong length and repeated sequences', () => {
        expect(new TituloEleitor('12345678129').isValid()).toBe(false);
        expect(new TituloEleitor('1234567812950').isValid()).toBe(false);
        expect(new TituloEleitor('000000000000').isValid()).toBe(false);
        expect(new TituloEleitor('111111111111').isValid()).toBe(false);
    });

    it('allowList short-circuits to valid and denyList to invalid', () => {
        expect(
            new TituloEleitor('123456781294').allowList(['123456781294']).validateOrFail(),
        ).toBeUndefined();

        const bl = new TituloEleitor('123456781295').denyList(['123456781295']);
        expect(bl.isValid()).toBe(false);
        expect(() => bl.validateOrFail()).toThrow(ValidationException);
        expect(() => bl.validateOrFail()).toThrow('titulo-eleitor: denied');
    });

    it('hits the dv==10 -> 0 edge in dv1 and dv2', () => {
        expect(new TituloEleitor('000000060400').isValid()).toBe(true);
    });

    it('validates voter titles from diverse UF codes to kill weight mutations', () => {
        expect(new TituloEleitor('100000000124').isValid()).toBe(true);
        expect(new TituloEleitor('100000001520').isValid()).toBe(true);
        expect(new TituloEleitor('100000002720').isValid()).toBe(true);
        expect(new TituloEleitor('100000001422').isValid()).toBe(true);
        expect(new TituloEleitor('100000002526').isValid()).toBe(true);
    });

    it('accepts every state code from 01 (SP) to 28 (Exterior)', () => {
        expect(new TituloEleitor('100000000124').validate().valid).toBe(true); // 01
        expect(new TituloEleitor('100000000221').validate().valid).toBe(true); // 02
        expect(new TituloEleitor('100000002828').validate().valid).toBe(true); // 28
        expect(new TituloEleitor('999999992801').validate().valid).toBe(true); // 28
    });

    it('rejects a state code outside 01-28 with unknown_uf', () => {
        // Dígitos verificadores certos, código de UF 00, 29, 30, 35, 50, 90 ou 99.
        for (const titulo of [
            '123456780094',
            '000000009903',
            '123456782992',
            '123456783093',
            '100000003522',
            '100000005029',
            '123456789091',
            '123456789997',
        ]) {
            expect(new TituloEleitor(titulo).validate().reason, titulo).toBe('unknown_uf');
        }
    });

    it('reports bad_check_digit before unknown_uf', () => {
        expect(new TituloEleitor('123456780095').validate().reason).toBe('bad_check_digit');
        expect(new TituloEleitor('123456789998').validate().reason).toBe('bad_check_digit');
    });

    it('validates titles whose every digit carries weight', () => {
        expect(new TituloEleitor('876543212828').isValid()).toBe(true);
        expect(new TituloEleitor('010203040540').isValid()).toBe(true);
        expect(new TituloEleitor('999999992801').isValid()).toBe(true);
        expect(new TituloEleitor('000000000108').isValid()).toBe(true);
    });

    it('rejects voter title with correct dv1 but wrong dv2', () => {
        expect(new TituloEleitor('123456781290').isValid()).toBe(false);
    });

    it('rejects voter title with wrong dv1 but correct dv2', () => {
        expect(new TituloEleitor('100000000037').isValid()).toBe(false);
    });

    it('rejects voter title with valid digits but extra length', () => {
        expect(new TituloEleitor('1000000000270').isValid()).toBe(false);
    });

    it('reports the reason of each rejection', () => {
        expect(new TituloEleitor('123456781294').validate().reason).toBe('bad_check_digit');
        expect(new TituloEleitor('123456781395').validate().reason).toBe('bad_check_digit');
        expect(new TituloEleitor('12345678129').validate().reason).toBe('wrong_length');
        expect(new TituloEleitor('1234567812950').validate().reason).toBe('wrong_length');
        expect(new TituloEleitor('').validate().reason).toBe('wrong_length');
        expect(new TituloEleitor('   ').validate().reason).toBe('wrong_length');
    });

    it('rejects every all-same-digit sequence with known_invalid', () => {
        for (let d = 0; d <= 9; d++) {
            expect(new TituloEleitor(String(d).repeat(12)).validate().reason).toBe('known_invalid');
        }
    });

    it('validate() returns a rich result with no metadata', () => {
        expect(new TituloEleitor('1234 5678 1295').validate()).toEqual({
            valid: true,
            reason: null,
            normalized: '123456781295',
            meta: null,
        });
    });

    it('allow-listed values are valid and carry no metadata', () => {
        const r = new TituloEleitor('123').allowList(['123']).validate();
        expect(r.valid).toBe(true);
        expect(r.meta).toBeNull();
    });

    it('allowList()/denyList() match regardless of formatting (both sides sanitized)', () => {
        expect(new TituloEleitor('123456781294').allowList(['1234 5678 1294']).isValid()).toBe(
            true,
        );
        expect(
            new TituloEleitor('1234 5678 1295').denyList(['123456781295']).validate().reason,
        ).toBe('denied');
    });

    it('validateOrFail() returns undefined when valid', () => {
        expect(new TituloEleitor('123456781295').validateOrFail()).toBeUndefined();
    });

    it('validateOrFail() throws with structured context', () => {
        try {
            new TituloEleitor('1234 5678 1294').validateOrFail();
            expect.unreachable();
        } catch (e) {
            expect(e).toBeInstanceOf(ValidationException);
            const ve = e as ValidationException;
            expect(ve.document).toBe('titulo-eleitor');
            expect(ve.reason).toBe('bad_check_digit');
            expect(ve.normalized).toBe('123456781294');
            expect(ve.message).toBe('titulo-eleitor: bad_check_digit');
        }
    });

    it('exposes the raw value via raw()', () => {
        expect(new TituloEleitor('1234 5678 1295').raw()).toBe('1234 5678 1295');
    });

    it('strip() returns the canonical unformatted value', () => {
        expect(new TituloEleitor('1234 5678 1295').strip()).toBe('123456781295');
        expect(new TituloEleitor('123456781295').strip()).toBe('123456781295');
    });

    it('format() has no mask: it returns the digits alone', () => {
        expect(new TituloEleitor('1234 5678 1295').format()).toBe('123456781295');
        expect(new TituloEleitor('123456781295').format()).toBe('123456781295');
        expect(new TituloEleitor('12.3').format()).toBe('123');
    });

    it('reports a non-string input as invalid_format', () => {
        for (const input of [null, undefined, 123456781295, { v: 1 }]) {
            const doc = new TituloEleitor(input as unknown as string);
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
        for (const value of ['1'.repeat(MB), 'a'.repeat(MB), '1 '.repeat(MB / 2)]) {
            const tituloEleitor = new TituloEleitor(value).denyList(['0']).allowList(['1']);
            const result = tituloEleitor.validate();
            expect(result.reason).toBe('wrong_length');
            expect(result.normalized).toBe(value.replace(/\D/g, ''));
            expect(tituloEleitor.format()).toBe(result.normalized);
        }
    });
});

describe('TituloEleitor.generate()', () => {
    it('generates valid numbers (500 samples)', () => {
        for (let i = 0; i < 500; i++) {
            const value = TituloEleitor.generate();
            expect(value).toMatch(/^\d{12}$/);
            expect(new TituloEleitor(value).isValid(), value).toBe(true);
            const uf = Number(value.slice(8, 10));
            expect(uf).toBeGreaterThanOrEqual(1);
            expect(uf).toBeLessThanOrEqual(28);
        }
    });

    it('builds the check digits from the sequential number and the state code', () => {
        draw(12345678, 12);
        expect(TituloEleitor.generate()).toBe('123456781295');
        draw(31415926, 12);
        expect(TituloEleitor.generate()).toBe('314159261260');
    });

    it('pads a short sequential number and state code with zeros', () => {
        draw(6, 4);
        expect(TituloEleitor.generate()).toBe('000000060400');
        draw(1, 1);
        expect(TituloEleitor.generate()).toBe('000000010191');
    });

    it('reaches both ends of the ranges', () => {
        draw(99999999, 28);
        expect(TituloEleitor.generate()).toBe('999999992801');
    });

    it('returns the same digits when asked for the formatted form (there is no mask)', () => {
        draw(12345678, 12);
        expect(TituloEleitor.generate(true)).toBe('123456781295');
    });
});
