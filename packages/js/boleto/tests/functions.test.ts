import { describe, it, expect } from 'vitest';
import {
    format,
    generate,
    isValid,
    parse,
    strip,
    toBarcode,
    toLinhaDigitavel,
    validate,
} from '../src/functions.js';

/** O exemplo resolvido do Santander (Cash Management, Código de Barras, Cobrança, v36). */
const SANTANDER = '033990282.7 0335666124.3 5780020101.4 8 20460000027371';
const SANTANDER_LINE = '03399028270335666124357800201014820460000027371';
const SANTANDER_BARCODE = '03398204600000273719028203356661245780020101';

describe('functional helpers', () => {
    it('isValid()', () => {
        expect(isValid(SANTANDER)).toBe(true);
        expect(isValid(SANTANDER_BARCODE)).toBe(true);
        expect(isValid('03399028280335666124357800201014820460000027371')).toBe(false);
    });

    it('validate()', () => {
        expect(validate(SANTANDER)).toEqual({
            valid: true,
            reason: null,
            normalized: SANTANDER_LINE,
            meta: {
                uf: null,
                type: 'bancario',
                brand: null,
                keyType: null,
                isMatriz: null,
                isAlphanumeric: null,
                pattern: null,
            },
        });
        expect(validate('123').reason).toBe('wrong_length');
    });

    it('format()', () => {
        expect(format(SANTANDER_LINE)).toBe(
            '03399.02827 03356.661243 57800.201014 8 20460000027371',
        );
        expect(format(SANTANDER_BARCODE)).toBe(SANTANDER_BARCODE);
        expect(format('033')).toBe('033');
    });

    it('strip()', () => {
        expect(strip(SANTANDER)).toBe(SANTANDER_LINE);
    });

    it('parse(), toBarcode() and toLinhaDigitavel()', () => {
        expect(parse(SANTANDER)?.amountInCents).toBe(27371);
        expect(parse('123')).toBeNull();
        expect(toBarcode(SANTANDER)).toBe(SANTANDER_BARCODE);
        expect(toLinhaDigitavel(SANTANDER_BARCODE)).toBe(SANTANDER_LINE);
        expect(toBarcode('123')).toBeNull();
        expect(toLinhaDigitavel('123')).toBeNull();
    });

    it('generate()', () => {
        expect(generate()).toMatch(/^\d{47}$/);
        expect(generate('bancario')).toMatch(/^\d{47}$/);
        expect(generate('arrecadacao')).toMatch(/^8\d{47}$/);
        expect(generate('bancario', true)).toMatch(
            /^\d{5}\.\d{5} \d{5}\.\d{6} \d{5}\.\d{6} \d \d{14}$/,
        );
        expect(generate('arrecadacao', true)).toMatch(/^(\d{11}-\d ){3}\d{11}-\d$/);
        expect(generate('arrecadacao', false)).toMatch(/^\d{48}$/);
        expect(isValid(generate('arrecadacao', true))).toBe(true);
    });
});
