import { afterEach, describe, it, expect, vi } from 'vitest';
import { ValidationException } from '@capibr/core';
import { PaymentCard, type CardBrand } from '../src/payment-card.js';

afterEach(() => {
    vi.restoreAllMocks();
});

/**
 * Acrescenta o dígito verificador do Luhn a `body`. Escrito sem depender do validador, então
 * conferir `valid === true` abaixo também confere o Luhn do validador contra ele.
 */
const luhn = (body: string): string => {
    const sum = [...body].reverse().reduce((acc, ch, i) => {
        const d = i % 2 === 0 ? Number(ch) * 2 : Number(ch);
        return acc + (d > 9 ? d - 9 : d);
    }, 0);
    return body + String((10 - (sum % 10)) % 10);
};

/**
 * Completa um BIN até um PAN de 16 dígitos: preenche com zeros até 15 dígitos e acrescenta o
 * verificador.
 */
const pan = (bin: string): string => luhn(bin.padEnd(15, '0'));

const NULL_META = {
    uf: null,
    type: null,
    brand: null,
    keyType: null,
    isHeadOffice: null,
    isAlphanumeric: null,
    pattern: null,
};

describe(PaymentCard.name, () => {
    it('accepts Luhn-valid numbers (various lengths)', () => {
        expect(new PaymentCard('4111111111111111').isValid()).toBe(true);
        expect(new PaymentCard('5555555555554444').isValid()).toBe(true);
        expect(new PaymentCard('378282246310005').isValid()).toBe(true); // Amex, 15
        expect(new PaymentCard('79927398713').isValid()).toBe(true); // clássico
    });

    it('ignores spaces and dashes before validating', () => {
        expect(new PaymentCard('4111-1111-1111-1111').isValid()).toBe(true);
        expect(new PaymentCard('4111 1111 1111 1111').isValid()).toBe(true);
    });

    it('rejects a failed Luhn check with bad_check_digit', () => {
        expect(new PaymentCard('4111111111111112').validate().reason).toBe('bad_check_digit');
    });

    it('rejects out-of-range lengths with wrong_length', () => {
        expect(new PaymentCard('1234567').validate().reason).toBe('wrong_length'); // 7
        expect(new PaymentCard('12345678901234567890').validate().reason).toBe('wrong_length'); // 20
        expect(new PaymentCard('').validate().reason).toBe('wrong_length');
    });

    it('checks the length before the repeated digits', () => {
        expect(new PaymentCard('0000000').validate().reason).toBe('wrong_length');
        expect(new PaymentCard('0'.repeat(20)).validate().reason).toBe('wrong_length');
    });

    it('detects the brand via BIN (best-effort meta)', () => {
        expect(new PaymentCard('4111111111111111').validate().meta?.brand).toBe('visa');
        expect(new PaymentCard('5555555555554444').validate().meta?.brand).toBe('mastercard');
        expect(new PaymentCard('2223003122003222').validate().meta?.brand).toBe('mastercard'); // série 2
        expect(new PaymentCard('378282246310005').validate().meta?.brand).toBe('amex');
        expect(new PaymentCard('6362970000457013').validate().meta?.brand).toBe('elo');
        expect(new PaymentCard('6062825624254001').validate().meta?.brand).toBe('hipercard');
    });

    it('leaves brand null for a valid but unmapped BIN (e.g. Discover)', () => {
        const result = new PaymentCard('6011111111111117').validate();
        expect(result.valid).toBe(true);
        expect(result.meta).toEqual(NULL_META);
    });

    it('meta has the full fixed shape (all fields present, non-applicable ones null)', () => {
        expect(new PaymentCard('4111111111111111').validate().meta).toEqual({
            ...NULL_META,
            brand: 'visa',
        });
    });

    it('rejects single-digit sequences with known_invalid (pass Luhn but not real PANs)', () => {
        expect(new PaymentCard('0000000000000000').validate().reason).toBe('known_invalid');
        expect(new PaymentCard('00000000').validate().reason).toBe('known_invalid');
        for (let d = 0; d <= 9; d++) {
            for (const length of [8, 16, 19]) {
                expect(new PaymentCard(String(d).repeat(length)).validate().reason).toBe(
                    'known_invalid',
                );
            }
        }
    });

    it('keeps a number where only some digits repeat', () => {
        // 0000000018: válido no Luhn, dois dígitos diferentes.
        expect(new PaymentCard('0000000018').isValid()).toBe(true);
        expect(new PaymentCard('1000000008').isValid()).toBe(true);
        expect(new PaymentCard('00000001').validate().reason).toBe('bad_check_digit');
    });

    it('validateOrFail() throws with the payment-card document prefix', () => {
        expect(() => new PaymentCard('4111111111111112').validateOrFail()).toThrow(
            ValidationException,
        );
        expect(() => new PaymentCard('4111111111111112').validateOrFail()).toThrow(
            'payment-card: bad_check_digit',
        );
    });

    it('validateOrFail() returns undefined when valid and carries the context when not', () => {
        expect(new PaymentCard('4111111111111111').validateOrFail()).toBeUndefined();
        try {
            new PaymentCard('4111 1111 1111 1112').validateOrFail();
            expect.unreachable();
        } catch (e) {
            expect(e).toBeInstanceOf(ValidationException);
            const ve = e as ValidationException;
            expect(ve.document).toBe('payment-card');
            expect(ve.reason).toBe('bad_check_digit');
            expect(ve.normalized).toBe('4111111111111112');
        }
    });

    /**
     * Um BIN para cada limite de cada faixa de BRAND_RULES: o primeiro e o último valor de cada
     * classe de caracteres. Uma classe estreitada ou negada deixa de casar com os próprios
     * limites, então estes valores fixam as faixas.
     */
    it.each([
        // Elo: BINs avulsos
        ['401178', 'elo'],
        ['401179', 'elo'],
        ['431274', 'elo'],
        ['438935', 'elo'],
        ['451416', 'elo'],
        ['457393', 'elo'],
        ['457631', 'elo'],
        ['457632', 'elo'],
        ['504175', 'elo'],
        ['627780', 'elo'],
        ['636297', 'elo'],
        ['636368', 'elo'],
        // Elo: 5067xx / 50677x
        ['506699', 'elo'],
        ['506700', 'elo'],
        ['506769', 'elo'],
        ['506770', 'elo'],
        ['506778', 'elo'],
        // Elo: 509xxx
        ['509000', 'elo'],
        ['509999', 'elo'],
        // Elo: 6500xx
        ['650031', 'elo'],
        ['650033', 'elo'],
        ['650035', 'elo'],
        ['650039', 'elo'],
        ['650040', 'elo'],
        ['650049', 'elo'],
        ['650050', 'elo'],
        ['650059', 'elo'],
        // Elo: 6504xx / 6505xx
        ['650405', 'elo'],
        ['650409', 'elo'],
        ['650410', 'elo'],
        ['650439', 'elo'],
        ['650485', 'elo'],
        ['650489', 'elo'],
        ['650490', 'elo'],
        ['650499', 'elo'],
        ['650500', 'elo'],
        ['650529', 'elo'],
        ['650530', 'elo'],
        ['650538', 'elo'],
        ['650541', 'elo'],
        ['650549', 'elo'],
        ['650550', 'elo'],
        ['650589', 'elo'],
        ['650590', 'elo'],
        ['650598', 'elo'],
        // Elo: 6507xx / 6508xx
        ['650700', 'elo'],
        ['650769', 'elo'],
        ['650770', 'elo'],
        ['650778', 'elo'],
        ['650810', 'elo'],
        ['650819', 'elo'],
        ['650820', 'elo'],
        ['650889', 'elo'],
        // Elo: 6516xx / 655xxx
        ['651652', 'elo'],
        ['651659', 'elo'],
        ['651660', 'elo'],
        ['651679', 'elo'],
        ['655000', 'elo'],
        ['655009', 'elo'],
        ['655010', 'elo'],
        ['655049', 'elo'],
        ['655050', 'elo'],
        ['655058', 'elo'],
        // Hipercard
        ['384100', 'hipercard'],
        ['384140', 'hipercard'],
        ['384160', 'hipercard'],
        ['606282', 'hipercard'],
        ['637095', 'hipercard'],
        ['637568', 'hipercard'],
        ['637599', 'hipercard'],
        ['637609', 'hipercard'],
        ['637612', 'hipercard'],
        // Amex
        ['340000', 'amex'],
        ['370000', 'amex'],
        // Visa
        ['400000', 'visa'],
        ['499999', 'visa'],
        // Mastercard: 51-55 e a série 2
        ['510000', 'mastercard'],
        ['550000', 'mastercard'],
        ['222100', 'mastercard'],
        ['222900', 'mastercard'],
        ['223000', 'mastercard'],
        ['229900', 'mastercard'],
        ['230000', 'mastercard'],
        ['269900', 'mastercard'],
        ['270000', 'mastercard'],
        ['271900', 'mastercard'],
        ['272000', 'mastercard'],
    ])('maps BIN %s to brand %s', (bin, brand) => {
        const result = new PaymentCard(pan(bin)).validate();
        expect(result.valid).toBe(true);
        expect(result.meta?.brand).toBe(brand);
    });

    /** Valores logo fora de cada faixa: nenhum deles é detectado como a bandeira vizinha. */
    it.each([
        ['506698', null],
        ['506779', null],
        ['508999', null],
        ['650030', null],
        ['650034', null],
        ['650060', null],
        ['650404', null],
        ['650440', null],
        ['650484', null],
        ['650539', null],
        ['650540', null],
        ['650599', null],
        ['650699', null],
        ['650779', null],
        ['650809', null],
        ['650890', null],
        ['651651', null],
        ['651680', null],
        ['654999', null],
        ['655059', null],
        ['384101', null],
        ['637096', null],
        ['330000', null],
        ['350000', null],
        ['500000', null],
        ['560000', null],
        ['222099', null],
        ['272100', null],
        ['280000', null],
        ['300000', null],
    ])('leaves BIN %s unmapped (brand %s)', (bin, brand) => {
        const result = new PaymentCard(pan(bin)).validate();
        expect(result.valid).toBe(true);
        expect(result.meta?.brand).toBe(brand);
    });

    /**
     * Toda regra de BIN é ancorada no começo. Um BIN que só aparece mais adiante no PAN não pode
     * decidir a bandeira.
     */
    it.each([
        ['4401178', 'visa'], // BIN elo na posição 1
        ['4627780', 'visa'],
        ['4506699', 'visa'],
        ['4509000', 'visa'],
        ['4650031', 'visa'],
        ['4650405', 'visa'],
        ['4650541', 'visa'],
        ['4651652', 'visa'],
        ['4384100', 'visa'], // BIN hipercard na posição 1
        ['4340000', 'visa'], // prefixo amex na posição 1
    ])('ignores the BIN %s when it is not at the start (expects %s)', (prefix, brand) => {
        expect(new PaymentCard(pan(prefix)).validate().meta?.brand).toBe(brand);
    });

    it('leaves the brand null when a mastercard range appears mid-PAN', () => {
        // BIN Discover: sem correspondência. O "51" embutido não pode torná-lo mastercard.
        const result = new PaymentCard(pan('6011510')).validate();
        expect(result.valid).toBe(true);
        expect(result.meta?.brand).toBeNull();
        for (const inner of ['60112221', '60112300', '60112710', '60112720']) {
            expect(new PaymentCard(pan(inner)).validate().meta?.brand, inner).toBeNull();
        }
    });

    it('accepts the shortest and longest ISO/IEC 7812 lengths', () => {
        expect(new PaymentCard('4111111111111111111').validate().reason).toBe('bad_check_digit'); // 19, falha no Luhn
        expect(new PaymentCard('4111111111111111').isValid()).toBe(true); // 16
        expect(new PaymentCard('12345674').isValid()).toBe(true); // 8, válido no Luhn
        expect(new PaymentCard('123456740').validate().reason).toBe('bad_check_digit'); // 9
        expect(new PaymentCard(luhn('411111111111111111')).isValid()).toBe(true); // 19, válido no Luhn
    });

    it('agrees with an independent Luhn on 1,000 random numbers of every allowed length', () => {
        for (let i = 0; i < 1000; i++) {
            const length = 8 + (i % 12);
            let body = '1';
            for (let j = 1; j < length - 1; j++) {
                body += String(Math.floor(Math.random() * 10));
            }
            const value = luhn(body);
            expect(new PaymentCard(value).isValid(), value).toBe(true);
            const wrong = value.slice(0, -1) + String((Number(value.slice(-1)) + 1) % 10);
            expect(new PaymentCard(wrong).validate().reason, wrong).toBe('bad_check_digit');
        }
    });

    it('doubles a digit above 4 and subtracts 9', () => {
        // Cada dígito de 0 a 9 numa posição dobrada, o resto zero.
        for (let d = 0; d <= 9; d++) {
            const value = luhn(`1000000${d}`);
            expect(new PaymentCard(value).isValid(), value).toBe(true);
        }
    });

    it('exposes the raw value via raw()', () => {
        expect(new PaymentCard('4111 1111').raw()).toBe('4111 1111');
    });

    it('allowList() and denyList() compare without separators', () => {
        const allowed = new PaymentCard('1234').allowList(['12-34']).validate();
        expect(allowed.valid).toBe(true);
        expect(allowed.meta).toBeNull();
        expect(
            new PaymentCard('4111111111111111').denyList(['4111 1111 1111 1111']).validate().reason,
        ).toBe('denied');
    });

    it('removes non-ASCII characters, digits of other scripts included', () => {
        expect(new PaymentCard('4111\u00a01111\u00a01111\u00a01111').validate().normalized).toBe(
            '4111111111111111',
        );
        // U+0664 é ARABIC-INDIC DIGIT FOUR: é removido, então sobram 15 uns.
        expect(new PaymentCard('\u0664111111111111111').validate()).toEqual({
            valid: false,
            reason: 'known_invalid',
            normalized: '111111111111111',
            meta: null,
        });
    });

    it('reports a non-string input as invalid_format', () => {
        for (const input of [null, undefined, 4111111111111111, { v: 1 }]) {
            const doc = new PaymentCard(input as unknown as string);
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
            const doc = new PaymentCard(value).denyList(['0']).allowList(['1']);
            const result = doc.validate();
            expect(result.reason).toBe('wrong_length');
            expect(result.normalized).toBe(value.replace(/\D/g, ''));
            expect(doc.format()).toBe(result.normalized);
        }
    });
});

