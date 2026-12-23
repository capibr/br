import { afterEach, describe, it, expect, vi } from 'vitest';
import { ValidationException } from '@capibr/core';
import { Cnpj } from '../src/cnpj.js';

afterEach(() => {
    vi.restoreAllMocks();
});

/** Faz Math.random() devolver, em ordem, os valores que sorteiam `indexes` entre `size` opções. */
function draw(size: number, indexes: number[]): ReturnType<typeof vi.spyOn> {
    const spy = vi.spyOn(Math, 'random');
    for (const i of indexes) {
        spy.mockReturnValueOnce((i + 0.5) / size);
    }
    return spy;
}

/** Índice de cada caractere de `chars` em 0-9A-Z. */
function indexesOf(chars: string): number[] {
    return [...chars].map((c) => '0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ'.indexOf(c));
}

describe(Cnpj.name, () => {
    it('validates numeric CNPJ (masked and unmasked) as true', () => {
        expect(new Cnpj('84.773.274/0001-03').isValid()).toBe(true);
        expect(new Cnpj('31.605.328/0001-65').isValid()).toBe(true);
        expect(new Cnpj('52838678000141').isValid()).toBe(true);
        expect(new Cnpj('40.670.922/0001-20').isValid()).toBe(true);
    });

    it('validates alphanumeric CNPJ as true', () => {
        expect(new Cnpj('A0000000000032').isValid()).toBe(true);
        expect(new Cnpj('a0.000.000/0000-32').isValid()).toBe(true);
        expect(new Cnpj('12.ABC.345/01DE-35').isValid()).toBe(true);
        expect(new Cnpj('ABCDEFGHIJKL80').isValid()).toBe(true);
    });

    it('rejects CNPJ with wrong check digits (numeric and alphanumeric)', () => {
        expect(new Cnpj('46.543.423/0001-22').validate().reason).toBe('bad_check_digit');
        expect(new Cnpj('09387424300012').validate().reason).toBe('bad_check_digit');
        expect(new Cnpj('A0000000000033').validate().reason).toBe('bad_check_digit');
    });

    it('rejects CNPJ with wrong length', () => {
        expect(new Cnpj('9999999999999').validate().reason).toBe('wrong_length');
        expect(new Cnpj('123456789012345').validate().reason).toBe('wrong_length');
        expect(new Cnpj('').validate().reason).toBe('wrong_length');
        expect(new Cnpj('847732740001030').validate().reason).toBe('wrong_length');
    });

    it('rejects numeric CNPJ made of repeated digits', () => {
        expect(new Cnpj('00000000000000').isValid()).toBe(false);
        expect(new Cnpj('11111111111111').isValid()).toBe(false);
        expect(new Cnpj('22.222.222/2222-22').isValid()).toBe(false);
    });

    it('rejects every all-same-digit sequence with known_invalid', () => {
        for (let d = 0; d <= 9; d++) {
            expect(new Cnpj(String(d).repeat(14)).validate().reason).toBe('known_invalid');
        }
    });

    it('keeps a value where only some digits repeat', () => {
        expect(new Cnpj('00000000000191').validate().reason).toBeNull();
        expect(new Cnpj('11111111111112').validate().reason).toBe('bad_check_digit');
    });

    it('rejects letters in DV positions (must be digits)', () => {
        expect(new Cnpj('A00000000000AA').validate().reason).toBe('invalid_format');
        expect(new Cnpj('0000000000000A').validate().reason).toBe('invalid_format');
        expect(new Cnpj('000000000000A0').validate().reason).toBe('invalid_format');
    });

    it('rejects an invalid character in the body (alphanumeric positions)', () => {
        expect(new Cnpj('A@0000000000032').validate().reason).toBe('wrong_length');
        expect(new Cnpj('A@000000000032').validate().reason).toBe('invalid_format');
        expect(new Cnpj('AA00#000000032').validate().reason).toBe('invalid_format');
        expect(new Cnpj('84773274000_03').validate().reason).toBe('invalid_format');
        expect(new Cnpj('_4773274000103').validate().reason).toBe('invalid_format');
    });

    it('accepts digits and letters in every body position', () => {
        expect(new Cnpj('AB12CD34EF5602').validate().reason).toBeNull();
        expect(new Cnpj('84773274000103').validate().reason).toBeNull();
    });

    it('ignores separators before validating', () => {
        expect(new Cnpj('84.773.274/0001-03').isValid()).toBe(true);
        expect(new Cnpj('  84 773.274//0001-03 \n\t').isValid()).toBe(true);
        expect(new Cnpj('84773274000103').isValid()).toBe(true);
    });

    it('removes each separator: ASCII whitespace, dot, slash and hyphen', () => {
        for (const sep of ['\t', '\n', '\v', '\f', '\r', ' ', '.', '/', '-']) {
            const value = `84${sep}773274${sep}0001${sep}03`;
            expect(new Cnpj(value).strip(), JSON.stringify(sep)).toBe('84773274000103');
            expect(new Cnpj(value).isValid(), JSON.stringify(sep)).toBe(true);
        }
    });

    it('keeps any other character, so that it is reported as invalid_format', () => {
        for (const other of ['_', ',', '\\', '\0', '\u00a0', '\u2028', '\ufeff']) {
            const value = `8477327400010${other}`;
            expect(new Cnpj(value).strip(), JSON.stringify(other)).toBe(value);
        }
        expect(new Cnpj('8477327400010_').validate().reason).toBe('invalid_format');
    });

    it('uppercases ASCII letters only', () => {
        expect(new Cnpj('ab.cde.fgh/ijkl-80').strip()).toBe('ABCDEFGHIJKL80');
        expect(new Cnpj('ab.cde.fgh/ijkl-80').isValid()).toBe(true);
        expect(new Cnpj('é').strip()).toBe('é');
        expect(new Cnpj('ß').strip()).toBe('ß');
    });

    it('counts the length in UTF-8 bytes, as PHP does', () => {
        // 'é' é uma unidade UTF-16, mas dois bytes UTF-8.
        expect(new Cnpj('é' + '1'.repeat(12)).validate().reason).toBe('invalid_format');
        expect(new Cnpj('é' + '1'.repeat(13)).validate().reason).toBe('wrong_length');
        expect(new Cnpj('8477327400010é').validate().reason).toBe('wrong_length');
        expect(new Cnpj('847732740001é').validate().reason).toBe('invalid_format');
    });

    it('allowList() makes the value valid regardless of domain logic', () => {
        const v = new Cnpj('46.543.423/0001-22').allowList(['46.543.423/0001-22']);
        expect(v.isValid()).toBe(true);
    });

    it('denyList() makes the value invalid regardless of domain logic', () => {
        const r = new Cnpj('84.773.274/0001-03').denyList(['84.773.274/0001-03']).validate();
        expect(r.valid).toBe(false);
        expect(r.reason).toBe('denied');
    });

    it('allowList() takes precedence over denyList() when both contain the raw value', () => {
        const v = new Cnpj('84.773.274/0001-03')
            .allowList(['84.773.274/0001-03'])
            .denyList(['84.773.274/0001-03']);
        expect(v.isValid()).toBe(true);
    });

    it('allowList()/denyList() match regardless of formatting and letter case', () => {
        expect(new Cnpj('46.543.423/0001-22').allowList(['46543423000122']).isValid()).toBe(true);
        expect(new Cnpj('a0000000000032').denyList(['A0.000.000/0000-32']).validate().reason).toBe(
            'denied',
        );
    });

    it('allow-listed values are valid but carry no metadata (meta is null)', () => {
        const r = new Cnpj('123').allowList(['123']).validate();
        expect(r.valid).toBe(true);
        expect(r.meta).toBeNull();
    });

    it('validateOrFail() returns undefined when valid', () => {
        expect(new Cnpj('52838678000141').validateOrFail()).toBeUndefined();
        expect(new Cnpj('A0000000000032').validateOrFail()).toBeUndefined();
    });

    it('validateOrFail() throws when invalid', () => {
        expect(() => new Cnpj('09387424300012').validateOrFail()).toThrow(ValidationException);
        expect(() => new Cnpj('09387424300012').validateOrFail()).toThrow('cnpj: bad_check_digit');
    });

    it('validateOrFail() throws with structured context', () => {
        try {
            new Cnpj('09.387.424/3000-12').validateOrFail();
            expect.unreachable();
        } catch (e) {
            expect(e).toBeInstanceOf(ValidationException);
            const ve = e as ValidationException;
            expect(ve.document).toBe('cnpj');
            expect(ve.reason).toBe('bad_check_digit');
            expect(ve.normalized).toBe('09387424300012');
        }
    });

    it('validateOrFail() respects allowList and denyList', () => {
        expect(
            new Cnpj('09387424300012').allowList(['09387424300012']).validateOrFail(),
        ).toBeUndefined();
        expect(() =>
            new Cnpj('84.773.274/0001-03').denyList(['84.773.274/0001-03']).validateOrFail(),
        ).toThrow(ValidationException);
    });

    it('handles rest1 == 0 edge case (dv1 forced to 0)', () => {
        expect(new Cnpj('00000000001406').isValid()).toBe(true);
    });

    it('handles rest1 == 1 edge case (dv1 forced to 0)', () => {
        expect(new Cnpj('00000000000604').isValid()).toBe(true);
    });

    it('handles rest2 == 0 edge case (dv2 forced to 0)', () => {
        expect(new Cnpj('00000000001910').isValid()).toBe(true);
    });

    it('handles rest2 == 1 edge case (dv2 forced to 0)', () => {
        expect(new Cnpj('00000000001830').isValid()).toBe(true);
    });

    it('handles rest1 == 2 edge case (dv1 forced to 9)', () => {
        expect(new Cnpj('00000000000191').isValid()).toBe(true);
    });

    it('handles rest2 == 2 edge case (dv2 forced to 9)', () => {
        expect(new Cnpj('00000000000949').isValid()).toBe(true);
    });

    it('validates CNPJ with Z in body (charCode boundary)', () => {
        expect(new Cnpj('Z0000000000001').isValid()).toBe(true);
    });

    it('validates diverse CNPJs to kill weight mutations', () => {
        expect(new Cnpj('10000000000064').isValid()).toBe(true);
        expect(new Cnpj('10000765432131').isValid()).toBe(true);
        expect(new Cnpj('10001530864200').isValid()).toBe(true);
        expect(new Cnpj('10002296296318').isValid()).toBe(true);
        expect(new Cnpj('10003061728402').isValid()).toBe(true);
        expect(new Cnpj('10003827160576').isValid()).toBe(true);
    });

    it('rejects CNPJ with correct dv1 but wrong dv2', () => {
        expect(new Cnpj('84773274000102').validate().reason).toBe('bad_check_digit');
    });

    it('rejects CNPJ with wrong dv1 but correct dv2', () => {
        expect(new Cnpj('84773274000113').validate().reason).toBe('bad_check_digit');
        expect(new Cnpj('84773274000111').validate().reason).toBe('bad_check_digit');
    });

    it('validate() returns a rich result with the CNPJ metadata', () => {
        expect(new Cnpj('84.773.274/0001-03').validate()).toEqual({
            valid: true,
            reason: null,
            normalized: '84773274000103',
            meta: {
                uf: null,
                type: null,
                brand: null,
                keyType: null,
                isHeadOffice: true,
                isAlphanumeric: false,
                pattern: null,
            },
        });
    });

    it('meta.isHeadOffice is true only for the order number 0001', () => {
        expect(new Cnpj('84773274000103').validate().meta?.isHeadOffice).toBe(true);
        expect(new Cnpj('12ABC34501DE35').validate().meta?.isHeadOffice).toBe(false);
        expect(new Cnpj('10000765432131').validate().meta?.isHeadOffice).toBe(false);
        expect(new Cnpj('00000000000191').validate().meta?.isHeadOffice).toBe(true);
    });

    it('meta.isAlphanumeric is true when any letter is present', () => {
        expect(new Cnpj('84773274000103').validate().meta?.isAlphanumeric).toBe(false);
        expect(new Cnpj('A0000000000032').validate().meta?.isAlphanumeric).toBe(true);
        expect(new Cnpj('12ABC34501DE35').validate().meta?.isAlphanumeric).toBe(true);
    });

    it('meta is null for an invalid value', () => {
        expect(new Cnpj('84773274000104').validate().meta).toBeNull();
    });

    it('exposes the raw value via raw()', () => {
        expect(new Cnpj(' a0.000.000/0000-32 ').raw()).toBe(' a0.000.000/0000-32 ');
    });

    it('strip() returns the canonical unformatted value', () => {
        expect(new Cnpj('84.773.274/0001-03').strip()).toBe('84773274000103');
        expect(new Cnpj('a0.000.000/0000-32').strip()).toBe('A0000000000032');
    });

    it('format() applies the canonical mask (numeric and alphanumeric)', () => {
        expect(new Cnpj('84773274000103').format()).toBe('84.773.274/0001-03');
        expect(new Cnpj('A0000000000032').format()).toBe('A0.000.000/0000-32');
        expect(new Cnpj('12abc34501de35').format()).toBe('12.ABC.345/01DE-35');
        expect(new Cnpj('ABCDEFGHIJKL80').format()).toBe('AB.CDE.FGH/IJKL-80');
        expect(new Cnpj('84.773.274/0001-03').format()).toBe('84.773.274/0001-03');
    });

    it('format() is best-effort: returns the stripped value when it does not fit the mask', () => {
        expect(new Cnpj('847').format()).toBe('847');
        expect(new Cnpj('X84773274000103').format()).toBe('X84773274000103');
        expect(new Cnpj('847732740001030').format()).toBe('847732740001030');
        expect(new Cnpj('8477327400010A').format()).toBe('8477327400010A');
        expect(new Cnpj('847732740001A3').format()).toBe('847732740001A3');
        expect(new Cnpj('8477327400_103').format()).toBe('8477327400_103');
        expect(new Cnpj('84773274_00103').format()).toBe('84773274_00103');
        expect(new Cnpj('84773_74000103').format()).toBe('84773_74000103');
        expect(new Cnpj('8_773274000103').format()).toBe('8_773274000103');
    });

    it('reports a non-string input as invalid_format', () => {
        for (const input of [null, undefined, 84773274000103, { v: 1 }]) {
            const doc = new Cnpj(input as unknown as string);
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
        for (const value of ['1'.repeat(MB), 'a'.repeat(MB), '1.'.repeat(MB / 2), ' '.repeat(MB)]) {
            const cnpj = new Cnpj(value).denyList(['0']).allowList(['1']);
            const result = cnpj.validate();
            expect(result.reason).toBe('wrong_length');
            expect(cnpj.format()).toBe(result.normalized);
        }
    });
});

describe('Cnpj.generate()', () => {
    it('generates valid numeric numbers (500 samples)', () => {
        for (let i = 0; i < 500; i++) {
            const value = Cnpj.generate();
            expect(value).toMatch(/^\d{14}$/);
            const result = new Cnpj(value).validate();
            expect(result.valid, value).toBe(true);
            expect(result.meta?.isAlphanumeric, value).toBe(false);
        }
    });

    it('generates valid alphanumeric numbers with at least one letter (500 samples)', () => {
        for (let i = 0; i < 500; i++) {
            const value = Cnpj.generate(false, true);
            expect(value).toMatch(/^[0-9A-Z]{12}\d{2}$/);
            const result = new Cnpj(value).validate();
            expect(result.valid, value).toBe(true);
            expect(result.meta?.isAlphanumeric, value).toBe(true);
        }
    });

    it('honors the formatted flag', () => {
        for (let i = 0; i < 50; i++) {
            const value = Cnpj.generate(true);
            expect(value).toMatch(/^\d{2}\.\d{3}\.\d{3}\/\d{4}-\d{2}$/);
            expect(new Cnpj(value).isValid(), value).toBe(true);

            const alpha = Cnpj.generate(true, true);
            expect(alpha).toMatch(/^[0-9A-Z]{2}\.[0-9A-Z]{3}\.[0-9A-Z]{3}\/[0-9A-Z]{4}-\d{2}$/);
            expect(new Cnpj(alpha).isValid(), alpha).toBe(true);
        }
    });

    it('builds the check digits from the random base', () => {
        draw(10, [8, 4, 7, 7, 3, 2, 7, 4, 0, 0, 0, 1]);
        expect(Cnpj.generate()).toBe('84773274000103');
    });

    it('formats the generated number when asked', () => {
        draw(10, [8, 4, 7, 7, 3, 2, 7, 4, 0, 0, 0, 1]);
        expect(Cnpj.generate(true)).toBe('84.773.274/0001-03');
    });

    it('draws again when the numeric base is one digit repeated twelve times', () => {
        const spy = draw(10, [...Array(12).fill(1), 8, 4, 7, 7, 3, 2, 7, 4, 0, 0, 0, 1]);
        expect(Cnpj.generate()).toBe('84773274000103');
        expect(spy).toHaveBeenCalledTimes(24);
    });

    it('keeps a numeric base where only some digits repeat', () => {
        const spy = draw(10, [...Array(11).fill(0), 1]);
        expect(Cnpj.generate()).toBe('00000000000191');
        expect(spy).toHaveBeenCalledTimes(12);
    });

    it('draws the alphanumeric body from 0-9 and A-Z', () => {
        draw(36, indexesOf('12ABC34501DE'));
        expect(Cnpj.generate(false, true)).toBe('12ABC34501DE35');
    });

    it('formats the alphanumeric number when asked', () => {
        draw(36, indexesOf('12ABC34501DE'));
        expect(Cnpj.generate(true, true)).toBe('12.ABC.345/01DE-35');
    });

    it('reaches both ends of the alphabet', () => {
        draw(36, indexesOf('Z00000000000'));
        expect(Cnpj.generate(false, true)).toBe('Z0000000000001');
        vi.spyOn(Math, 'random').mockReturnValue(0.999999);
        expect(Cnpj.generate(false, true)).toBe('ZZZZZZZZZZZZ62');
    });

    it('draws again when the alphanumeric body has no letter', () => {
        const spy = draw(36, indexesOf('847732740001A00000000000'));
        expect(Cnpj.generate(false, true)).toBe('A0000000000032');
        expect(spy).toHaveBeenCalledTimes(24);
    });

    it('keeps an alphanumeric body with a single letter, even in the last position', () => {
        const spy = draw(36, indexesOf('00000000000A'));
        const value = Cnpj.generate(false, true);
        expect(value.slice(0, 12)).toBe('00000000000A');
        expect(new Cnpj(value).isValid()).toBe(true);
        expect(spy).toHaveBeenCalledTimes(12);
    });

    it('keeps an alphanumeric body made of one letter repeated', () => {
        const spy = draw(36, indexesOf('AAAAAAAAAAAA'));
        const value = Cnpj.generate(false, true);
        expect(value).toBe('AAAAAAAAAAAA45');
        expect(new Cnpj(value).isValid()).toBe(true);
        expect(spy).toHaveBeenCalledTimes(12);
    });
});
