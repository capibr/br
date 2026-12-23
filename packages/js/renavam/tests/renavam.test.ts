import { afterEach, describe, it, expect, vi } from 'vitest';
import { ValidationException } from '@capibr/core';
import { Renavam } from '../src/renavam.js';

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

describe(Renavam.name, () => {
    // Portados dos testes RenavamValidation do identum.
    it('validates RENAVAM (masked and unmasked) as true', () => {
        expect(new Renavam('60390908553').isValid()).toBe(true);
        expect(new Renavam('34118026873').isValid()).toBe(true);
        expect(new Renavam('44666210669').isValid()).toBe(true);
        expect(new Renavam(' 6039 0908-553 ').isValid()).toBe(true);
        expect(new Renavam('34.118.026-873').isValid()).toBe(true);
    });

    it('rejects wrong check digit (DV mismatch)', () => {
        expect(new Renavam('60390908550').isValid()).toBe(false);
        expect(new Renavam('34118026870').isValid()).toBe(false);
    });

    it('rejects wrong length and repeated sequences', () => {
        expect(new Renavam('6039090855').isValid()).toBe(false);
        expect(new Renavam('603909085530').isValid()).toBe(false);
        expect(new Renavam('00000000000').isValid()).toBe(false);
        expect(new Renavam('11111111111').isValid()).toBe(false);
    });

    it('ignores non-digit characters before validating', () => {
        expect(new Renavam('341.180.268-73').isValid()).toBe(true);
        expect(new Renavam('  341 180..268-73 \n\t').isValid()).toBe(true);
        expect(new Renavam('34118026873').isValid()).toBe(true);
    });

    it('supports allowList() and denyList() with validateOrFail()', () => {
        expect(new Renavam('12345678901').allowList(['12345678901']).validateOrFail()).toBe(
            undefined,
        );

        const denied = new Renavam('60390908553').denyList(['60390908553']);
        expect(denied.isValid()).toBe(false);
        expect(() => denied.validateOrFail()).toThrow(ValidationException);
        expect(() => denied.validateOrFail()).toThrow('renavam: denied');
    });

    it('turns a check digit of 10 or more into 0', () => {
        expect(new Renavam('00100000010').isValid()).toBe(true);
    });

    it('validates diverse RENAVAMs to kill weight mutations', () => {
        expect(new Renavam('10000000008').isValid()).toBe(true);
        expect(new Renavam('10876543210').isValid()).toBe(true);
        expect(new Renavam('11753086420').isValid()).toBe(true);
        expect(new Renavam('12629629637').isValid()).toBe(true);
    });

    // Testes da Capibr.
    it('gives each base position its weight (3, 2, 9, 8, 7, 6, 5, 4, 3, 2 from the left)', () => {
        // Um único 1 em cada posição: a soma é o peso e o dígito é 11 menos o peso.
        const expected = ['8', '9', '2', '3', '4', '5', '6', '7', '8', '9'];
        for (let i = 0; i < 10; i++) {
            const base = '0'.repeat(i) + '1' + '0'.repeat(9 - i);
            expect(new Renavam(base + expected[i]).validate().reason, base).toBeNull();
        }
    });

    it('turns 11 minus the remainder into 0 when it is 10 or 11', () => {
        // 0010000001: soma 9 + 2 = 11, resto 0, 11 - 0 = 11.
        expect(new Renavam('00100000010').validate().reason).toBeNull();
        expect(new Renavam('00100000011').validate().reason).toBe('bad_check_digit');
        // 0000000006: soma 12, resto 1, 11 - 1 = 10.
        expect(new Renavam('00000000060').validate().reason).toBeNull();
        expect(new Renavam('00000000061').validate().reason).toBe('bad_check_digit');
        // 0000000005: soma 10, resto 10, 11 - 10 = 1 (mantido).
        expect(new Renavam('00000000051').validate().reason).toBeNull();
    });

    it('rejects every other check digit for a base', () => {
        for (const base of ['6039090855', '0010000001', '0000000006']) {
            const valid = [];
            for (let dv = 0; dv <= 9; dv++) {
                if (new Renavam(base + dv).isValid()) {
                    valid.push(dv);
                }
            }
            expect(valid, base).toHaveLength(1);
        }
    });

    it('rejects every all-same-digit sequence with known_invalid', () => {
        for (let d = 0; d <= 9; d++) {
            expect(new Renavam(String(d).repeat(11)).validate().reason).toBe('known_invalid');
        }
    });

    it('keeps a value where only some digits repeat', () => {
        expect(new Renavam('00000000019').validate().reason).toBeNull();
        expect(new Renavam('11111111112').validate().reason).toBe('bad_check_digit');
    });

    it('checks the length before the repeated digits', () => {
        expect(new Renavam('1111111111').validate().reason).toBe('wrong_length');
        expect(new Renavam('111111111111').validate().reason).toBe('wrong_length');
        expect(new Renavam('').validate().reason).toBe('wrong_length');
    });

    it('needs the 11 digits: a 9-digit RENAVAM without its leading zeros is wrong_length', () => {
        expect(new Renavam('390908550').validate().reason).toBe('wrong_length');
        expect(new Renavam('00390908550').validate().reason).toBeNull();
    });

    it('removes every character that is not a digit, ASCII or not', () => {
        expect(new Renavam('RENAVAM 603.909.085-53').strip()).toBe('60390908553');
        expect(new Renavam('60390908553é').validate().reason).toBeNull();
        expect(new Renavam('\u0662\uff1260390908553').strip()).toBe('60390908553');
    });

    it('validate() returns a rich result with null metadata', () => {
        expect(new Renavam('6039090855-3').validate()).toEqual({
            valid: true,
            reason: null,
            normalized: '60390908553',
            meta: null,
        });
        expect(new Renavam('6039090855-0').validate()).toEqual({
            valid: false,
            reason: 'bad_check_digit',
            normalized: '60390908550',
            meta: null,
        });
    });

    it('allowList()/denyList() match regardless of formatting', () => {
        expect(new Renavam('60390908550').allowList(['6039090855-0']).isValid()).toBe(true);
        expect(new Renavam('6039090855-3').denyList(['60390908553']).validate().reason).toBe(
            'denied',
        );
    });

    it('allowList() takes precedence over denyList()', () => {
        const v = new Renavam('60390908553').allowList(['60390908553']).denyList(['60390908553']);
        expect(v.isValid()).toBe(true);
    });

    it('validateOrFail() throws with structured context', () => {
        try {
            new Renavam('6039090855-0').validateOrFail();
            expect.unreachable();
        } catch (e) {
            expect(e).toBeInstanceOf(ValidationException);
            const ve = e as ValidationException;
            expect(ve.document).toBe('renavam');
            expect(ve.reason).toBe('bad_check_digit');
            expect(ve.normalized).toBe('60390908550');
        }
    });

    it('exposes the raw value via raw()', () => {
        expect(new Renavam(' 6039090855-3 ').raw()).toBe(' 6039090855-3 ');
    });

    it('format() has no mask: returns the digits', () => {
        expect(new Renavam('6039090855-3').format()).toBe('60390908553');
        expect(new Renavam('6039').format()).toBe('6039');
    });

    it('reports a non-string input as invalid_format', () => {
        for (const input of [null, undefined, 60390908553, { v: 1 }]) {
            const doc = new Renavam(input as unknown as string);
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
            const renavam = new Renavam(value).denyList(['0']).allowList(['1']);
            const result = renavam.validate();
            expect(result.valid).toBe(false);
            expect(renavam.format()).toBe(result.normalized);
        }
    });
});

