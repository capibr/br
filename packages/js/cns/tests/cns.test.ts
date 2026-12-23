import { afterEach, describe, it, expect, vi } from 'vitest';
import { ValidationException } from '@capibr/core';
import { Cns } from '../src/cns.js';

afterEach(() => {
    vi.restoreAllMocks();
});

/**
 * Faz Math.random() sortear `head`: o primeiro dígito entre 7-9 (randomInt(7, 9)) e depois
 * cada dígito seguinte entre 0-9.
 */
function drawHead(head: string): ReturnType<typeof vi.spyOn> {
    const spy = vi.spyOn(Math, 'random');
    spy.mockReturnValueOnce((Number(head[0]) - 7 + 0.5) / 3);
    for (const d of head.slice(1)) {
        spy.mockReturnValueOnce((Number(d) + 0.5) / 10);
    }
    return spy;
}

describe(Cns.name, () => {
    it('validates CNS starting with 1/2 (definitive) and 7 (provisional)', () => {
        expect(new Cns('100000000060018').isValid()).toBe(true);
        expect(new Cns('100000000000007').isValid()).toBe(true);
        expect(new Cns('700000000000005').isValid()).toBe(true);
        expect(new Cns(' 1000 0000 0060-018 ').isValid()).toBe(true);
        expect(new Cns('7000 0000 0000-005').isValid()).toBe(true);
    });

    it('rejects wrong check logic or start digit', () => {
        expect(new Cns('100000000060019').isValid()).toBe(false);
        expect(new Cns('700000000000004').isValid()).toBe(false);
        expect(new Cns('300000000000000').isValid()).toBe(false);
        expect(new Cns('10000000006001').isValid()).toBe(false);
        expect(new Cns('1000000000600180').isValid()).toBe(false);
    });

    it('allowList wins and denyList blocks even if domain logic disagrees', () => {
        expect(
            new Cns('300000000000000').allowList(['300000000000000']).validateOrFail(),
        ).toBeUndefined();

        const bl = new Cns('100000000000007').denyList(['100000000000007']);
        expect(bl.isValid()).toBe(false);
        expect(() => bl.validateOrFail()).toThrow(ValidationException);
        expect(() => bl.validateOrFail()).toThrow('cns: denied');
    });

    it('covers the dv==10 branch for 1/2 starters explicitly', () => {
        expect(new Cns('100000000060018').isValid()).toBe(true);
        expect(new Cns('298765432100018').isValid()).toBe(true);
    });

    it('hits dv==11 branch (definitive CNS with dv=0)', () => {
        expect(new Cns('100000000080000').isValid()).toBe(true);
        expect(new Cns('123456789010000').isValid()).toBe(true);
    });

    it('validates CNS starting with 2 (definitive)', () => {
        expect(new Cns('200000000000003').isValid()).toBe(true);
    });

    it('validates CNS starting with 8 (provisional)', () => {
        expect(new Cns('800000000000001').isValid()).toBe(true);
        expect(new Cns('898765432101233').isValid()).toBe(true);
    });

    it('validates CNS starting with 9 (provisional)', () => {
        expect(new Cns('900000000000008').isValid()).toBe(true);
    });

    it('rejects CNS starting with 4, 5, or 6', () => {
        expect(new Cns('400000000000000').isValid()).toBe(false);
        expect(new Cns('500000000000000').isValid()).toBe(false);
        expect(new Cns('600000000000000').isValid()).toBe(false);
    });

    it('rejects CNS starting with 3 even when sum%11==0 under provisional logic', () => {
        expect(new Cns('300000000000050').isValid()).toBe(false);
    });

    it('validates provisional CNS that would fail definitive logic', () => {
        expect(new Cns('700000000012100').isValid()).toBe(true);
        expect(new Cns('799999999999994').isValid()).toBe(true);
    });

    it('rejects CNS with valid digits but extra length', () => {
        expect(new Cns('1000000000600180').isValid()).toBe(false);
    });

    it('reports the reason of each rejection', () => {
        for (const first of ['0', '3', '4', '5', '6']) {
            expect(new Cns(first + '00000000000000').validate().reason, first).toBe(
                'invalid_format',
            );
        }
        expect(new Cns('100000000060019').validate().reason).toBe('bad_check_digit');
        expect(new Cns('100000000000107').validate().reason).toBe('bad_check_digit'); // sufixo 001 onde cabe 000
        expect(new Cns('100000000060008').validate().reason).toBe('bad_check_digit'); // sufixo 000 onde cabe 001
        expect(new Cns('100000000080001').validate().reason).toBe('bad_check_digit');
        expect(new Cns('200000000000004').validate().reason).toBe('bad_check_digit');
        expect(new Cns('700000000000004').validate().reason).toBe('bad_check_digit');
        expect(new Cns('800000000000002').validate().reason).toBe('bad_check_digit');
        expect(new Cns('900000000000009').validate().reason).toBe('bad_check_digit');
        expect(new Cns('10000000006001').validate().reason).toBe('wrong_length');
        expect(new Cns('').validate().reason).toBe('wrong_length');
    });

    it('validate() returns the card type in meta', () => {
        expect(new Cns('100 0000 0006 0018').validate()).toEqual({
            valid: true,
            reason: null,
            normalized: '100000000060018',
            meta: {
                uf: null,
                type: 'definitive',
                brand: null,
                keyType: null,
                isHeadOffice: null,
                isAlphanumeric: null,
                pattern: null,
            },
        });
        expect(new Cns('200000000000003').validate().meta?.type).toBe('definitive');
        expect(new Cns('700000000000005').validate().meta?.type).toBe('provisional');
        expect(new Cns('800000000000001').validate().meta?.type).toBe('provisional');
        expect(new Cns('900000000000008').validate().meta?.type).toBe('provisional');
    });

    it('allow-listed values are valid but carry no metadata (meta is null)', () => {
        const r = new Cns('123').allowList(['123']).validate();
        expect(r.valid).toBe(true);
        expect(r.meta).toBeNull();
    });

    it('allowList()/denyList() match regardless of formatting (both sides sanitized)', () => {
        expect(new Cns('300000000000000').allowList(['300 0000 0000 0000']).isValid()).toBe(true);
        expect(new Cns('700 0000 0000 0005').denyList(['700000000000005']).validate().reason).toBe(
            'denied',
        );
    });

    it('validateOrFail() returns undefined when valid', () => {
        expect(new Cns('700000000000005').validateOrFail()).toBeUndefined();
    });

    it('validateOrFail() throws with structured context', () => {
        try {
            new Cns('300 0000 0000 0000').validateOrFail();
            expect.unreachable();
        } catch (e) {
            expect(e).toBeInstanceOf(ValidationException);
            const ve = e as ValidationException;
            expect(ve.document).toBe('cns');
            expect(ve.reason).toBe('invalid_format');
            expect(ve.normalized).toBe('300000000000000');
            expect(ve.message).toBe('cns: invalid_format');
        }
    });

    it('exposes the raw value via raw()', () => {
        expect(new Cns('700 0000 0000 0005').raw()).toBe('700 0000 0000 0005');
    });

    it('strip() returns the canonical unformatted value', () => {
        expect(new Cns('700 0000 0000 0005').strip()).toBe('700000000000005');
        expect(new Cns('700000000000005').strip()).toBe('700000000000005');
    });

    it('format() applies the canonical mask', () => {
        expect(new Cns('100000000060018').format()).toBe('100 0000 0006 0018');
        expect(new Cns('1000.0000.0060-018').format()).toBe('100 0000 0006 0018');
    });

    it('format() is best-effort: returns the stripped value when it does not fit the mask', () => {
        expect(new Cns('700').format()).toBe('700');
        expect(new Cns('70000000000000').format()).toBe('70000000000000');
        expect(new Cns('7000000000000050').format()).toBe('7000000000000050');
    });

    it('reports a non-string input as invalid_format', () => {
        for (const input of [null, undefined, 700000000000005, { v: 1 }]) {
            const doc = new Cns(input as unknown as string);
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
            const cns = new Cns(value).denyList(['0']).allowList(['1']);
            const result = cns.validate();
            expect(result.reason).toBe('wrong_length');
            expect(result.normalized).toBe(value.replace(/\D/g, ''));
            expect(cns.format()).toBe(result.normalized);
        }
    });
});

