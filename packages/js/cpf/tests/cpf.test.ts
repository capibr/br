import { afterEach, describe, it, expect, vi } from 'vitest';
import { ValidationException } from '@capibr/core';
import { Cpf } from '../src/cpf.js';

afterEach(() => {
    vi.restoreAllMocks();
});

describe(Cpf.name, () => {
    it('validates CPF (masked and unmasked) as true', () => {
        expect(new Cpf('864.600.120-24').isValid()).toBe(true);
        expect(new Cpf('71031347070').isValid()).toBe(true);
        expect(new Cpf('93011581088').isValid()).toBe(true);
        expect(new Cpf('745.508.470-69').isValid()).toBe(true);
    });

    it('rejects CPF with wrong check digits (DV)', () => {
        expect(new Cpf('323.543.123-43').isValid()).toBe(false);
        expect(new Cpf('98273487634').isValid()).toBe(false);
    });

    it('rejects CPF with wrong length', () => {
        expect(new Cpf('9999999999').isValid()).toBe(false);
        expect(new Cpf('123456789012').isValid()).toBe(false);
    });

    it('rejects CPF made of repeated digits', () => {
        expect(new Cpf('00000000000').isValid()).toBe(false);
        expect(new Cpf('11111111111').isValid()).toBe(false);
        expect(new Cpf('222.222.222-22').isValid()).toBe(false);
    });

    it('rejects every all-same-digit sequence with known_invalid', () => {
        for (let d = 0; d <= 9; d++) {
            expect(new Cpf(String(d).repeat(11)).validate().reason).toBe('known_invalid');
        }
    });

    it('rejects empty or non-sense strings', () => {
        expect(new Cpf('').isValid()).toBe(false);
        expect(new Cpf('   ').isValid()).toBe(false);
    });

    it('exposes the raw value via raw()', () => {
        expect(new Cpf('864.600.120-24').raw()).toBe('864.600.120-24');
    });

    it('ignores non-digit characters before validating', () => {
        expect(new Cpf('864.600.120-24').isValid()).toBe(true);
        expect(new Cpf('  864 600-120..24 \n\t').isValid()).toBe(true);
        expect(new Cpf('86460012024').isValid()).toBe(true);
    });

    it('handles rest1 == 0 edge case (dv1 forced to 0)', () => {
        expect(new Cpf('00000001406').isValid()).toBe(true);
    });

    it('handles rest1 == 1 edge case (dv1 forced to 0)', () => {
        expect(new Cpf('00000000604').isValid()).toBe(true);
    });

    it('handles rest2 == 0 edge case (dv2 forced to 0)', () => {
        expect(new Cpf('00000001910').isValid()).toBe(true);
    });

    it('handles rest2 == 1 edge case (dv2 forced to 0)', () => {
        expect(new Cpf('00000001830').isValid()).toBe(true);
    });

    it('validates diverse CPFs to kill weight mutations', () => {
        expect(new Cpf('10000000019').isValid()).toBe(true);
        expect(new Cpf('10087654300').isValid()).toBe(true);
        expect(new Cpf('10175308667').isValid()).toBe(true);
        expect(new Cpf('10262962934').isValid()).toBe(true);
        expect(new Cpf('10350617244').isValid()).toBe(true);
        expect(new Cpf('10438271530').isValid()).toBe(true);
    });

    it('handles rest1 == 2 edge case (dv1 forced to 9)', () => {
        expect(new Cpf('00000000191').isValid()).toBe(true);
    });

    it('handles rest2 == 2 edge case (dv2 forced to 9)', () => {
        expect(new Cpf('00000000949').isValid()).toBe(true);
    });

    it('rejects CPF with correct dv1 but wrong dv2', () => {
        expect(new Cpf('86460012023').validate().reason).toBe('bad_check_digit');
    });

    it('rejects CPF with wrong dv1 but correct dv2', () => {
        expect(new Cpf('86460012008').validate().reason).toBe('bad_check_digit');
    });

    it('rejects CPF with valid digits but extra length', () => {
        expect(new Cpf('864600120240').validate().reason).toBe('wrong_length');
    });

    it('allowList() overrides an invalid result', () => {
        expect(new Cpf('323.543.123-43').allowList(['323.543.123-43']).isValid()).toBe(true);
    });

    it('allowList()/denyList() match regardless of formatting (both sides sanitized)', () => {
        expect(new Cpf('323.543.123-43').allowList(['32354312343']).isValid()).toBe(true);
        expect(new Cpf('86460012024').denyList(['864.600.120-24']).isValid()).toBe(false);
    });

    it('denyList() overrides a valid result', () => {
        expect(new Cpf('864.600.120-24').denyList(['864.600.120-24']).isValid()).toBe(false);
    });

    it('validateOrFail() returns undefined when valid', () => {
        expect(new Cpf('864.600.120-24').validateOrFail()).toBeUndefined();
    });

    it('validateOrFail() throws ValidationException when invalid', () => {
        expect(() => new Cpf('323.543.123-43').validateOrFail()).toThrow(ValidationException);
        expect(() => new Cpf('323.543.123-43').validateOrFail()).toThrow('cpf: bad_check_digit');
    });

    it('validateOrFail() respects allowList and denyList', () => {
        expect(
            new Cpf('323.543.123-43').allowList(['323.543.123-43']).validateOrFail(),
        ).toBeUndefined();
        expect(() =>
            new Cpf('864.600.120-24').denyList(['864.600.120-24']).validateOrFail(),
        ).toThrow(ValidationException);
    });

    it('validate() returns a rich result (valid: normalized + fiscal-region meta)', () => {
        const r = new Cpf('864.600.120-24').validate();
        expect(r.valid).toBe(true);
        expect(r.reason).toBeNull();
        expect(r.normalized).toBe('86460012024');
        expect(r.meta?.uf).toBe('RS'); // 9º dígito (índice 8) é 0 -> região fiscal RS
    });

    it('meta has the full fixed shape (all fields present, non-applicable ones null)', () => {
        expect(new Cpf('864.600.120-24').validate().meta).toEqual({
            uf: 'RS',
            type: null,
            brand: null,
            keyType: null,
            isHeadOffice: null,
            isAlphanumeric: null,
            pattern: null,
        });
    });

    it('maps every 9th digit to its fiscal region', () => {
        const expected: Record<string, string> = {
            '10000000019': 'RS',
            '10000000108': 'DF-GO-MS-MT-TO',
            '10000000280': 'AC-AM-AP-PA-RO-RR',
            '10000000361': 'CE-MA-PI',
            '10000000442': 'AL-PB-PE-RN',
            '10000000523': 'BA-SE',
            '10000000604': 'MG',
            '10000000795': 'ES-RJ',
            '10000000876': 'SP',
            '10000000957': 'PR-SC',
        };
        for (const [cpf, region] of Object.entries(expected)) {
            const r = new Cpf(cpf).validate();
            expect(r.valid, cpf).toBe(true);
            expect(r.meta?.uf, cpf).toBe(region);
        }
    });

    it('allow-listed values are valid but carry no metadata (meta is null)', () => {
        const r = new Cpf('123').allowList(['123']).validate();
        expect(r.valid).toBe(true);
        expect(r.meta).toBeNull();
    });

    it('validate() surfaces the reason on failure', () => {
        expect(new Cpf('9999999999').validate().reason).toBe('wrong_length');
        expect(new Cpf('00000000000').validate().reason).toBe('known_invalid');
        expect(new Cpf('323.543.123-43').validate().reason).toBe('bad_check_digit');
        expect(new Cpf('864.600.120-24').denyList(['86460012024']).validate().reason).toBe(
            'denied',
        );
    });

    it('validateOrFail() throws with structured context', () => {
        try {
            new Cpf('323.543.123-43').validateOrFail();
            expect.unreachable();
        } catch (e) {
            expect(e).toBeInstanceOf(ValidationException);
            const ve = e as ValidationException;
            expect(ve.document).toBe('cpf');
            expect(ve.reason).toBe('bad_check_digit');
            expect(ve.normalized).toBe('32354312343');
            expect(ve.message).toBe('cpf: bad_check_digit');
        }
    });

    it('strip() returns the canonical unformatted value', () => {
        expect(new Cpf('529.982.247-25').strip()).toBe('52998224725');
        expect(new Cpf('52998224725').strip()).toBe('52998224725');
    });

    it('format() applies the canonical mask', () => {
        expect(new Cpf('52998224725').format()).toBe('529.982.247-25');
        expect(new Cpf('529.982.247-25').format()).toBe('529.982.247-25');
    });

    it('format() is best-effort: returns the stripped value when it does not fit the mask', () => {
        expect(new Cpf('529').format()).toBe('529');
        expect(new Cpf('529982247250000').format()).toBe('529982247250000');
        expect(new Cpf('5299822472').format()).toBe('5299822472');
    });

    it('reports a non-string input as invalid_format', () => {
        for (const input of [null, undefined, 52998224725, { v: 1 }]) {
            const doc = new Cpf(input as unknown as string);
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
            const cpf = new Cpf(value).denyList(['0']).allowList(['1']);
            const result = cpf.validate();
            expect(result.reason).toBe('wrong_length');
            expect(result.normalized).toBe(value.replace(/\D/g, ''));
            expect(cpf.format()).toBe(result.normalized);
        }
    });
});

