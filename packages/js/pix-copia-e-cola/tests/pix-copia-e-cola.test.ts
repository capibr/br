import { afterEach, describe, it, expect, vi } from 'vitest';
import { ValidationException } from '@capibr/core';
import type { PixKeyType } from '@capibr/pix';
import { PixCopiaECola } from '../src/pix-copia-e-cola.js';

afterEach(() => {
    vi.restoreAllMocks();
});

/** The static and dynamic examples of the Manual de Padrões para Iniciação do Pix. */
const STATIC =
    '00020126580014br.gov.bcb.pix0136123e4567-e12b-12d1-a456-4266554400005204000053039865802BR5913Fulano de Tal6008BRASILIA62070503***63041D3D';
const DYNAMIC =
    '00020101021226700014br.gov.bcb.pix2548pix.example.com/8b3da2f39a4140d1a91abd93113bd4415204000053039865802BR5913Fulano de Tal6008BRASILIA62070503***630464E4';
const KEY = '123e4567-e12b-12d1-a456-426655440000';
const BASE = { key: KEY, merchantName: 'Fulano de Tal', merchantCity: 'BRASILIA' };

describe(PixCopiaECola.name, () => {
    it('validates the examples of the Banco Central manual, CRC included', () => {
        expect(new PixCopiaECola(STATIC).validate().meta?.type).toBe('static');
        expect(new PixCopiaECola(DYNAMIC).validate().meta?.type).toBe('dynamic');
        expect(new PixCopiaECola(DYNAMIC).validate().meta?.keyType).toBeNull();
    });

    it('trims what PHP trim() removes and nothing else', () => {
        for (const c of [' ', '\t', '\n', '\r', '\0', '\v']) {
            expect(new PixCopiaECola(`${c}${c}${STATIC}${c}${c}`).strip(), JSON.stringify(c)).toBe(
                STATIC,
            );
        }
        for (const c of ['\f', '\u00a0', '\u2028', '\ufeff']) {
            expect(new PixCopiaECola(`${c}${STATIC}${c}`).strip(), JSON.stringify(c)).toBe(
                `${c}${STATIC}${c}`,
            );
            expect(new PixCopiaECola(`${c}${STATIC}`).validate().reason).toBe('invalid_format');
        }
    });

    it('rejects text that is not Unicode (a lone surrogate)', () => {
        const broken = `${STATIC.slice(0, 40)}\ud800${STATIC.slice(41)}`;
        expect(new PixCopiaECola(broken).validate().reason).toBe('invalid_format');
        expect(new PixCopiaECola(`${STATIC.slice(0, 40)}\udc00${STATIC.slice(41)}`).isValid()).toBe(
            false,
        );
    });

    it('counts lengths in characters (code points), not in UTF-16 units or bytes', () => {
        const name = `${'A'.repeat(24)}😀`;
        const code = PixCopiaECola.build({
            ...BASE,
            merchantName: name,
            merchantCity: 'SÃO PAULO',
        });
        expect(code).toContain(`5925${name}6009SÃO PAULO`);
        expect(new PixCopiaECola(code).parse()?.merchantName).toBe(name);
    });

    it('throws a ValidationException with the reason from validateOrFail()', () => {
        expect(() => new PixCopiaECola(STATIC).validateOrFail()).not.toThrow();
        try {
            new PixCopiaECola('pix').validateOrFail();
            expect.unreachable();
        } catch (e) {
            expect(e).toBeInstanceOf(ValidationException);
            expect((e as ValidationException).document).toBe('pix-copia-e-cola');
            expect((e as ValidationException).reason).toBe('invalid_format');
        }
    });

    it('honours the allow and deny lists; parse() reads the code itself', () => {
        expect(new PixCopiaECola(STATIC).denyList([` ${STATIC}`]).validate().reason).toBe('denied');
        expect(new PixCopiaECola(STATIC).denyList([STATIC]).parse()?.crc).toBe('1D3D');
        const allowed = new PixCopiaECola('pix').allowList(['pix']);
        expect(allowed.validate()).toEqual({
            valid: true,
            reason: null,
            normalized: 'pix',
            meta: null,
        });
        expect(allowed.parse()).toBeNull();
    });

    it('reports invalid_format for a value that is not a string', () => {
        expect(new PixCopiaECola(undefined as unknown as string).validate().reason).toBe(
            'invalid_format',
        );
    });

    it('builds the static example of the manual', () => {
        expect(PixCopiaECola.build(BASE)).toBe(STATIC);
        expect(PixCopiaECola.build({ ...BASE, unique: false })).toBe(STATIC);
        expect(PixCopiaECola.build({ ...BASE, unique: true })).toMatch(/^000201010212/);
    });

    it('writes the amount with two decimals', () => {
        const amount = (cents: number): string | null =>
            new PixCopiaECola(PixCopiaECola.build({ ...BASE, amountInCents: cents })).parse()
                ?.amount ?? null;
        expect(amount(1)).toBe('0.01');
        expect(amount(10)).toBe('0.10');
        expect(amount(100)).toBe('1.00');
        expect(amount(12345)).toBe('123.45');
        expect(amount(999_999_999_999)).toBe('9999999999.99');
        expect(() => PixCopiaECola.build({ ...BASE, amountInCents: 1_000_000_000_000 })).toThrow(
            new RangeError('Invalid BR Code: wrong_length'),
        );
    });

    it('build() rejects an amount that is not a positive integer of cents', () => {
        for (const cents of [0, -1, 1.5, Number.NaN, Number.POSITIVE_INFINITY, 2 ** 53]) {
            expect(
                () => PixCopiaECola.build({ ...BASE, amountInCents: cents }),
                String(cents),
            ).toThrow(new RangeError('amountInCents must be a positive integer'));
        }
    });

    it('build() rejects a value of more than 99 characters or none', () => {
        expect(() => PixCopiaECola.build({ ...BASE, key: 'k'.repeat(100) })).toThrow(
            new RangeError('Field 01 must have 1 to 99 characters'),
        );
        expect(() => PixCopiaECola.build({ ...BASE, merchantName: '' })).toThrow(
            new RangeError('Field 59 must have 1 to 99 characters'),
        );
        expect(() => PixCopiaECola.build({ ...BASE, key: 'k'.repeat(99) })).toThrow(
            new RangeError('Field 26 must have 1 to 99 characters'),
        );
    });

    it('build() rejects a code that would not validate, naming the reason', () => {
        expect(() => PixCopiaECola.build({ ...BASE, merchantName: 'N'.repeat(26) })).toThrow(
            new RangeError('Invalid BR Code: wrong_length'),
        );
        expect(() => PixCopiaECola.build({ ...BASE, key: '52998224726' })).toThrow(
            new RangeError('Invalid BR Code: bad_check_digit'),
        );
        expect(() => PixCopiaECola.build({ ...BASE, txid: 'a-b' })).toThrow(
            new RangeError('Invalid BR Code: invalid_format'),
        );
    });

    it('generates valid codes for each key type (50 samples each)', () => {
        for (const type of ['cpf', 'cnpj', 'email', 'phone', 'evp'] as PixKeyType[]) {
            for (let i = 0; i < 50; i++) {
                const info = new PixCopiaECola(PixCopiaECola.generate(type)).parse();
                expect(info?.keyType).toBe(type);
                expect(info?.txid).toMatch(/^CAPIBR\d{10}$/);
            }
        }
    });

    it('draws the amount and the txid from their ranges', () => {
        vi.spyOn(Math, 'random').mockReturnValue(0);
        expect(PixCopiaECola.generate()).toBe(
            '00020126580014br.gov.bcb.pix013600000000-0000-4000-8000-00000000000052040000530398654040.015802BR5913FULANO DE TAL6008BRASILIA62200516CAPIBR0000000000630423FA',
        );
        vi.spyOn(Math, 'random').mockReturnValue(0.9999999);
        expect(PixCopiaECola.generate('email')).toBe(
            '00020126450014br.gov.bcb.pix0123pix99999999@example.com520400005303986540810000.005802BR5913FULANO DE TAL6008BRASILIA62200516CAPIBR99999999996304143A',
        );
    });
});
