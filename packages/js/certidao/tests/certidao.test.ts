import { afterEach, describe, it, expect, vi } from 'vitest';
import { ValidationException } from '@capibr/core';
import { Certidao } from '../src/certidao.js';

afterEach(() => {
    vi.restoreAllMocks();
});

/**
 * Dígitos verificadores de uma base de 30 dígitos, escritos sem depender do validador: D1
 * pesa a base de 31 a 2, D2 pesa a base mais o D1 de 32 a 2, e cada dígito é
 * (soma x 10) % 11, com 10 lido como 1.
 */
function withCheckDigits(base: string): string {
    const dv = (digits: string): string => {
        const sum = [...digits].reduce(
            (acc, ch, i) => acc + Number(ch) * (digits.length + 1 - i),
            0,
        );
        const rest = (sum * 10) % 11;
        return String(rest === 10 ? 1 : rest);
    };
    const d1 = dv(base);
    return base + d1 + dv(base + d1);
}

/** O exemplo oficial do CRC: um registro de nascimento (Livro A) de 1987. */
const SAMPLE = '00188301551987100018050000056665';

describe(Certidao.name, () => {
    it('validates the official CRC sample matrícula', () => {
        expect(new Certidao(SAMPLE).isValid()).toBe(true);
    });

    it('accepts a matrícula with formatting punctuation', () => {
        expect(new Certidao('001883 01 55 1987 1 00018 050 0000566 65').isValid()).toBe(true);
        expect(new Certidao('001883.01.55.1987.1.00018.050.0000566-65').isValid()).toBe(true);
    });

    it('rejects wrong length with wrong_length', () => {
        expect(new Certidao('123').validate().reason).toBe('wrong_length');
        expect(new Certidao('001883015519871000180500000566650').validate().reason).toBe(
            'wrong_length',
        );
        expect(new Certidao('0018830155198710001805000005666').validate().reason).toBe(
            'wrong_length',
        );
        expect(new Certidao('').validate().reason).toBe('wrong_length');
    });

    it('rejects wrong check digits with bad_check_digit', () => {
        expect(new Certidao('00188301551987100018050000056600').validate().reason).toBe(
            'bad_check_digit',
        );
    });

    it('exposes the certificate kind via meta.type (book-type digit)', () => {
        expect(new Certidao(SAMPLE).validate().meta?.type).toBe('birth');
    });

    it('handles the x10 remainder-10 branch (no false negatives on valid data)', () => {
        const valid = new Certidao(SAMPLE).validate();
        expect(valid.valid).toBe(true);
        expect(valid.reason).toBeNull();
    });

    it('validateOrFail() throws with the certidao document prefix', () => {
        expect(() => new Certidao('00188301551987100018050000056600').validateOrFail()).toThrow(
            ValidationException,
        );
        expect(() => new Certidao('00188301551987100018050000056600').validateOrFail()).toThrow(
            'certidao: bad_check_digit',
        );
    });

    it('rejects a wrong D1 even when D2 is consistent with it', () => {
        // D1 é 7 onde se espera 6; o D2 foi recalculado sobre o D1 corrompido.
        expect(new Certidao('00188301551987100018050000056673').validate().reason).toBe(
            'bad_check_digit',
        );
    });

    it('rejects a wrong D2 when D1 is correct', () => {
        expect(new Certidao('00188301551987100018050000056666').validate().reason).toBe(
            'bad_check_digit',
        );
    });

    it('maps a Mod-11 remainder of 10 to a check digit of 1', () => {
        // O resto bruto do D1 é 10, então o dígito esperado é 1.
        expect(new Certidao('00000101551987100018050000056615').isValid()).toBe(true);
        // O mesmo para o D2.
        expect(new Certidao('00000501551987100018050000056651').isValid()).toBe(true);
    });

    it('rejects a remainder of 10 written as 0', () => {
        expect(new Certidao('00000101551987100018050000056605').validate().reason).toBe(
            'bad_check_digit',
        );
        expect(new Certidao('00000501551987100018050000056650').validate().reason).toBe(
            'bad_check_digit',
        );
    });

    it('maps every book-type digit to its certificate kind', () => {
        const kinds: Array<[string, string | null]> = [
            ['00188301551987100018050000056665', 'birth'],
            ['00188301551987200018050000056601', 'marriage'],
            ['00188301551987300018050000056654', 'marriage'],
            ['00188301551987400018050000056615', 'death'],
            ['00188301551987500018050000056643', 'stillbirth'],
            ['00188301551987700018050000056632', 'other'],
            ['00188301551987600018050000056698', null], // tipo de livro sem correspondência
        ];

        for (const [value, kind] of kinds) {
            const result = new Certidao(value).validate();
            expect(result.valid, value).toBe(true);
            expect(result.meta?.type, value).toBe(kind);
        }
    });

    it('leaves meta.type null for the unmapped book types 0, 6, 8 and 9', () => {
        for (const digit of ['0', '6', '8', '9']) {
            const value = withCheckDigits(`00188301551987${digit}000180500000566`);
            const result = new Certidao(value).validate();
            expect(result.valid, value).toBe(true);
            expect(result.meta).toEqual({
                uf: null,
                type: null,
                brand: null,
                keyType: null,
                isHeadOffice: null,
                isAlphanumeric: null,
                pattern: null,
            });
        }
    });

    it('meta has the full fixed shape (all fields present, non-applicable ones null)', () => {
        expect(new Certidao(SAMPLE).validate().meta).toEqual({
            uf: null,
            type: 'birth',
            brand: null,
            keyType: null,
            isHeadOffice: null,
            isAlphanumeric: null,
            pattern: null,
        });
    });

    it('agrees with an independent check-digit computation on 1,000 random bases', () => {
        for (let i = 0; i < 1000; i++) {
            let base = '';
            for (let j = 0; j < 30; j++) {
                base += String(Math.floor(Math.random() * 10));
            }
            const value = withCheckDigits(base);
            expect(new Certidao(value).isValid(), value).toBe(true);
            const wrong = value.slice(0, 31) + String((Number(value[31]) + 1) % 10);
            expect(new Certidao(wrong).validate().reason, wrong).toBe('bad_check_digit');
        }
    });

    it('weighs every position of the base', () => {
        // Mover um único 1 pelas 30 posições muda os dois dígitos verificadores a cada vez.
        for (let pos = 0; pos < 30; pos++) {
            const base = '0'.repeat(pos) + '1' + '0'.repeat(29 - pos);
            const value = withCheckDigits(base);
            expect(new Certidao(value).isValid(), value).toBe(true);
        }
    });

    it('accepts the all-zero matrícula (the check digits of zero are zero)', () => {
        // Ao contrário do CPF e do CNPJ, nenhuma sequência repetida é reservada na matrícula.
        expect(new Certidao('0'.repeat(32)).isValid()).toBe(true);
    });

    it('exposes the raw value via raw()', () => {
        expect(new Certidao('001883 01 55').raw()).toBe('001883 01 55');
    });

    it('strip() returns the digits only', () => {
        expect(new Certidao('001883 01 55 1987 1 00018 050 0000566 65').strip()).toBe(SAMPLE);
        expect(new Certidao('a1b2').strip()).toBe('12');
    });

    it('format() has no mask: it returns the digits only', () => {
        expect(new Certidao('001883 01 55 1987 1 00018 050 0000566 65').format()).toBe(SAMPLE);
        expect(new Certidao(SAMPLE).format()).toBe(SAMPLE);
        expect(new Certidao('12-3').format()).toBe('123');
    });

    it('removes non-ASCII characters, digits of other scripts included', () => {
        // U+0661 é ARABIC-INDIC DIGIT ONE: não é dígito ASCII, então é removido (como no PHP).
        expect(new Certidao(`${SAMPLE}\u0661`).validate().normalized).toBe(SAMPLE);
        expect(new Certidao(`é${SAMPLE}`).isValid()).toBe(true);
    });

    it('allowList() overrides an invalid result, without metadata', () => {
        const r = new Certidao('123').allowList(['1-2-3']).validate();
        expect(r.valid).toBe(true);
        expect(r.meta).toBeNull();
    });

    it('denyList() overrides a valid result (format-agnostic)', () => {
        expect(
            new Certidao(SAMPLE).denyList(['001883 01 55 1987 1 00018 050 0000566 65']).validate()
                .reason,
        ).toBe('denied');
    });

    it('validateOrFail() returns undefined when valid', () => {
        expect(new Certidao(SAMPLE).validateOrFail()).toBeUndefined();
    });

    it('validateOrFail() throws with structured context', () => {
        try {
            new Certidao('123').validateOrFail();
            expect.unreachable();
        } catch (e) {
            expect(e).toBeInstanceOf(ValidationException);
            const ve = e as ValidationException;
            expect(ve.document).toBe('certidao');
            expect(ve.reason).toBe('wrong_length');
            expect(ve.normalized).toBe('123');
            expect(ve.message).toBe('certidao: wrong_length');
        }
    });

    it('reports a non-string input as invalid_format', () => {
        for (const input of [null, undefined, 1234, { v: 1 }]) {
            const doc = new Certidao(input as unknown as string);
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
        const MB = 1024 * 1024;
        for (const value of ['1'.repeat(MB), 'a'.repeat(MB), '1 '.repeat(MB / 2)]) {
            const doc = new Certidao(value).denyList(['0']).allowList(['1']);
            const result = doc.validate();
            expect(result.reason).toBe('wrong_length');
            expect(result.normalized).toBe(value.replace(/\D/g, ''));
            expect(doc.format()).toBe(result.normalized);
        }
    });
});

/** Faz Math.random() devolver cada um de `draws`, em ordem. */
function drawRandom(draws: number[]): ReturnType<typeof vi.spyOn> {
    const spy = vi.spyOn(Math, 'random');
    for (const r of draws) {
        spy.mockReturnValueOnce(r);
    }
    return spy;
}

/** Um sorteio que floor(r * n) transforma em `k` numa faixa de `n` valores. */
const pick = (k: number, n: number): number => (k + 0.5) / n;

describe('Certidao.generate()', () => {
    afterEach(() => {
        vi.useRealTimers();
    });

    it('generates valid matrículas (500 samples)', () => {
        for (let i = 0; i < 500; i++) {
            const value = Certidao.generate();
            expect(new Certidao(value).isValid(), value).toBe(true);
        }
    });

    it('uses acervo 01, RCPN 55, a year from 1976 to the current one and a known book type', () => {
        const current = new Date().getUTCFullYear();
        for (let i = 0; i < 200; i++) {
            const value = Certidao.generate();
            expect(value).toMatch(/^\d{6}0155\d{4}[123457]\d{17}$/);
            const year = Number(value.slice(10, 14));
            expect(year).toBeGreaterThanOrEqual(1976);
            expect(year).toBeLessThanOrEqual(current);
            expect(new Certidao(value).validate().meta?.type).not.toBeNull();
        }
    });

    it('builds the matrícula from the random draws, in layout order', () => {
        vi.useFakeTimers({ toFake: ['Date'], now: Date.UTC(2025, 5, 1) });
        const digits = (s: string): number[] => [...s].map((d) => pick(Number(d), 10));
        const spy = drawRandom([
            ...digits('123456'), // serventia
            pick(25, 50), // ano 1976 + 25 = 2001
            pick(3, 6), // tipo de livro '4' (óbito)
            ...digits('98765'), // livro
            ...digits('432'), // folha
            ...digits('1098765'), // termo
        ]);
        const value = Certidao.generate();
        expect(value).toBe(withCheckDigits('123456015520014987654321098765'));
        expect(new Certidao(value).validate().meta?.type).toBe('death');
        expect(spy).toHaveBeenCalledTimes(23);
    });

    it('reaches both ends of the year range and of the book types', () => {
        vi.useFakeTimers({ toFake: ['Date'], now: Date.UTC(2025, 5, 1) });
        drawRandom([...Array<number>(6).fill(0), 0, 0]);
        const first = Certidao.generate();
        expect(first.slice(0, 15)).toBe('000000015519761');

        drawRandom([...Array<number>(6).fill(0), 0.9999, 0.9999]);
        const last = Certidao.generate();
        expect(last.slice(0, 15)).toBe('000000015520257');
        expect(new Certidao(last).validate().meta?.type).toBe('other');
    });

    it('ends the year range at the current year in UTC, not at a fixed year', () => {
        // 31/12/2031 às 23h30 em UTC-3 já é 2032 em UTC.
        vi.useFakeTimers({ toFake: ['Date'], now: Date.UTC(2032, 0, 1, 2, 30) });
        drawRandom([...Array<number>(6).fill(0), 0.9999, 0]);
        expect(Certidao.generate().slice(10, 14)).toBe('2032');

        vi.setSystemTime(Date.UTC(2031, 11, 31, 23, 59));
        drawRandom([...Array<number>(6).fill(0), 0.9999, 0]);
        expect(Certidao.generate().slice(10, 14)).toBe('2031');
    });

    it('draws every book type', () => {
        const seen = new Set<string>();
        for (let i = 0; i < 300; i++) {
            seen.add(Certidao.generate().charAt(14));
        }
        expect([...seen].sort()).toEqual(['1', '2', '3', '4', '5', '7']);
    });
});
