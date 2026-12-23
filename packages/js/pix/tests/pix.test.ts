import { afterEach, describe, it, expect, vi } from 'vitest';
import { ValidationException } from '@capibr/core';
import { isValid as isValidCnpj } from '@capibr/cnpj';
import { isValid as isValidCpf } from '@capibr/cpf';
import { Pix, type PixKeyType } from '../src/pix.js';

afterEach(() => {
    vi.restoreAllMocks();
});

/** Faz Math.random() devolver, em ordem, os valores que sorteiam `indexes` entre `size` opções. */
function draw(size: number, indexes: number[]): ReturnType<typeof vi.spyOn> {
    const spy = vi.spyOn(Math, 'random');
    for (const i of indexes) {
        spy.mockReturnValueOnce((i + 0.5) / size);
    }
    return spy;
}

const DDDS =
    '11 12 13 14 15 16 17 18 19 21 22 24 27 28 31 32 33 34 35 37 38 41 42 43 44 45 46 47 48 49 51 53 54 55 61 62 63 64 65 66 67 68 69 71 73 74 75 77 79 81 82 83 84 85 86 87 88 89 91 92 93 94 95 96 97 98 99'.split(
        ' ',
    );

describe(Pix.name, () => {
    it('accepts each of the five key types and reports keyType', () => {
        const cases: Array<[string, PixKeyType]> = [
            ['52998224725', 'cpf'],
            ['84773274000103', 'cnpj'],
            ['pix@bcb.gov.br', 'email'],
            ['+5510998765432', 'phone'],
            ['550e8400-e29b-41d4-a716-446655440000', 'evp'],
        ];

        for (const [key, type] of cases) {
            const result = new Pix(key).validate();
            expect(result.valid, key).toBe(true);
            expect(result.meta?.keyType, key).toBe(type);
        }
    });

    it('validate() returns the full result with the key type in meta', () => {
        expect(new Pix('  pix@bcb.gov.br ').validate()).toEqual({
            valid: true,
            reason: null,
            normalized: 'pix@bcb.gov.br',
            meta: {
                uf: null,
                type: null,
                brand: null,
                keyType: 'email',
                isHeadOffice: null,
                isAlphanumeric: null,
                pattern: null,
            },
        });
    });

    it('accepts a generic UUID as EVP (the DICT does not require version 4)', () => {
        expect(new Pix('123e4567-e89b-12d3-a456-426655440000').isValid()).toBe(true);
        expect(new Pix('f81d4fae-7dec-11d0-a765-00a0c91e6bf6').validate().meta?.keyType).toBe(
            'evp',
        );
    });

    it('accepts an EVP in upper or mixed case and keeps the case', () => {
        const r = new Pix('F81D4FAE-7DEC-11d0-A765-00A0C91E6BF6').validate();
        expect(r.valid).toBe(true);
        expect(r.meta?.keyType).toBe('evp');
        expect(r.normalized).toBe('F81D4FAE-7DEC-11d0-A765-00A0C91E6BF6');
    });

    it('accepts digits and letters in every EVP group', () => {
        expect(new Pix('a1b2c3d4-e5f6-a7b8-c9d0-e1f2a3b4c5d6').isValid()).toBe(true);
        expect(new Pix('11111111-2222-3333-4444-555555555555').isValid()).toBe(true);
        expect(new Pix('aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee').isValid()).toBe(true);
    });

    it('rejects an EVP with a wrong group, character or extra text', () => {
        for (const bad of [
            'x550e8400-e29b-41d4-a716-446655440000',
            '550e8400-e29b-41d4-a716-446655440000x',
            '550e840-e29b-41d4-a716-446655440000',
            '550e84000-e29b-41d4-a716-446655440000',
            '550e8400-e29-41d4-a716-446655440000',
            '550e8400-e29b-41d-a716-446655440000',
            '550e8400-e29b-41d4-a71-446655440000',
            '550e8400-e29b-41d4-a716-44665544000',
            '550e8400-e29b-41d4-a716-4466554400000',
            '550e8400-e29b-41d4-a716-44665544000g',
            '550e8400e29b41d4a716446655440000',
            '{550e8400-e29b-41d4-a716-446655440000}',
        ]) {
            expect(new Pix(bad).validate().reason, bad).toBe('invalid_format');
        }
    });

    it('trims the characters that PHP trim() removes, on both ends', () => {
        for (const ws of [' ', '\t', '\n', '\r', '\0', '\v']) {
            const r = new Pix(`${ws}${ws}pix@bcb.gov.br${ws}`).validate();
            expect(r.valid, JSON.stringify(ws)).toBe(true);
            expect(r.normalized, JSON.stringify(ws)).toBe('pix@bcb.gov.br');
        }
        expect(new Pix('  pix@bcb.gov.br  ').isValid()).toBe(true);
        expect(new Pix(' \t52998224725\n').validate().meta?.keyType).toBe('cpf');
    });

    it('keeps any other surrounding character', () => {
        for (const other of ['\f', '\u00a0', '\u2028', '\ufeff', '_']) {
            const r = new Pix(`${other}52998224725${other}`).validate();
            expect(r.reason, JSON.stringify(other)).toBe('invalid_format');
            expect(r.normalized, JSON.stringify(other)).toBe(`${other}52998224725${other}`);
        }
    });

    it('trims a value made only of whitespace down to the empty string', () => {
        expect(new Pix(' \t\n\r\0\v ').strip()).toBe('');
        expect(new Pix(' \t\n\r\0\v ').validate().reason).toBe('invalid_format');
        expect(new Pix('').strip()).toBe('');
    });

    it('rejects a CPF or CNPJ key that fails its checksum with bad_check_digit', () => {
        expect(new Pix('52998224724').validate().reason).toBe('bad_check_digit');
        expect(new Pix('84773274000104').validate().reason).toBe('bad_check_digit');
    });

    it('rejects a CPF or CNPJ key made of one repeated digit with bad_check_digit', () => {
        expect(new Pix('11111111111').validate().reason).toBe('bad_check_digit');
        expect(new Pix('00000000000000').validate().reason).toBe('bad_check_digit');
    });

    it('takes CPF and CNPJ keys as digits only (no mask, no letters)', () => {
        for (const bad of [
            '529.982.247-25',
            '84.773.274/0001-03',
            '12ABC34501DE35',
            'a52998224725',
            '52998224725a',
            'a84773274000103',
            '84773274000103a',
            '5299822472',
            '529982247250',
            '5299822472500',
            '847732740001030',
        ]) {
            expect(new Pix(bad).validate().reason, bad).toBe('invalid_format');
        }
    });

    it('rejects malformed keys with invalid_format', () => {
        for (const bad of ['notanemail@', '+55', 'abc', '', '999.999.999-99', 'not-a-uuid-value']) {
            expect(new Pix(bad).validate().reason, bad).toBe('invalid_format');
        }
    });

    it('accepts an e-mail up to the 77-byte DICT limit and rejects 78', () => {
        expect(new Pix('a'.repeat(70) + '@x.com').isValid()).toBe(true); // 76
        expect(new Pix('a'.repeat(71) + '@x.com').isValid()).toBe(true); // 77
        expect(new Pix('a'.repeat(72) + '@x.com').validate().reason).toBe('invalid_format'); // 78
    });

    it('counts the e-mail length in UTF-8 bytes, as PHP does', () => {
        // 'é' é uma unidade UTF-16, mas dois bytes UTF-8.
        expect(new Pix('é' + 'a'.repeat(69) + '@x.com').isValid()).toBe(true); // 77 bytes
        expect(new Pix('éé' + 'a'.repeat(68) + '@x.com').validate().reason).toBe('invalid_format'); // 78 bytes
    });

    it('rejects an e-mail without a local part, a domain or a dot after the domain', () => {
        for (const bad of [
            '@bcb.gov.br',
            'pix@',
            'pix@bcb',
            'pix@.br',
            'pix@bcb.',
            'pix@@bcb.br',
        ]) {
            expect(new Pix(bad).validate().reason, bad).toBe('invalid_format');
        }
    });

    it('rejects an e-mail with a second @ anywhere', () => {
        for (const bad of ['a@b@c.d', '@a@b.c', 'a@b.c@', 'a@b.c@d', 'a@@b.c']) {
            expect(new Pix(bad).validate().reason, bad).toBe('invalid_format');
        }
    });

    it('rejects an e-mail with ASCII whitespace in any part', () => {
        for (const ws of ['\t', '\n', '\v', '\f', '\r', ' ']) {
            for (const bad of [`p${ws}x@bcb.br`, `pix@b${ws}b.br`, `pix@bcb.b${ws}r`]) {
                expect(new Pix(bad).validate().reason, JSON.stringify(bad)).toBe('invalid_format');
            }
        }
    });

    it('accepts other characters in an e-mail, Unicode spaces included (as PHP does)', () => {
        expect(new Pix('a.b+c@d-e.f.g').validate().meta?.keyType).toBe('email');
        expect(new Pix('jo\u00e3o@exemplo.com.br').validate().meta?.keyType).toBe('email');
        expect(new Pix('a\u00a0b@c.d').validate().meta?.keyType).toBe('email');
    });

    it('accepts E.164 from 3 to 15 digits (phone key)', () => {
        expect(new Pix('+551').validate().meta?.keyType).toBe('phone'); // 3 dígitos
        expect(new Pix('+' + '1'.repeat(15)).validate().meta?.keyType).toBe('phone'); // 15 dígitos
        expect(new Pix('+5511987654321').validate().meta?.keyType).toBe('phone');
        expect(new Pix('+12025550123').validate().meta?.keyType).toBe('phone');
        expect(new Pix('+90').validate().reason).toBe('invalid_format'); // 2 dígitos
        expect(new Pix('+' + '1'.repeat(16)).validate().reason).toBe('invalid_format'); // 16
    });

    it('rejects a malformed phone key', () => {
        for (const bad of [
            '+',
            '+0511987654321',
            '++5511987654321',
            '+5511987654321x',
            '+55 11 98765-4321',
            '+55a11987654321',
            '5511987654321+',
        ]) {
            expect(new Pix(bad).validate().reason, bad).toBe('invalid_format');
        }
    });

    it('meta is null for an invalid key', () => {
        expect(new Pix('abc').validate().meta).toBeNull();
    });

    it('allowList() and denyList() compare the trimmed key', () => {
        expect(new Pix('abc').allowList([' abc ']).isValid()).toBe(true);
        expect(new Pix('abc').allowList(['abc']).validate().meta).toBeNull();
        expect(new Pix(' pix@bcb.gov.br').denyList(['pix@bcb.gov.br']).validate().reason).toBe(
            'denied',
        );
    });

    it('validateOrFail() throws with the pix document prefix', () => {
        expect(() => new Pix('abc').validateOrFail()).toThrow(ValidationException);
        expect(() => new Pix('abc').validateOrFail()).toThrow('pix: invalid_format');
        expect(new Pix('pix@bcb.gov.br').validateOrFail()).toBeUndefined();
    });

    it('raw(), strip() and format() (no mask: the trimmed key)', () => {
        const pix = new Pix(' 52998224725 ');
        expect(pix.raw()).toBe(' 52998224725 ');
        expect(pix.strip()).toBe('52998224725');
        expect(pix.format()).toBe('52998224725');
    });

    it('reports a non-string input as invalid_format', () => {
        for (const input of [null, undefined, 52998224725, { v: 1 }]) {
            const doc = new Pix(input as unknown as string);
            expect(doc.validate()).toEqual({
                valid: false,
                reason: 'invalid_format',
                normalized: '',
                meta: null,
            });
        }
    });

    it('answers a 1 MB input in linear time, without backtracking', () => {
        // Protege contra uma expressão regular com retrocesso: a execução levaria minutos.
        const MB = 1024 * 1024;
        for (const value of [
            '1'.repeat(MB),
            ' '.repeat(MB),
            ' '.repeat(MB) + 'x' + ' '.repeat(MB),
            '+' + '1'.repeat(MB),
            'a@'.repeat(MB / 2),
            'a.'.repeat(MB / 2) + '@b.c',
            '0-'.repeat(MB / 2),
        ]) {
            const pix = new Pix(value).denyList(['0']).allowList(['1']);
            expect(pix.validate().reason).toBe('invalid_format');
        }
    });
});

