import { describe, expect, it } from 'vitest';
import { documentMeta } from '@capibr/core';
import { json, metaText, money, reasonText, record } from '../src/output.js';

describe('output', () => {
    it('explains each reason in Portuguese', () => {
        expect(reasonText('invalid_format')).toBe('formato inválido');
        expect(reasonText('wrong_length')).toBe('tamanho errado');
        expect(reasonText('bad_check_digit')).toBe('dígito verificador não confere');
        expect(reasonText('unknown_uf')).toBe('UF desconhecida');
        expect(reasonText('known_invalid')).toBe('sequência que nunca é emitida');
        expect(reasonText('denied')).toBe('valor bloqueado');
        expect(reasonText('unsupported_bank')).toBe('banco não suportado');
    });

    it('describes the metadata', () => {
        expect(metaText(null)).toBe('');
        expect(metaText(documentMeta({}))).toBe('');
        expect(
            metaText(
                documentMeta({
                    uf: 'SP',
                    type: 't',
                    brand: 'visa',
                    keyType: 'cpf',
                    isHeadOffice: true,
                    isAlphanumeric: true,
                    pattern: 'old',
                }),
            ),
        ).toBe('UF SP, tipo t, bandeira visa, chave cpf, matriz, alfanumérico, padrão old');
        expect(metaText(documentMeta({ isHeadOffice: false, isAlphanumeric: false }))).toBe(
            'filial, numérico',
        );
    });

    it('writes money the Brazilian way', () => {
        expect(money(0)).toBe('R$ 0,00');
        expect(money(5)).toBe('R$ 0,05');
        expect(money(100)).toBe('R$ 1,00');
        expect(money(123456)).toBe('R$ 1.234,56');
        expect(money(100000000)).toBe('R$ 1.000.000,00');
        expect(money(9999999999)).toBe('R$ 99.999.999,99');
    });

    it('aligns a record and leaves the empty fields out', () => {
        expect(
            record([
                ['a', 1],
                ['bbb', 'x'],
                ['cc', null],
            ]),
        ).toBe('a:   1\nbbb: x');
    });

    it('indents JSON with two spaces', () => {
        expect(json({ a: [1] })).toBe('{\n  "a": [\n    1\n  ]\n}');
    });
});
