import { describe, it, expect } from 'vitest';
import { build, format, generate, isValid, parse, strip, validate } from '../src/functions.js';

/** The static example of the Manual de Padrões para Iniciação do Pix. */
const STATIC =
    '00020126580014br.gov.bcb.pix0136123e4567-e12b-12d1-a456-4266554400005204000053039865802BR5913Fulano de Tal6008BRASILIA62070503***63041D3D';

describe('functional helpers', () => {
    it('isValid()', () => {
        expect(isValid(STATIC)).toBe(true);
        expect(isValid(STATIC.slice(0, -1) + 'E')).toBe(false);
    });

    it('validate()', () => {
        expect(validate(` ${STATIC}\n`)).toEqual({
            valid: true,
            reason: null,
            normalized: STATIC,
            meta: {
                uf: null,
                type: 'static',
                brand: null,
                keyType: 'evp',
                isMatriz: null,
                isAlphanumeric: null,
                pattern: null,
            },
        });
        expect(validate('pix').reason).toBe('invalid_format');
    });

    it('format() and strip()', () => {
        expect(format(`\t${STATIC} `)).toBe(STATIC);
        expect(strip(`\t${STATIC} `)).toBe(STATIC);
    });

    it('parse()', () => {
        expect(parse(STATIC)?.key).toBe('123e4567-e12b-12d1-a456-426655440000');
        expect(parse('pix')).toBeNull();
    });

    it('build()', () => {
        expect(
            build({
                key: '123e4567-e12b-12d1-a456-426655440000',
                merchantName: 'Fulano de Tal',
                merchantCity: 'BRASILIA',
            }),
        ).toBe(STATIC);
    });

    it('generate()', () => {
        expect(parse(generate())?.keyType).toBe('evp');
        expect(parse(generate('cpf'))?.keyType).toBe('cpf');
        expect(parse(generate('phone'))?.keyType).toBe('phone');
    });
});
