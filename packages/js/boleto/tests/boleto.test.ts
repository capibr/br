import { afterEach, describe, it, expect, vi } from 'vitest';
import { ValidationException } from '@capibr/core';
import { Boleto, type BoletoType } from '../src/boleto.js';

afterEach(() => {
    vi.restoreAllMocks();
});

/** O exemplo resolvido do Santander (Cash Management, Código de Barras, Cobrança, v36). */
const SANTANDER_LINE = '03399028270335666124357800201014820460000027371';
const SANTANDER_BARCODE = '03398204600000273719028203356661245780020101';
/** O exemplo resolvido do Bradesco (Manual 4008.524.0121, v17). */
const BRADESCO_LINE = '23790.03102 40031.772003 28009.527905 7 10010000000000';

describe(Boleto.name, () => {
    it('validates the banks worked examples, as a line and as a barcode', () => {
        expect(new Boleto(SANTANDER_LINE).isValid()).toBe(true);
        expect(new Boleto(SANTANDER_BARCODE).isValid()).toBe(true);
        expect(new Boleto(BRADESCO_LINE).isValid()).toBe(true);
    });

    it('accepts only 44, 47 and 48 digits', () => {
        for (const length of [0, 1, 43, 45, 46, 49, 50]) {
            expect(new Boleto('1'.repeat(length)).validate().reason).toBe('wrong_length');
        }
    });

    it('keeps the digits only, so that separators and text are ignored', () => {
        expect(new Boleto(`linha: ${SANTANDER_LINE}!`).strip()).toBe(SANTANDER_LINE);
        expect(new Boleto(`linha: ${SANTANDER_LINE}!`).isValid()).toBe(true);
    });

    it('accepts only the currency codes 9 (real) and 0 (other currency) in a bank boleto', () => {
        const other = new Boleto('34101150000000123451090000000000000000000001');
        expect(other.isValid()).toBe(true);
        expect(other.parse()?.currencyCode).toBe('0');
        expect(new Boleto('34101090070000000000000000000018115000000012345').isValid()).toBe(true);
        // Mesmos campos com as moedas 1 e 5: os dígitos verificadores conferem, a moeda não.
        expect(new Boleto('23719204600000273719028203356661245780020101').validate().reason).toBe(
            'invalid_format',
        );
        expect(new Boleto('23756204600000273719028203356661245780020101').validate().reason).toBe(
            'invalid_format',
        );
        expect(
            new Boleto('23739028200335666124357800201014220460000027371').validate().reason,
        ).toBe('invalid_format');
    });

    it('reports the family in meta.type', () => {
        expect(new Boleto(SANTANDER_LINE).validate().meta?.type).toBe('bank');
        expect(new Boleto(SANTANDER_BARCODE).validate().meta?.type).toBe('bank');
        expect(new Boleto(Boleto.generate('collection')).validate().meta?.type).toBe('collection');
    });

    it('throws a ValidationException with the reason from validateOrFail()', () => {
        expect(() => new Boleto(SANTANDER_LINE).validateOrFail()).not.toThrow();
        try {
            new Boleto('123').validateOrFail();
            expect.unreachable();
        } catch (e) {
            expect(e).toBeInstanceOf(ValidationException);
            expect((e as ValidationException).document).toBe('boleto');
            expect((e as ValidationException).reason).toBe('wrong_length');
            expect((e as ValidationException).normalized).toBe('123');
        }
    });

    it('honours the allow and deny lists, comparing digits only', () => {
        const formatted = new Boleto(SANTANDER_LINE).format();
        expect(new Boleto(SANTANDER_LINE).denyList([formatted]).validate().reason).toBe('denied');
        expect(new Boleto('123').allowList(['1.2.3']).validate()).toEqual({
            valid: true,
            reason: null,
            normalized: '123',
            meta: null,
        });
    });

    it('parse() reads the number itself, without the lists', () => {
        const denied = new Boleto(SANTANDER_LINE).denyList([SANTANDER_LINE]);
        expect(denied.isValid()).toBe(false);
        expect(denied.parse()?.barcode).toBe(SANTANDER_BARCODE);
        expect(new Boleto('123').allowList(['123']).parse()).toBeNull();
    });

    it('converts between the barcode and the digitable line', () => {
        expect(new Boleto(SANTANDER_LINE).toBarcode()).toBe(SANTANDER_BARCODE);
        expect(new Boleto(SANTANDER_BARCODE).toDigitableLine()).toBe(SANTANDER_LINE);
        expect(new Boleto(SANTANDER_LINE).toDigitableLine()).toBe(SANTANDER_LINE);
        expect(new Boleto('1').toBarcode()).toBeNull();
        expect(new Boleto('1').toDigitableLine()).toBeNull();
    });

    it('masks digitable lines of 47 and 48 digits and nothing else', () => {
        expect(new Boleto('1'.repeat(47)).format()).toBe(
            '11111.11111 11111.111111 11111.111111 1 11111111111111',
        );
        expect(new Boleto('1'.repeat(48)).format()).toBe(
            '11111111111-1 11111111111-1 11111111111-1 11111111111-1',
        );
        expect(new Boleto('1'.repeat(44)).format()).toBe('1'.repeat(44));
        expect(new Boleto('1'.repeat(46)).format()).toBe('1'.repeat(46));
    });

    it('reports invalid_format for a value that is not a string', () => {
        expect(new Boleto(null as unknown as string).validate().reason).toBe('invalid_format');
    });

    it('generates valid boletos of both families (200 samples each)', () => {
        for (let i = 0; i < 200; i++) {
            const bank = Boleto.generate();
            const collection = Boleto.generate('collection');
            expect(new Boleto(bank).parse()?.type).toBe('bank');
            expect(bank[0]).not.toBe('8');
            expect(new Boleto(collection).parse()?.type).toBe('collection');
            const factor = new Boleto(bank).parse()?.dueFactor as number;
            expect(factor).toBeGreaterThanOrEqual(1000);
            expect(factor).toBeLessThanOrEqual(9999);
        }
    });

    it('draws every part of the generated boleto from its range', () => {
        vi.spyOn(Math, 'random').mockReturnValue(0);
        expect(Boleto.generate()).toBe('00090000010000000000000000000000110000000000000');
        expect(Boleto.generate('collection')).toBe(
            '816900000000000000000000000000000000000000000000',
        );
        vi.spyOn(Math, 'random').mockReturnValue(0.9999999);
        expect(Boleto.generate()).toBe('99999999999999999999099999999990799999999999999');
        expect(Boleto.generate('collection')).toBe(
            '899099999994999999999997999999999997999999999997',
        );
        expect(Boleto.generate('bank', true)).toBe(
            '99999.99999 99999.999990 99999.999990 7 99999999999999',
        );
    });

    it('throws a RangeError for an unknown type', () => {
        expect(() => Boleto.generate('cobranca' as BoletoType)).toThrow(
            new RangeError('Unknown boleto type: cobranca'),
        );
    });
});