describe('Pix.generate()', () => {
    for (const type of ['cpf', 'cnpj', 'email', 'phone', 'evp'] as const) {
        it(`generates valid ${type} keys detected as ${type} (100 samples)`, () => {
            for (let i = 0; i < 100; i++) {
                const value = Pix.generate(type);
                const result = new Pix(value).validate();
                expect(result.valid, value).toBe(true);
                expect(result.meta?.keyType, value).toBe(type);
            }
        });
    }

    it('generates a lower-case version-4 UUID by default', () => {
        for (let i = 0; i < 50; i++) {
            expect(Pix.generate()).toMatch(
                /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/,
            );
        }
    });

    it('uses the documented shapes', () => {
        const cpf = Pix.generate('cpf');
        expect(cpf).toMatch(/^\d{11}$/);
        expect(isValidCpf(cpf)).toBe(true);
        const cnpj = Pix.generate('cnpj');
        expect(cnpj).toMatch(/^\d{14}$/);
        expect(isValidCnpj(cnpj)).toBe(true);
        expect(Pix.generate('email')).toMatch(/^pix\d{8}@example\.com$/);
        expect(Pix.generate('phone')).toMatch(/^\+55[1-9]{2}9\d{8}$/);
    });

    it('builds the e-mail from eight random digits', () => {
        draw(10, [5, 2, 9, 9, 8, 2, 2, 4]);
        expect(Pix.generate('email')).toBe('pix52998224@example.com');
    });

    it('builds the phone from an area code, a 9 and eight random digits', () => {
        draw(67, [0]);
        draw(10, [8, 7, 6, 5, 4, 3, 2, 1]);
        expect(Pix.generate('phone')).toBe('+5511987654321');

        draw(67, [66]);
        draw(10, [0, 0, 0, 0, 0, 0, 0, 0]);
        expect(Pix.generate('phone')).toBe('+5599900000000');
    });

    it('uses every real area code (DDD) and no other in phone keys', () => {
        const seen = new Set<string>();
        for (let i = 0; i < 3000; i++) {
            seen.add(Pix.generate('phone').slice(3, 5));
        }
        expect([...seen].sort()).toEqual(DDDS);
    });

    it('builds the random key from hexadecimal digits, version 4 and a variant', () => {
        // Primeiro a variante, depois 30 dígitos hexadecimais (8 + 4 + 3 + 3 + 12).
        const spy = vi.spyOn(Math, 'random');
        spy.mockReturnValueOnce(0.5 / 4); // variante '8'
        for (let i = 0; i < 30; i++) {
            spy.mockReturnValueOnce(((i % 16) + 0.5) / 16);
        }
        expect(Pix.generate('evp')).toBe('01234567-89ab-4cde-8f01-23456789abcd');
        expect(spy).toHaveBeenCalledTimes(31);
    });

    it('draws the variant from 8, 9, a and b', () => {
        for (const [i, variant] of ['8', '9', 'a', 'b'].entries()) {
            const spy = vi.spyOn(Math, 'random');
            spy.mockReturnValueOnce((i + 0.5) / 4);
            spy.mockReturnValue(0.99);
            expect(Pix.generate('evp')).toBe(`ffffffff-ffff-4fff-${variant}fff-ffffffffffff`);
            spy.mockRestore();
        }
    });

    it('covers every UUID variant digit', () => {
        const variants = new Set<string>();
        for (let i = 0; i < 400; i++) {
            variants.add(Pix.generate('evp')[19] as string);
        }
        expect([...variants].sort()).toEqual(['8', '9', 'a', 'b']);
    });

    it('throws a RangeError for an unknown type', () => {
        expect(() => Pix.generate('iban' as PixKeyType)).toThrow(
            new RangeError('Unknown PIX key type: iban'),
        );
    });
});