describe('PaymentCard.format()', () => {
    it('groups of four, 4-6-5 for Amex and 4-6-4 for Diners', () => {
        expect(new PaymentCard('4111111111111111').format()).toBe('4111 1111 1111 1111');
        expect(new PaymentCard('4111-1111-1111-1111').format()).toBe('4111 1111 1111 1111');
        expect(new PaymentCard('378282246310005').format()).toBe('3782 822463 10005');
        expect(new PaymentCard('341111111111111').format()).toBe('3411 111111 11111');
        expect(new PaymentCard('30569309025904').format()).toBe('3056 930902 5904');
        expect(new PaymentCard('36111111111111').format()).toBe('3611 111111 1111');
        expect(new PaymentCard('38111111111111').format()).toBe('3811 111111 1111');
        expect(new PaymentCard('35111111111111').format()).toBe('3511 1111 1111 11');
        expect(new PaymentCard('3711111111111111').format()).toBe('3711 1111 1111 1111');
        expect(new PaymentCard('3411111111111111').format()).toBe('3411 1111 1111 1111');
        expect(new PaymentCard('9341111111111111').format()).toBe('9341 1111 1111 1111');
        expect(new PaymentCard('411111111111111').format()).toBe('4111 1111 1111 111');
        expect(new PaymentCard('4222222222222').format()).toBe('4222 2222 2222 2');
        expect(new PaymentCard('123456789012').format()).toBe('1234 5678 9012');
        expect(new PaymentCard('1234567890123456789').format()).toBe('1234 5678 9012 3456 789');
        expect(new PaymentCard('12345678901').format()).toBe('12345678901');
        expect(new PaymentCard('12345678901234567890').format()).toBe('12345678901234567890');
        expect(new PaymentCard('4111 1111 1111 1111').strip()).toBe('4111111111111111');
    });

    it('applies the Amex and Diners groups only at their exact lengths', () => {
        expect(new PaymentCard('3711111111111').format()).toBe('3711 1111 1111 1'); // 13
        expect(new PaymentCard('34111111111111').format()).toBe('3411 1111 1111 11'); // 14
        expect(new PaymentCard('301111111111111').format()).toBe('3011 1111 1111 111'); // 15
        expect(new PaymentCard('3011111111111').format()).toBe('3011 1111 1111 1'); // 13
        expect(new PaymentCard('31111111111111').format()).toBe('3111 1111 1111 11'); // 14
        expect(new PaymentCard('33111111111111').format()).toBe('3311 1111 1111 11'); // 14
        expect(new PaymentCard('39111111111111').format()).toBe('3911 1111 1111 11'); // 14
        expect(new PaymentCard('331111111111111').format()).toBe('3311 1111 1111 111'); // 15
        expect(new PaymentCard('381111111111111').format()).toBe('3811 1111 1111 111'); // 15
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
const digitDraws = (s: string): number[] => [...s].map((d) => pick(Number(d), 10));

describe('PaymentCard.generate()', () => {
    const brands: CardBrand[] = ['visa', 'mastercard', 'amex', 'elo', 'hipercard'];

    for (const brand of brands) {
        it(`generates ${brand} numbers detected as ${brand} (50 samples)`, () => {
            for (let i = 0; i < 50; i++) {
                const result = new PaymentCard(PaymentCard.generate(brand)).validate();
                expect(result.valid).toBe(true);
                expect(result.meta?.brand).toBe(brand);
            }
        });
    }

    it('generates Visa by default, unmasked', () => {
        const value = PaymentCard.generate();
        expect(value).toMatch(/^4[789]\d{14}$/);
        expect(new PaymentCard(value).validate().meta?.brand).toBe('visa');
    });

    it('uses every BIN prefix of the brand, at the brand length', () => {
        const expected: Record<CardBrand, [string[], number]> = {
            visa: [['47', '48', '49'], 16],
            mastercard: [['51', '52', '53', '54'], 16],
            amex: [['34', '37'], 15],
            elo: [['504175', '627780', '636368'], 16],
            hipercard: [['606282', '637095'], 16],
        };

        for (const [brand, [prefixes, length]] of Object.entries(expected)) {
            const seen = new Set<string>();
            for (let i = 0; i < 300; i++) {
                const value = PaymentCard.generate(brand as CardBrand);
                expect(value).toHaveLength(length);
                seen.add(prefixes.find((prefix) => value.startsWith(prefix)) ?? value);
            }
            expect([...seen].sort()).toEqual(prefixes);
        }
    });

    it('computes the check digit for every possible remainder', () => {
        const digits = new Set<string>();
        for (let i = 0; i < 400; i++) {
            digits.add(PaymentCard.generate().slice(-1));
        }
        expect(digits.size).toBe(10);
    });

    it('builds the number from the random draws', () => {
        // Prefixo de índice 1 da visa ('48'), depois 13 dígitos e o dígito verificador.
        const spy = drawRandom([pick(1, 3), ...digitDraws('1234567890123')]);
        expect(PaymentCard.generate()).toBe(luhn('481234567890123'));
        expect(spy).toHaveBeenCalledTimes(14);

        drawRandom([pick(1, 2), ...digitDraws('123456789012')]);
        expect(PaymentCard.generate('amex', true)).toBe(
            new PaymentCard(luhn('37123456789012')).format(),
        );
    });

    it('reaches the last prefix of a brand', () => {
        drawRandom([0.9999, ...digitDraws('0000000000')]);
        expect(PaymentCard.generate('hipercard')).toBe(luhn('637095' + '000000000'));
    });

    it('honors the formatted flag', () => {
        expect(PaymentCard.generate('visa', true)).toMatch(/^\d{4} \d{4} \d{4} \d{4}$/);
        expect(PaymentCard.generate('amex', true)).toMatch(/^3[47]\d{2} \d{6} \d{5}$/);
        expect(PaymentCard.generate('visa', false)).toMatch(/^\d{16}$/);
    });

    it('throws a RangeError for an unknown brand', () => {
        expect(() => PaymentCard.generate('discover' as CardBrand)).toThrow(
            new RangeError('Unknown card brand: discover'),
        );
        expect(() => PaymentCard.generate('toString' as CardBrand)).toThrow(RangeError);
    });
});
