import { afterEach, describe, it, expect, vi } from 'vitest';
import { ValidationException } from '@capibr/core';
import { Cnh } from '../src/cnh.js';

afterEach(() => {
    vi.restoreAllMocks();
});

/** Faz Math.random() devolver, em ordem, os valores que sorteiam `digits` entre 0-9. */
function draw(digits: number[]): ReturnType<typeof vi.spyOn> {
    const spy = vi.spyOn(Math, 'random');
    for (const d of digits) {
        spy.mockReturnValueOnce((d + 0.5) / 10);
    }
    return spy;
}

/** Os dígitos de `value` como números. */
function digitsOf(value: string): number[] {
    return [...value].map(Number);
}

describe(Cnh.name, () => {
    // Portados dos testes CNHValidation do identum.
    it('validates CNH numbers as true (unmasked and with noise)', () => {
        expect(new Cnh('22522791508').isValid()).toBe(true);
        expect(new Cnh('12345678900').isValid()).toBe(true);
        expect(new Cnh('  225227915-08 ').isValid()).toBe(true);
    });

    it('rejects wrong check digits (DV mismatch)', () => {
        expect(new Cnh('22522791509').isValid()).toBe(false);
        expect(new Cnh('92079525000').isValid()).toBe(false);
    });

    it('rejects wrong lengths and repeated sequences', () => {
        expect(new Cnh('2252279150').isValid()).toBe(false);
        expect(new Cnh('225227915080').isValid()).toBe(false);
        expect(new Cnh('00000000000').isValid()).toBe(false);
        expect(new Cnh('11111111111').isValid()).toBe(false);
    });

    it('allowList() short-circuits to valid even if the check digits are wrong', () => {
        const v = new Cnh('99999999999').allowList(['99999999999']);
        expect(v.isValid()).toBe(true);
        expect(v.validateOrFail()).toBeUndefined();
    });

    it('denyList() short-circuits to invalid even if the number is valid', () => {
        const v = new Cnh('22522791508').denyList(['22522791508']);
        expect(v.isValid()).toBe(false);
        expect(() => v.validateOrFail()).toThrow(ValidationException);
        expect(() => v.validateOrFail()).toThrow('cnh: denied');
    });

    it('validateOrFail() returns undefined for valid and throws for invalid', () => {
        expect(new Cnh('12345678900').validateOrFail()).toBeUndefined();
        expect(() => new Cnh('92079525000').validateOrFail()).toThrow(ValidationException);
        expect(() => new Cnh('92079525000').validateOrFail()).toThrow('cnh: bad_check_digit');
    });

    it('hits the DV2 adjustment that wraps (DV1 overflows and DV2 - 2 < 0 adds 9)', () => {
        expect(new Cnh('10005500000').isValid()).toBe(true);
    });

    it('hits the DV2 adjustment that subtracts 2 (DV1 overflows and DV2 - 2 >= 0)', () => {
        expect(new Cnh('10000003600').isValid()).toBe(true);
    });

    it('turns a DV2 of 10 into 0 without a DV1 overflow', () => {
        expect(new Cnh('10000001550').isValid()).toBe(true);
    });

    it('keeps a DV1 of 9 (boundary, not an overflow)', () => {
        expect(new Cnh('00000000994').isValid()).toBe(true);
    });

    it('keeps a DV2 of 9 without a DV1 overflow (boundary, not turned into 0)', () => {
        expect(new Cnh('90000000049').isValid()).toBe(true);
    });

    it('rejects a CNH with a wrong DV1 but a correct DV2', () => {
        expect(new Cnh('22522791518').isValid()).toBe(false);
    });

    it('rejects a CNH with valid digits but extra length', () => {
        expect(new Cnh('225227915080').isValid()).toBe(false);
    });

    // Testes da Capibr.
    it('gives every DV2 remainder its digit, without a DV1 overflow', () => {
        const cases = [
            '00000001460',
            '10000000091',
            '92000000092',
            '30000000053',
            '00000001244',
            '50000000015',
            '00000000886',
            '00000000227',
            '00000001028',
            '90000000049',
            '00000000660',
        ];
        for (const value of cases) {
            expect(new Cnh(value).validate().reason, value).toBeNull();
        }
    });

    it('gives every DV2 remainder its adjusted digit when DV1 overflows', () => {
        // Resto de 0 a 10 da soma do DV2, em ordem: 0 -> 9, 1 -> 10 -> 0, 2 -> 0, ..., 10 -> 8.
        const cases = [
            '00000017409',
            '00000018200',
            '73000000000',
            '00000001801',
            '00000002602',
            '00000003403',
            '00000004204',
            '32000000005',
            '12100000006',
            '94100000007',
            '58000000008',
        ];
        for (const value of cases) {
            expect(new Cnh(value).validate().reason, value).toBeNull();
        }
    });

    it('rejects each wrong second digit when DV1 overflows', () => {
        for (let d = 0; d <= 9; d++) {
            const value = `0000001740${d}`;
            expect(new Cnh(value).isValid(), value).toBe(d === 9);
        }
    });

    it('rejects every other pair of check digits for a base', () => {
        for (const base of ['225227915', '100055000', '000000017', '000000006']) {
            const valid = [];
            for (let dv = 0; dv < 100; dv++) {
                const value = base + String(dv).padStart(2, '0');
                if (new Cnh(value).isValid()) {
                    valid.push(value);
                }
            }
            expect(valid, base).toHaveLength(1);
        }
    });

    it('rejects every all-same-digit sequence with known_invalid', () => {
        for (let d = 0; d <= 9; d++) {
            expect(new Cnh(String(d).repeat(11)).validate().reason).toBe('known_invalid');
        }
    });

    it('keeps a value where only some digits repeat', () => {
        expect(new Cnh('00000000660').validate().reason).toBeNull();
        expect(new Cnh('11111111112').validate().reason).toBe('bad_check_digit');
    });

    it('checks the length before the repeated digits', () => {
        expect(new Cnh('1111111111').validate().reason).toBe('wrong_length');
        expect(new Cnh('111111111111').validate().reason).toBe('wrong_length');
        expect(new Cnh('').validate().reason).toBe('wrong_length');
    });

    it('removes every character that is not a digit, ASCII or not', () => {
        expect(new Cnh('CNH 225.227.915/08').strip()).toBe('22522791508');
        expect(new Cnh('22522791508é').validate().reason).toBeNull();
        expect(new Cnh('\u0662\uff122522791508').strip()).toBe('2522791508');
    });

    it('validate() returns a rich result with null metadata', () => {
        expect(new Cnh('225.227.915-08').validate()).toEqual({
            valid: true,
            reason: null,
            normalized: '22522791508',
            meta: null,
        });
        expect(new Cnh('225.227.915-09').validate()).toEqual({
            valid: false,
            reason: 'bad_check_digit',
            normalized: '22522791509',
            meta: null,
        });
    });

    it('allowList()/denyList() match regardless of formatting', () => {
        expect(new Cnh('22522791509').allowList(['225.227.915-09']).isValid()).toBe(true);
        expect(new Cnh('225.227.915-08').denyList(['22522791508']).validate().reason).toBe(
            'denied',
        );
    });

    it('allowList() takes precedence over denyList()', () => {
        const v = new Cnh('22522791508').allowList(['22522791508']).denyList(['22522791508']);
        expect(v.isValid()).toBe(true);
    });

    it('validateOrFail() throws with structured context', () => {
        try {
            new Cnh('225.227.915-09').validateOrFail();
            expect.unreachable();
        } catch (e) {
            expect(e).toBeInstanceOf(ValidationException);
            const ve = e as ValidationException;
            expect(ve.document).toBe('cnh');
            expect(ve.reason).toBe('bad_check_digit');
            expect(ve.normalized).toBe('22522791509');
        }
    });

    it('exposes the raw value via raw()', () => {
        expect(new Cnh(' 225.227.915-08 ').raw()).toBe(' 225.227.915-08 ');
    });

    it('format() has no mask: returns the digits', () => {
        expect(new Cnh('225.227.915-08').format()).toBe('22522791508');
        expect(new Cnh('22522791508').format()).toBe('22522791508');
        expect(new Cnh('2252').format()).toBe('2252');
    });

    it('reports a non-string input as invalid_format', () => {
        for (const input of [null, undefined, 22522791508, { v: 1 }]) {
            const doc = new Cnh(input as unknown as string);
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
        for (const value of ['1'.repeat(MB), 'a'.repeat(MB), '1.'.repeat(MB / 2)]) {
            const cnh = new Cnh(value).denyList(['0']).allowList(['1']);
            const result = cnh.validate();
            expect(result.valid).toBe(false);
            expect(cnh.format()).toBe(result.normalized);
        }
    });
});

describe('Cnh.generate()', () => {
    it('generates valid numbers (1000 samples)', () => {
        for (let i = 0; i < 1000; i++) {
            const value = Cnh.generate();
            expect(value).toMatch(/^\d{11}$/);
            expect(new Cnh(value).validate().reason, value).toBeNull();
        }
    });

    it('builds the check digits from the random base', () => {
        const spy = draw(digitsOf('225227915'));
        expect(Cnh.generate()).toBe('22522791508');
        expect(spy).toHaveBeenCalledTimes(9);
    });

    it('builds the adjusted check digits when DV1 overflows', () => {
        draw(digitsOf('100055000'));
        expect(Cnh.generate()).toBe('10005500000');
        draw(digitsOf('000000174'));
        expect(Cnh.generate()).toBe('00000017409');
    });

    it('draws again when the base is one digit repeated nine times', () => {
        const spy = draw([...Array(9).fill(7), ...digitsOf('225227915')]);
        expect(Cnh.generate()).toBe('22522791508');
        expect(spy).toHaveBeenCalledTimes(18);
    });

    it('keeps a base where only some digits repeat', () => {
        const spy = draw(digitsOf('000000006'));
        expect(Cnh.generate()).toBe('00000000660');
        expect(spy).toHaveBeenCalledTimes(9);
    });
});