describe('Renavam.generate()', () => {
    it('generates valid numbers (1000 samples)', () => {
        for (let i = 0; i < 1000; i++) {
            const value = Renavam.generate();
            expect(value).toMatch(/^\d{11}$/);
            expect(new Renavam(value).validate().reason, value).toBeNull();
        }
    });

    it('returns the same digits when asked for the formatted form (no mask)', () => {
        draw(digitsOf('6039090855'));
        expect(Renavam.generate(true)).toBe('60390908553');
        draw(digitsOf('6039090855'));
        expect(Renavam.generate(false)).toBe('60390908553');
    });

    it('builds the check digit from the random base', () => {
        const spy = draw(digitsOf('6039090855'));
        expect(Renavam.generate()).toBe('60390908553');
        expect(spy).toHaveBeenCalledTimes(10);
    });

    it('turns a check digit of 10 or 11 into 0', () => {
        draw(digitsOf('0010000001'));
        expect(Renavam.generate()).toBe('00100000010');
        draw(digitsOf('0000000006'));
        expect(Renavam.generate()).toBe('00000000060');
    });

    it('draws again when the base is one digit repeated ten times', () => {
        const spy = draw([...Array(10).fill(4), ...digitsOf('6039090855')]);
        expect(Renavam.generate()).toBe('60390908553');
        expect(spy).toHaveBeenCalledTimes(20);
    });

    it('keeps a base where only some digits repeat', () => {
        const spy = draw(digitsOf('0000000001'));
        expect(Renavam.generate()).toBe('00000000019');
        expect(spy).toHaveBeenCalledTimes(10);
    });
});
