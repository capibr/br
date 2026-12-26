import { afterEach, describe, it, expect, vi } from 'vitest';
import { ValidationException } from '@capibr/core';
import { Ie } from '../src/ie.js';
import { InvalidStateRuleException } from '../src/invalid-state-rule-exception.js';
import { StateEnum, type StateInput, type StateUf } from '../src/state.js';

afterEach(() => {
    vi.restoreAllMocks();
});

/** Faz Math.random() devolver, em ordem, valores que randomInt() transforma em `draws`. */
function drawInts(draws: Array<[value: number, max: number]>) {
    const spy = vi.spyOn(Math, 'random');
    for (const [value, max] of draws) {
        // randomInt(0, max) é floor(r * (max + 1)): o meio da faixa do valor.
        spy.mockReturnValueOnce((value + 0.5) / (max + 1));
    }
    return spy;
}

/**
 * Os sorteios que generate() faz para `ie`: a faixa do tamanho e depois cada dígito após o prefixo.
 */
function drawsFor(
    ie: string,
    prefix: string,
    lengthIndex: number,
    lengths: number,
): Array<[number, number]> {
    return [
        [lengthIndex, lengths - 1],
        ...ie
            .slice(prefix.length)
            .split('')
            .map((d): [number, number] => [Number(d), 9]),
    ];
}

const UFS = Object.keys(StateEnum) as StateUf[];

describe(Ie.name, () => {
    it('validates a valid IE of each state (masked and unmasked)', () => {
        expect(new Ie('343.173.196.450', 'SP').isValid()).toBe(true);
        expect(new Ie('343173196450', StateEnum.SP).isValid()).toBe(true);
        expect(new Ie('P-01100424.3/002', 'SP').isValid()).toBe(true);
        expect(new Ie('062.307.904/0081', 'MG').isValid()).toBe(true);
    });

    it('rejects every failure with bad_check_digit (length, prefix, digits)', () => {
        expect(new Ie('34317319645', 'SP').validate().reason).toBe('bad_check_digit');
        expect(new Ie('0200000000054', 'AC').validate().reason).toBe('bad_check_digit');
        expect(new Ie('000000000', 'CE').validate().reason).toBe('bad_check_digit');
        expect(new Ie('343173196451', 'SP').validate().reason).toBe('bad_check_digit');
        expect(new Ie('', 'SP').validate().reason).toBe('bad_check_digit');
    });

    it('validate() returns normalized digits and the UF as metadata', () => {
        expect(new Ie('343.173.196.450', 'sp').validate()).toEqual({
            valid: true,
            reason: null,
            normalized: '343173196450',
            meta: {
                uf: 'SP',
                type: null,
                brand: null,
                keyType: null,
                isHeadOffice: null,
                isAlphanumeric: null,
                pattern: null,
            },
        });
    });

    it('exposes raw(), strip() and format() (no mask: format() is the stripped value)', () => {
        const ie = new Ie(' 343.173.196-450 ', 'SP');
        expect(ie.raw()).toBe(' 343.173.196-450 ');
        expect(ie.strip()).toBe('343173196450');
        expect(ie.format()).toBe('343173196450');
    });

    it('allowList() and denyList() override the result (format-agnostic)', () => {
        expect(new Ie('209644418', 'GO').allowList(['209.644.418']).isValid()).toBe(true);
        expect(new Ie('209644419', 'GO').denyList(['209-644-419']).validate().reason).toBe(
            'denied',
        );
        expect(new Ie('209644418', 'GO').allowList(['209644418']).validate().meta).toBeNull();
    });

    it('validateOrFail() passes, throws with context, and respects the lists', () => {
        expect(new Ie('209644419', 'GO').validateOrFail()).toBeUndefined();
        expect(() => new Ie('209644418', 'GO').validateOrFail()).toThrow(ValidationException);
        expect(() => new Ie('209644418', 'GO').validateOrFail()).toThrow('ie: bad_check_digit');
        expect(new Ie('209644418', 'GO').allowList(['209644418']).validateOrFail()).toBeUndefined();
        expect(() => new Ie('209644419', 'GO').denyList(['209644419']).validateOrFail()).toThrow(
            ValidationException,
        );
    });

    it('reports a value that is not a string as invalid_format', () => {
        for (const input of [null, undefined, 343173196450, { v: 1 }]) {
            const ie = new Ie(input as unknown as string, 'SP');
            expect(ie.validate()).toEqual({
                valid: false,
                reason: 'invalid_format',
                normalized: '',
                meta: null,
            });
            expect(ie.format()).toBe('');
        }
    });

    it('answers a 1 MB input in linear time, without backtracking', () => {
        const MB = 1024 * 1024;
        for (const value of ['1'.repeat(MB), 'P'.repeat(MB), '1.'.repeat(MB / 2)]) {
            const ie = new Ie(value, 'SP').denyList(['0']).allowList(['1']);
            const result = ie.validate();
            expect(result.reason).toBe('bad_check_digit');
            expect(result.normalized).toBe(value.replace(/\D/g, ''));
        }
    });

    describe('state', () => {
        it('takes the IBGE code or the UF abbreviation, in any case and padding', () => {
            for (const uf of UFS) {
                const value = Ie.generate(uf);
                const code = StateEnum[uf];
                for (const state of [
                    uf,
                    uf.toLowerCase(),
                    ` ${uf}\t`,
                    code,
                    String(code),
                    `0${code}`,
                ]) {
                    expect(new Ie(value, state).validate().meta?.uf, `${uf} as ${state}`).toBe(uf);
                }
            }
        });

        it('throws InvalidStateRuleException (unknown_uf) with the normalized value', () => {
            try {
                new Ie('343.173.196.450', 'XX');
                expect.unreachable();
            } catch (e) {
                expect(e).toBeInstanceOf(InvalidStateRuleException);
                expect(e).toBeInstanceOf(ValidationException);
                const error = e as InvalidStateRuleException;
                expect(error.name).toBe('InvalidStateRuleException');
                expect(error.document).toBe('ie');
                expect(error.reason).toBe('unknown_uf');
                expect(error.normalized).toBe('343173196450');
                expect(error.message).toBe('ie: unknown_uf');
            }
        });

        it.each([
            'XX',
            '',
            '  ',
            'S P',
            'SP1',
            '99',
            '+35',
            '35X',
            '0x23',
            '5e1',
            'constructor',
            '__proto__',
            'toString',
            0,
            99,
            35.5,
            Number.NaN,
        ])('rejects the state %j', (state) => {
            expect(() => new Ie('343173196450', state)).toThrow(InvalidStateRuleException);
            expect(() => Ie.generate(state)).toThrow(InvalidStateRuleException);
        });

        it('rejects a state that is neither a string nor a number (plain JavaScript)', () => {
            for (const state of [null, undefined, true, { SP: 35 }, ['SP']]) {
                expect(() => new Ie('343173196450', state as unknown as StateInput)).toThrow(
                    InvalidStateRuleException,
                );
            }
        });

        it('defaults the exception arguments to ie and an empty value', () => {
            const error = new InvalidStateRuleException();
            expect(error.document).toBe('ie');
            expect(error.normalized).toBe('');
        });
    });
});

