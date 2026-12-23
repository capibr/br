import { afterEach, describe, it, expect, vi } from 'vitest';
import { documentMeta, ValidationException } from '@capibr/core';
import { LicensePlate } from '../src/license-plate.js';

afterEach(() => {
    vi.restoreAllMocks();
});

/**
 * Faz Math.random() devolver, em ordem, os valores que sorteiam cada caractere de `plate`:
 * uma letra de A-Z (26 opções) ou um dígito de 0-9 (10 opções).
 */
function draw(plate: string): ReturnType<typeof vi.spyOn> {
    const spy = vi.spyOn(Math, 'random');
    for (const c of plate) {
        const letter = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ'.indexOf(c);
        spy.mockReturnValueOnce(letter >= 0 ? (letter + 0.5) / 26 : (Number(c) + 0.5) / 10);
    }
    return spy;
}

const MERCOSUL = documentMeta({ pattern: 'mercosul' });
const OLD = documentMeta({ pattern: 'old' });

describe(LicensePlate.name, () => {
    // Portados dos testes PlateMercosulValidation do identum.
    it('validates Mercosul plate masked and unmasked', () => {
        expect(new LicensePlate('BRA1A23').isValid()).toBe(true);
        expect(new LicensePlate('bra-1a23').isValid()).toBe(true);
        expect(new LicensePlate('ABC3D45').isValid()).toBe(true);
    });

    it('rejects wrong formats and lengths', () => {
        // O identum rejeitava 'ABC-1234', o layout antigo, que a Capibr passou a aceitar.
        expect(new LicensePlate('ABC-1234').isValid()).toBe(true);
        expect(new LicensePlate('AB1CD23').isValid()).toBe(false);
        expect(new LicensePlate('ABCD123').isValid()).toBe(false);
        expect(new LicensePlate('BRA1A2').isValid()).toBe(false);
        expect(new LicensePlate('BRA1A234').isValid()).toBe(false);
    });

    it('supports allowList() and denyList()', () => {
        expect(new LicensePlate('ABC1D23').allowList(['ABC1D23']).isValid()).toBe(true);

        const denied = new LicensePlate('BRA1A23').denyList(['BRA1A23']);
        expect(denied.isValid()).toBe(false);
        expect(() => denied.validateOrFail()).toThrow(ValidationException);
    });

    it('rejects all-digit 7-char string (correct length, wrong format)', () => {
        expect(new LicensePlate('1234567').isValid()).toBe(false);
    });

    it('validates minimum boundary plate format', () => {
        expect(new LicensePlate('AAA0A00').isValid()).toBe(true);
        expect(new LicensePlate('ZZZ9Z99').isValid()).toBe(true);
    });

    it('rejects empty string', () => {
        expect(new LicensePlate('').isValid()).toBe(false);
    });

    it('distinguishes wrong_length from invalid_format', () => {
        expect(new LicensePlate('BRA1A2').validate().reason).toBe('wrong_length');
        expect(new LicensePlate('BRA1A234').validate().reason).toBe('wrong_length');
        // O identum respondia invalid_format para 'ABC1234', o layout antigo.
        expect(new LicensePlate('ABC1234').validate().reason).toBeNull();
        expect(new LicensePlate('ABCD234').validate().reason).toBe('invalid_format');
        expect(new LicensePlate('1234567').validate().reason).toBe('invalid_format');
    });

    it('prefixes the thrown reason with the document name', () => {
        expect(() => new LicensePlate('ABCD234').validateOrFail()).toThrow(
            'license-plate: invalid_format',
        );
    });

    it('exposes the layout via meta.pattern', () => {
        expect(new LicensePlate('BRA1A23').validate().meta?.pattern).toBe('mercosul');
    });

    it('trims surrounding whitespace before validating', () => {
        expect(new LicensePlate('   BRA1A23   ').isValid()).toBe(true);
        expect(new LicensePlate('\tBRA1A23\n').strip()).toBe('BRA1A23');
    });

    // Testes da Capibr.
    it('checks every position of the Mercosul layout', () => {
        expect(new LicensePlate('1RA1A23').validate().reason).toBe('invalid_format');
        expect(new LicensePlate('B1A1A23').validate().reason).toBe('invalid_format');
        expect(new LicensePlate('BR11A23').validate().reason).toBe('invalid_format');
        expect(new LicensePlate('BRAAA23').validate().reason).toBe('invalid_format');
        expect(new LicensePlate('BRA11A3').validate().reason).toBe('invalid_format');
        expect(new LicensePlate('BRA1AA3').validate().reason).toBe('invalid_format');
        expect(new LicensePlate('BRA1A2A').validate().reason).toBe('invalid_format');
    });

    it('accepts the old layout (LLLNNNN), with or without its hyphen', () => {
        expect(new LicensePlate('ABC-1234').validate()).toEqual({
            valid: true,
            reason: null,
            normalized: 'ABC1234',
            meta: OLD,
        });
        expect(new LicensePlate('abc1234').validate().meta).toEqual(OLD);
        expect(new LicensePlate('AAA0000').validate().meta).toEqual(OLD);
        expect(new LicensePlate('ZZZ9999').validate().meta).toEqual(OLD);
        expect(new LicensePlate('BRA1A23').validate().meta).toEqual(MERCOSUL);
    });

    it('checks every position of the old layout', () => {
        expect(new LicensePlate('1BC1234').validate().reason).toBe('invalid_format');
        expect(new LicensePlate('A1C1234').validate().reason).toBe('invalid_format');
        expect(new LicensePlate('AB11234').validate().reason).toBe('invalid_format');
        expect(new LicensePlate('ABCA234').validate().reason).toBe('invalid_format');
        expect(new LicensePlate('ABC12A4').validate().reason).toBe('invalid_format');
        expect(new LicensePlate('ABC123A').validate().reason).toBe('invalid_format');
        expect(new LicensePlate('ABC-12345').validate().reason).toBe('wrong_length');
    });

    it('accepts every letter and digit in each position', () => {
        for (const c of 'ABCDEFGHIJKLMNOPQRSTUVWXYZ') {
            expect(new LicensePlate(`${c}${c}${c}0${c}00`).isValid(), c).toBe(true);
        }
        for (const d of '0123456789') {
            expect(new LicensePlate(`AAA${d}A${d}${d}`).isValid(), d).toBe(true);
            expect(new LicensePlate(`AAA${d}${d}${d}${d}`).validate().meta, d).toEqual(OLD);
        }
    });

    it('uppercases ASCII letters and removes every other character', () => {
        expect(new LicensePlate('b.r.a-1 a/2_3').strip()).toBe('BRA1A23');
        expect(new LicensePlate('Bra1a23').validate().normalized).toBe('BRA1A23');
    });

    it('removes non-ASCII characters instead of uppercasing them, as PHP does', () => {
        // Em JavaScript 'ß'.toUpperCase() é 'SS'; o strtoupper() do PHP não mexe nele.
        expect(new LicensePlate('ßB1C23').strip()).toBe('B1C23');
        expect(new LicensePlate('ßB1C23').validate().reason).toBe('wrong_length');
        expect(new LicensePlate('ıBC1D23').strip()).toBe('BC1D23');
        expect(new LicensePlate('ſBC1D23').strip()).toBe('BC1D23');
        expect(new LicensePlate('\uff21BC1D23').strip()).toBe('BC1D23');
        expect(new LicensePlate('ABC1D2\u0663').validate().reason).toBe('wrong_length');
        expect(new LicensePlate('BRA1A23é').validate().reason).toBeNull();
    });

    it('validate() returns a rich result with the layout', () => {
        expect(new LicensePlate('bra-1a23').validate()).toEqual({
            valid: true,
            reason: null,
            normalized: 'BRA1A23',
            meta: MERCOSUL,
        });
        expect(new LicensePlate('bra-1a2').validate()).toEqual({
            valid: false,
            reason: 'wrong_length',
            normalized: 'BRA1A2',
            meta: null,
        });
    });

    it('allowList()/denyList() match regardless of separators and letter case', () => {
        expect(new LicensePlate('BRA1A2').allowList(['bra-1a2']).isValid()).toBe(true);
        expect(new LicensePlate('bra-1a23').denyList(['BRA1A23']).validate().reason).toBe('denied');
    });

    it('allow-listed values are valid but carry no metadata', () => {
        const r = new LicensePlate('BRA1A23').allowList(['BRA1A23']).validate();
        expect(r.valid).toBe(true);
        expect(r.meta).toBeNull();
    });

    it('allowList() takes precedence over denyList()', () => {
        expect(
            new LicensePlate('BRA1A23').allowList(['BRA1A23']).denyList(['BRA1A23']).isValid(),
        ).toBe(true);
    });

    it('validateOrFail() throws with structured context', () => {
        try {
            new LicensePlate('abcd-234').validateOrFail();
            expect.unreachable();
        } catch (e) {
            expect(e).toBeInstanceOf(ValidationException);
            const ve = e as ValidationException;
            expect(ve.document).toBe('license-plate');
            expect(ve.reason).toBe('invalid_format');
            expect(ve.normalized).toBe('ABCD234');
        }
        expect(new LicensePlate('BRA1A23').validateOrFail()).toBeUndefined();
    });

    it('exposes the raw value via raw()', () => {
        expect(new LicensePlate(' bra-1a23 ').raw()).toBe(' bra-1a23 ');
    });

    it('format() writes the old plate with a hyphen and leaves the Mercosul plate as is', () => {
        expect(new LicensePlate('abc1234').format()).toBe('ABC-1234');
        expect(new LicensePlate('ABC-1234').format()).toBe('ABC-1234');
        expect(new LicensePlate('bra-1a23').format()).toBe('BRA1A23');
    });

    it('format() is best-effort: returns the normalized value when it does not fit', () => {
        expect(new LicensePlate('br').format()).toBe('BR');
        expect(new LicensePlate('ABC12345').format()).toBe('ABC12345');
        expect(new LicensePlate('XABC1234').format()).toBe('XABC1234');
        expect(new LicensePlate('ABCD234').format()).toBe('ABCD234');
        expect(new LicensePlate('AB11234').format()).toBe('AB11234');
        expect(new LicensePlate('ABC123A').format()).toBe('ABC123A');
    });

    it('reports a non-string input as invalid_format', () => {
        for (const input of [null, undefined, 1234567, { v: 1 }]) {
            const doc = new LicensePlate(input as unknown as string);
            expect(doc.validate()).toEqual({
                valid: false,
                reason: 'invalid_format',
                normalized: '',
                meta: null,
            });
            expect(doc.format()).toBe('');
        }
    });

    it('answers a 1 MB input in linear time', () => {
        const MB = 1024 * 1024;
        for (const value of ['A'.repeat(MB), 'a1'.repeat(MB / 2), '-'.repeat(MB)]) {
            const plate = new LicensePlate(value).denyList(['A']).allowList(['B']);
            const result = plate.validate();
            expect(result.reason).toBe('wrong_length');
            expect(plate.format()).toBe(result.normalized);
        }
    });
});

