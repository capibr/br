import { afterEach, describe, it, expect, vi } from 'vitest';
import { ValidationException } from '@capibr/core';
import { Pis } from '../src/pis.js';

afterEach(() => {
    vi.restoreAllMocks();
});

/** Makes Math.random() return, in order, the values that draw each digit of `digits`. */
function drawDigits(digits: string): ReturnType<typeof vi.spyOn> {
    const spy = vi.spyOn(Math, 'random');
    for (const d of digits) {
        spy.mockReturnValueOnce((Number(d) + 0.5) / 10);
    }
    return spy;
}

describe(Pis.name, () => {
    it('validates PIS (masked and unmasked) as true', () => {
        expect(new Pis('32995061589').isValid()).toBe(true);
        expect(new Pis('329.9506.158-9').isValid()).toBe(true);
        expect(new Pis('19121693121').isValid()).toBe(true);
        expect(new Pis('191.2169.312-1').isValid()).toBe(true);
        expect(new Pis('329.95061.58-9').isValid()).toBe(true);
    });

    it('hits the dv==10 and dv==11 edge cases (dv coerced to 0)', () => {
        expect(new Pis('40000000000').isValid()).toBe(true); // remainder 1, 11 - 1 = 10
        expect(new Pis('76000000000').isValid()).toBe(true); // remainder 0, 11 - 0 = 11
    });

    it('keeps 11 - remainder when it is a single digit', () => {
        expect(new Pis('00000000019').isValid()).toBe(true); // remainder 2, dv 9
        expect(new Pis('00000000108').isValid()).toBe(true); // remainder 3, dv 8
        expect(new Pis('12032531242').isValid()).toBe(true); // remainder 9, dv 2
    });

    it('rejects PIS with wrong DV or length or repeated digits', () => {
        expect(new Pis('32995061580').isValid()).toBe(false);
        expect(new Pis('19121693120').isValid()).toBe(false);
        expect(new Pis('3299506158').isValid()).toBe(false);
        expect(new Pis('329950615890').isValid()).toBe(false);
        expect(new Pis('00000000000').isValid()).toBe(false);
        expect(new Pis('11111111111').isValid()).toBe(false);
    });

    it('reports the reason of each rejection', () => {
        expect(new Pis('32995061580').validate().reason).toBe('bad_check_digit');
        expect(new Pis('40000000001').validate().reason).toBe('bad_check_digit');
        expect(new Pis('76000000001').validate().reason).toBe('bad_check_digit');
        expect(new Pis('3299506158').validate().reason).toBe('wrong_length');
        expect(new Pis('329950615890').validate().reason).toBe('wrong_length');
        expect(new Pis('').validate().reason).toBe('wrong_length');
        expect(new Pis('   ').validate().reason).toBe('wrong_length');
    });

    it('rejects every all-same-digit sequence with known_invalid', () => {
        for (let d = 0; d <= 9; d++) {
            expect(new Pis(String(d).repeat(11)).validate().reason).toBe('known_invalid');
        }
    });

    it('accepts a number where only some digits repeat', () => {
        // 1111111111 + dv: remainder of 1 * (3+2+9+8+7+6+5+4+3+2) = 49 is 5, dv 6.
        expect(new Pis('11111111116').isValid()).toBe(true);
    });

    it('ignores non-digits before validating', () => {
        expect(new Pis('329.9506.158-9').isValid()).toBe(true);
        expect(new Pis('  329 9506..158-9 \n\t').isValid()).toBe(true);
        expect(new Pis('32995061589').isValid()).toBe(true);
    });

    it('supports allowList and denyList with validateOrFail', () => {
        expect(new Pis('12345678901').allowList(['12345678901']).validateOrFail()).toBeUndefined();

        const bl = new Pis('19121693121').denyList(['19121693121']);
        expect(bl.isValid()).toBe(false);
        expect(() => bl.validateOrFail()).toThrow(ValidationException);
        expect(() => bl.validateOrFail()).toThrow('pis: denied');
    });

    it('allowList()/denyList() match regardless of formatting (both sides sanitized)', () => {
        expect(new Pis('329.95061.58-0').allowList(['32995061580']).isValid()).toBe(true);
        expect(new Pis('32995061589').denyList(['329.95061.58-9']).validate().reason).toBe(
            'denied',
        );
    });

    it('validates diverse PIS numbers to kill weight mutations', () => {
        expect(new Pis('10000000008').isValid()).toBe(true);
        expect(new Pis('10008765437').isValid()).toBe(true);
        expect(new Pis('10017530862').isValid()).toBe(true);
        expect(new Pis('10026296290').isValid()).toBe(true);
    });

    it('validate() returns a rich result with no metadata', () => {
        expect(new Pis('329.95061.58-9').validate()).toEqual({
            valid: true,
            reason: null,
            normalized: '32995061589',
            meta: null,
        });
    });

    it('allow-listed values are valid and carry no metadata', () => {
        const r = new Pis('123').allowList(['123']).validate();
        expect(r.valid).toBe(true);
        expect(r.meta).toBeNull();
    });

    it('validateOrFail() returns undefined when valid', () => {
        expect(new Pis('32995061589').validateOrFail()).toBeUndefined();
    });

    it('validateOrFail() throws with structured context', () => {
        try {
            new Pis('329.95061.58-0').validateOrFail();
            expect.unreachable();
        } catch (e) {
            expect(e).toBeInstanceOf(ValidationException);
            const ve = e as ValidationException;
            expect(ve.document).toBe('pis');
            expect(ve.reason).toBe('bad_check_digit');
            expect(ve.normalized).toBe('32995061580');
            expect(ve.message).toBe('pis: bad_check_digit');
        }
    });

    it('exposes the raw value via raw()', () => {
        expect(new Pis('329.95061.58-9').raw()).toBe('329.95061.58-9');
    });

    it('strip() returns the canonical unformatted value', () => {
        expect(new Pis('329.95061.58-9').strip()).toBe('32995061589');
        expect(new Pis('32995061589').strip()).toBe('32995061589');
    });

    it('format() applies the canonical mask', () => {
        expect(new Pis('32995061589').format()).toBe('329.95061.58-9');
        expect(new Pis('329.9506.158-9').format()).toBe('329.95061.58-9');
    });

    it('format() is best-effort: returns the stripped value when it does not fit the mask', () => {
        expect(new Pis('329').format()).toBe('329');
        expect(new Pis('3299506158').format()).toBe('3299506158');
        expect(new Pis('329950615890').format()).toBe('329950615890');
    });

    it('reports a non-string input as invalid_format', () => {
        for (const input of [null, undefined, 32995061589, { v: 1 }]) {
            const doc = new Pis(input as unknown as string);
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
            const pis = new Pis(value).denyList(['0']).allowList(['1']);
            const result = pis.validate();
            expect(result.reason).toBe('wrong_length');
            expect(result.normalized).toBe(value.replace(/\D/g, ''));
            expect(pis.format()).toBe(result.normalized);
        }
    });
});