describe('Ie.generate()', () => {
    it('generates valid, unmasked numbers for every state', () => {
        for (const uf of UFS) {
            for (let i = 0; i < 20; i++) {
                const value = Ie.generate(uf);
                expect(value, uf).toMatch(/^\d+$/);
                expect(new Ie(value, uf).isValid(), `${uf} ${value}`).toBe(true);
            }
        }
    });

    it('draws every length a state accepts and keeps its fixed leading digits', () => {
        const lengths = new Set<number>();
        for (let i = 0; i < 60; i++) {
            lengths.add(Ie.generate('RO').length);
            expect(Ie.generate('RN').startsWith('20')).toBe(true);
            expect(Ie.generate('AC').startsWith('01')).toBe(true);
        }
        expect([...lengths].sort((a, b) => a - b)).toEqual([9, 14]);
    });

    it('builds the number from the drawn length and digits', () => {
        // RO aceita 9 e 14 dígitos: a segunda faixa é 14.
        const spy = drawInts(drawsFor('00000000625213', '', 1, 2));
        expect(Ie.generate('RO')).toBe('00000000625213');
        expect(spy).toHaveBeenCalledTimes(15);
    });

    it('starts from the prefix and draws only the digits after it', () => {
        const spy = drawInts(drawsFor('2000400400', '20', 1, 2));
        expect(Ie.generate('rn')).toBe('2000400400');
        expect(spy).toHaveBeenCalledTimes(9);
    });

    it('draws again until the number is valid', () => {
        // Primeiro sorteio: 343173196451 (dígito verificador errado); segundo: 343173196450.
        const spy = drawInts([
            ...drawsFor('343173196451', '', 0, 1),
            ...drawsFor('343173196450', '', 0, 1),
        ]);
        expect(Ie.generate(StateEnum.SP)).toBe('343173196450');
        expect(spy).toHaveBeenCalledTimes(26);
    });

    it('throws InvalidStateRuleException with an empty value for an unknown state', () => {
        try {
            Ie.generate('XX');
            expect.unreachable();
        } catch (e) {
            expect(e).toBeInstanceOf(InvalidStateRuleException);
            expect((e as InvalidStateRuleException).document).toBe('ie');
            expect((e as InvalidStateRuleException).normalized).toBe('');
        }
    });
});