describe('LicensePlate.generate()', () => {
    it('produces the LLLNLNN layout by default (1000 samples)', () => {
        for (let i = 0; i < 1000; i++) {
            const plate = LicensePlate.generate();
            expect(plate).toMatch(/^[A-Z]{3}[0-9][A-Z][0-9]{2}$/);
            expect(new LicensePlate(plate).validate().meta, plate).toEqual(MERCOSUL);
        }
    });

    it('produces the old LLLNNNN layout when asked (1000 samples)', () => {
        for (let i = 0; i < 1000; i++) {
            const plate = LicensePlate.generate(false, true);
            expect(plate).toMatch(/^[A-Z]{3}[0-9]{4}$/);
            expect(new LicensePlate(plate).validate().meta, plate).toEqual(OLD);

            const formatted = LicensePlate.generate(true, true);
            expect(formatted).toMatch(/^[A-Z]{3}-[0-9]{4}$/);
            expect(new LicensePlate(formatted).validate().meta, formatted).toEqual(OLD);
        }
    });

    it('draws the old layout in order, with a digit in the fifth position', () => {
        const spy = draw('ABC1234');
        expect(LicensePlate.generate(undefined, true)).toBe('ABC1234');
        expect(spy).toHaveBeenCalledTimes(7);
        draw('ABC1234');
        expect(LicensePlate.generate(true, true)).toBe('ABC-1234');
    });

    it('draws each position in order', () => {
        const spy = draw('BRA1A23');
        expect(LicensePlate.generate()).toBe('BRA1A23');
        expect(spy).toHaveBeenCalledTimes(7);
    });

    it('returns the same plate when asked for the formatted form (no separator)', () => {
        draw('BRA1A23');
        expect(LicensePlate.generate(true)).toBe('BRA1A23');
    });

    it('reaches both ends of the alphabet and of the digits', () => {
        vi.spyOn(Math, 'random').mockReturnValue(0);
        expect(LicensePlate.generate()).toBe('AAA0A00');
        vi.spyOn(Math, 'random').mockReturnValue(0.999999);
        expect(LicensePlate.generate()).toBe('ZZZ9Z99');
    });
});