describe('Cns.generate()', () => {
    it('generates valid numbers (500 samples)', () => {
        for (let i = 0; i < 500; i++) {
            const value = Cns.generate();
            expect(value).toMatch(/^[789]\d{14}$/);
            expect(new Cns(value).isValid(), value).toBe(true);
        }
    });

    it('honors the formatted flag', () => {
        for (let i = 0; i < 50; i++) {
            const value = Cns.generate(true);
            expect(value).toMatch(/^\d{3} \d{4} \d{4} \d{4}$/);
            expect(new Cns(value).isValid(), value).toBe(true);
        }
    });

    it('solves the last digit from the random head', () => {
        drawHead('70000000000000');
        expect(Cns.generate()).toBe('700000000000005');
        drawHead('80000000000000');
        expect(Cns.generate()).toBe('800000000000001');
        drawHead('90000000000000');
        expect(Cns.generate()).toBe('900000000000008');
        drawHead('89876543210123');
        expect(Cns.generate()).toBe('898765432101233');
        drawHead('70000000000009');
        expect(Cns.generate()).toBe('700000000000099');
    });

    it('closes with 0 when the head sum is already divisible by 11', () => {
        drawHead('70000000000008');
        expect(Cns.generate()).toBe('700000000000080');
    });

    it('formats the generated number when asked', () => {
        drawHead('70000000000000');
        expect(Cns.generate(true)).toBe('700 0000 0000 0005');
    });

    it('draws again when no single digit closes the sum', () => {
        // 70000000000003 precisa de último dígito 10, então uma segunda cabeça é sorteada.
        const spy = drawHead('70000000000003');
        for (const r of [0.5 / 3, ...Array<number>(13).fill(0.05)]) {
            spy.mockReturnValueOnce(r);
        }
        expect(Cns.generate()).toBe('700000000000005');
        expect(spy).toHaveBeenCalledTimes(28);
    });
});