describe('Pis.generate()', () => {
    it('generates valid numbers (500 samples)', () => {
        for (let i = 0; i < 500; i++) {
            const value = Pis.generate();
            expect(value).toMatch(/^\d{11}$/);
            expect(new Pis(value).isValid(), value).toBe(true);
        }
    });

    it('honors the formatted flag', () => {
        for (let i = 0; i < 50; i++) {
            const value = Pis.generate(true);
            expect(value).toMatch(/^\d{3}\.\d{5}\.\d{2}-\d$/);
            expect(new Pis(value).isValid(), value).toBe(true);
        }
    });

    it('builds the check digit from the random base', () => {
        drawDigits('3299506158');
        expect(Pis.generate()).toBe('32995061589');
    });

    it('turns a check digit of 10 or 11 into 0', () => {
        drawDigits('4000000000');
        expect(Pis.generate()).toBe('40000000000');
        drawDigits('7600000000');
        expect(Pis.generate()).toBe('76000000000');
    });

    it('formats the generated number when asked', () => {
        drawDigits('3299506158');
        expect(Pis.generate(true)).toBe('329.95061.58-9');
    });

    it('draws again when the base is one digit repeated ten times', () => {
        const spy = drawDigits('1111111111' + '3299506158');
        expect(Pis.generate()).toBe('32995061589');
        expect(spy).toHaveBeenCalledTimes(20);
    });

    it('keeps a base where only some digits repeat', () => {
        const spy = drawDigits('1111111112');
        const value = Pis.generate();
        expect(value.slice(0, 10)).toBe('1111111112');
        expect(new Pis(value).isValid()).toBe(true);
        expect(spy).toHaveBeenCalledTimes(10);
    });
});
