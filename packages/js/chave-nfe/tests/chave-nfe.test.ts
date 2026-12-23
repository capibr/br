import { afterEach, describe, it, expect, vi } from 'vitest';
import { ValidationException } from '@capibr/core';
import { ChaveNfe } from '../src/chave-nfe.js';

afterEach(() => {
    vi.restoreAllMocks();
});

/** Faz Math.random() devolver, em ordem, os valores que sorteiam `indexes` entre `size` opções. */
function draw(draws: Array<[number, number]>): void {
    const spy = vi.spyOn(Math, 'random');
    for (const [size, i] of draws) {
        spy.mockReturnValueOnce((i + 0.5) / size);
    }
}

/** O exemplo resolvido do MOC (Manual de Orientação do Contribuinte) da NF-e e da NFC-e. */
const MOC = '52060433009911002506550120000007800267301615';
const MODELS = ['55', '57', '58', '62', '63', '64', '65', '66', '67', '75', '76', '99'];

describe(ChaveNfe.name, () => {
    it('validates the worked example of the MOC', () => {
        expect(new ChaveNfe(MOC).isValid()).toBe(true);
        expect(new ChaveNfe(MOC).validate().meta?.uf).toBe('GO');
    });

    it('removes each separator: ASCII whitespace, dot, slash and hyphen', () => {
        for (const sep of ['\t', '\n', '\v', '\f', '\r', ' ', '.', '/', '-']) {
            const value = `${MOC.slice(0, 4)}${sep}${MOC.slice(4, 20)}${sep}${MOC.slice(20)}`;
            expect(new ChaveNfe(value).strip(), JSON.stringify(sep)).toBe(MOC);
        }
    });

    it('keeps any other character, so that it is reported as invalid_format', () => {
        for (const other of ['_', ',', '\\', '\0', '\u00a0', '\ufeff']) {
            const value = `${MOC.slice(0, 43)}${other}`;
            expect(new ChaveNfe(value).strip(), JSON.stringify(other)).toBe(value);
        }
    });

    it('uppercases ASCII letters only', () => {
        expect(new ChaveNfe('ab').strip()).toBe('AB');
        expect(new ChaveNfe('é').strip()).toBe('é');
        expect(new ChaveNfe('ß').strip()).toBe('ß');
    });

    it('counts the length in UTF-8 bytes, as PHP does', () => {
        expect(new ChaveNfe(`${MOC.slice(0, 42)}é`).validate().reason).toBe('invalid_format');
        expect(new ChaveNfe(`${MOC.slice(0, 43)}é`).validate().reason).toBe('wrong_length');
    });

    it('throws a ValidationException with the reason from validateOrFail()', () => {
        expect(() => new ChaveNfe(MOC).validateOrFail()).not.toThrow();
        try {
            new ChaveNfe('123').validateOrFail();
            expect.unreachable();
        } catch (e) {
            expect(e).toBeInstanceOf(ValidationException);
            expect((e as ValidationException).document).toBe('chave-nfe');
            expect((e as ValidationException).reason).toBe('wrong_length');
        }
    });

    it('honours the allow and deny lists; parse() reads the key itself', () => {
        expect(new ChaveNfe(MOC).denyList([new ChaveNfe(MOC).format()]).validate().reason).toBe(
            'denied',
        );
        expect(new ChaveNfe(MOC).denyList([MOC]).parse()?.uf).toBe('GO');
        const allowed = new ChaveNfe('abc').allowList(['ABC']);
        expect(allowed.validate()).toEqual({
            valid: true,
            reason: null,
            normalized: 'ABC',
            meta: null,
        });
        expect(allowed.parse()).toBeNull();
    });

    it('reports invalid_format for a value that is not a string', () => {
        expect(new ChaveNfe(42 as unknown as string).validate().reason).toBe('invalid_format');
    });

    it('masks only 44 letters and digits', () => {
        expect(new ChaveNfe(MOC.toLowerCase()).format()).toBe(
            '5206 0433 0099 1100 2506 5501 2000 0007 8002 6730 1615',
        );
        expect(new ChaveNfe(MOC.slice(0, 43)).format()).toBe(MOC.slice(0, 43));
        expect(new ChaveNfe(`${MOC.slice(0, 43)}_`).format()).toBe(`${MOC.slice(0, 43)}_`);
        expect(new ChaveNfe(`${MOC}0`).format()).toBe(`${MOC}0`);
        expect(new ChaveNfe(`_${MOC}`).format()).toBe(`_${MOC}`);
    });

    it('decodes the state of each of the 27 IBGE codes', () => {
        const ufs: Record<string, string> = {
            '11': 'RO',
            '12': 'AC',
            '13': 'AM',
            '14': 'RR',
            '15': 'PA',
            '16': 'AP',
            '17': 'TO',
            '21': 'MA',
            '22': 'PI',
            '23': 'CE',
            '24': 'RN',
            '25': 'PB',
            '26': 'PE',
            '27': 'AL',
            '28': 'SE',
            '29': 'BA',
            '31': 'MG',
            '32': 'ES',
            '33': 'RJ',
            '35': 'SP',
            '41': 'PR',
            '42': 'SC',
            '43': 'RS',
            '50': 'MS',
            '51': 'MT',
            '52': 'GO',
            '53': 'DF',
        };
        const seen = new Set<string>();
        for (let i = 0; seen.size < 27 && i < 20_000; i++) {
            const result = new ChaveNfe(ChaveNfe.generate()).validate();
            const code = result.normalized.slice(0, 2);
            expect(result.meta?.uf, code).toBe(ufs[code]);
            seen.add(code);
        }
        expect(seen.size).toBe(27);
    });

    it('generates an unformatted key with a numeric CNPJ by default', () => {
        for (let i = 0; i < 20; i++) {
            expect(ChaveNfe.generate()).toMatch(/^\d{20}55\d{22}$/);
        }
    });

    it('generates valid keys of every model (50 samples each)', () => {
        for (const model of MODELS) {
            for (let i = 0; i < 50; i++) {
                const info = new ChaveNfe(ChaveNfe.generate(model)).parse();
                expect(info?.model).toBe(model);
                expect(info?.issuerType).toBe('cnpj');
                expect(info?.month).toBeGreaterThanOrEqual(1);
                expect(info?.month).toBeLessThanOrEqual(12);
            }
        }
    });

    it('generates keys with an alphanumeric CNPJ when asked', () => {
        for (let i = 0; i < 50; i++) {
            const result = new ChaveNfe(ChaveNfe.generate('55', false, true)).validate();
            expect(result.valid).toBe(true);
            expect(result.meta?.isAlphanumeric).toBe(true);
        }
    });

    it('draws the state and the month from their whole ranges', () => {
        draw([
            [27, 0],
            [10, 0],
            [10, 0],
            [12, 0],
        ]);
        expect(ChaveNfe.generate()).toMatch(/^110001/);
        draw([
            [27, 26],
            [10, 9],
            [10, 9],
            [12, 11],
        ]);
        expect(ChaveNfe.generate()).toMatch(/^539912/);
    });

    it('throws a RangeError for an unknown model', () => {
        expect(() => ChaveNfe.generate('01')).toThrow(new RangeError('Unknown model: 01'));
        expect(() => ChaveNfe.generate('toString')).toThrow(RangeError);
    });
});