describe('Cpf.generate()', () => {
    it('generates valid numbers (500 samples)', () => {
        for (let i = 0; i < 500; i++) {
            const value = Cpf.generate();
            expect(value).toMatch(/^\d{11}$/);
            expect(new Cpf(value).isValid(), value).toBe(true);
        }
    });

    it('honors the formatted flag', () => {
        for (let i = 0; i < 50; i++) {
            const value = Cpf.generate(true);
            expect(value).toMatch(/^\d{3}\.\d{3}\.\d{3}-\d{2}$/);
            expect(new Cpf(value).isValid(), value).toBe(true);
        }
    });

    it('builds the check digits from the random base', () => {
        // floor(r * 10) dá o dígito: 0.55 -> 5, 0.25 -> 2, 0.95 -> 9, ...
        const draws = [0.55, 0.25, 0.95, 0.95, 0.85, 0.25, 0.25, 0.45, 0.75];
        const spy = vi.spyOn(Math, 'random');
        for (const r of draws) {
            spy.mockReturnValueOnce(r);
        }
        expect(Cpf.generate()).toBe('52998224725');
    });

    it('formats the generated number when asked', () => {
        const draws = [0.55, 0.25, 0.95, 0.95, 0.85, 0.25, 0.25, 0.45, 0.75];
        const spy = vi.spyOn(Math, 'random');
        for (const r of draws) {
            spy.mockReturnValueOnce(r);
        }
        expect(Cpf.generate(true)).toBe('529.982.247-25');
    });

    it('draws again when the base is one digit repeated nine times', () => {
        const spy = vi.spyOn(Math, 'random');
        // Primeira base: 111111111 (rejeitada). Segunda base: 529982247.
        for (let i = 0; i < 9; i++) {
            spy.mockReturnValueOnce(0.15);
        }
        for (const r of [0.55, 0.25, 0.95, 0.95, 0.85, 0.25, 0.25, 0.45, 0.75]) {
            spy.mockReturnValueOnce(r);
        }
        expect(Cpf.generate()).toBe('52998224725');
        expect(spy).toHaveBeenCalledTimes(18);
    });

    it('keeps a base where only some digits repeat', () => {
        const spy = vi.spyOn(Math, 'random');
        // 111111112: oito uns e um dois é uma base válida, então basta um sorteio.
        for (let i = 0; i < 8; i++) {
            spy.mockReturnValueOnce(0.15);
        }
        spy.mockReturnValueOnce(0.25);
        const value = Cpf.generate();
        expect(value.slice(0, 9)).toBe('111111112');
        expect(new Cpf(value).isValid()).toBe(true);
        expect(spy).toHaveBeenCalledTimes(9);
    });
});
