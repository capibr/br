import { afterEach, describe, it, expect, vi } from 'vitest';
import { ValidationException } from '@capibr/core';
import { all } from '@capibr/ddd';
import { SHORT_CODES } from '../src/short-codes.js';
import { Telefone } from '../src/telefone.js';

afterEach(() => {
    vi.restoreAllMocks();
});

const reason = (value: string) => new Telefone(value).validate().reason;

describe('validation', () => {
    it('accepts every area code in force, landline and mobile', () => {
        for (const { ddd, uf } of all()) {
            expect(new Telefone(`${ddd}23456789`).info()).toEqual({ type: 'landline', ddd, uf });
            expect(new Telefone(`${ddd}987654321`).info()).toEqual({ type: 'mobile', ddd, uf });
        }
    });

    it('checks the first digit of the user code: 2 to 6 (8 digits), 7 to 9 (9 digits)', () => {
        for (const d of '0123456789') {
            const landline = d >= '2' && d <= '6' ? null : 'invalid_format';
            const mobile = d >= '7' ? null : 'invalid_format';
            expect(reason(`11${d}2345678`), `landline ${d}`).toBe(landline);
            expect(reason(`11${d}23456789`), `mobile ${d}`).toBe(mobile);
        }
        // Só o primeiro dígito conta.
        expect(reason('1112345678')).toBe('invalid_format');
        expect(reason('1172345678')).toBe('invalid_format');
        expect(reason('11612345789')).toBe('invalid_format');
        expect(reason('11198765432')).toBe('invalid_format');
    });

    it('tells satellite (700) from mobile', () => {
        expect(new Telefone('11700123456').info()?.type).toBe('satellite');
        expect(new Telefone('11701234567').info()?.type).toBe('mobile');
        expect(new Telefone('11770012345').info()?.type).toBe('mobile');
        expect(new Telefone('70700123456').info()).toBeNull();
    });

    it('reports an area code that is not in force as unknown_uf', () => {
        for (const ddd of ['10', '20', '23', '30', '52', '56', '90']) {
            expect(reason(`${ddd}987654321`), ddd).toBe('unknown_uf');
        }
    });

    it('checks the format before the area code', () => {
        expect(reason('20187654321')).toBe('invalid_format');
    });

    it('accepts the non-geographic series only after 0, with 7 more digits', () => {
        expect(new Telefone('08001234567').info()?.type).toBe('toll_free');
        expect(new Telefone('03001234567').info()?.type).toBe('shared_cost');
        expect(new Telefone('03031234567').info()?.type).toBe('shared_cost');
        expect(new Telefone('05001234567').info()?.type).toBe('donation');
        expect(new Telefone('09001234567').info()?.type).toBe('premium_rate');
        expect(reason('0800123456')).toBe('wrong_length');
        // 0 + 11 dígitos: o 0 é o prefixo nacional, e 80 não é código de área em vigor.
        expect(reason('080012345678')).toBe('invalid_format');
        expect(reason('0800123456789')).toBe('wrong_length');
        expect(reason('0800')).toBe('invalid_format');
        expect(reason('0123456789')).toBe('wrong_length');
        // 0 + 10 dígitos que não são série: o 0 é o prefixo nacional.
        expect(new Telefone('03011234567').strip()).toBe('3011234567');
        expect(new Telefone('08011234567').strip()).toBe('8011234567');
    });

    it('accepts every designated short code and nothing else of 3 to 5 digits', () => {
        for (const [code, type] of SHORT_CODES) {
            expect(new Telefone(code).info(), code).toEqual({ type, ddd: null, uf: null });
        }
        expect(reason('120')).toBe('invalid_format');
        expect(reason('1031')).toBe('invalid_format');
        expect(reason('10399')).toBe('invalid_format');
        expect(reason('999')).toBe('invalid_format');
        expect(reason('0100')).toBe('invalid_format');
        expect(reason('01331')).toBe('invalid_format');
        expect(reason('12')).toBe('wrong_length');
        expect(reason('199999')).toBe('wrong_length');
    });

    it('rejects other lengths', () => {
        expect(reason('')).toBe('wrong_length');
        expect(reason('23456789')).toBe('wrong_length');
        expect(reason('987654321')).toBe('wrong_length');
        expect(reason('119876543210')).toBe('wrong_length');
        expect(reason('1198765432101')).toBe('wrong_length');
    });

    it('rejects any character it does not drop', () => {
        for (const other of ['_', '/', ',', '+', '#', '*', '\0', '\u00a0', '\u2028', '\uff15']) {
            expect(reason(`11987654321${other}`), JSON.stringify(other)).toBe('invalid_format');
        }
        expect(reason('+1 202 555 0100')).toBe('invalid_format');
        expect(reason('+055 11 98765-4321')).toBe('invalid_format');
    });

    it('rejects a value that is not a string (plain JavaScript callers)', () => {
        expect(new Telefone(null as unknown as string).validate().reason).toBe('invalid_format');
        expect(new Telefone(11987654321 as unknown as string).isValid()).toBe(false);
    });
});

describe('strip()', () => {
    it('drops ASCII whitespace, dots, hyphens and parentheses', () => {
        for (const sep of ['\t', '\n', '\v', '\f', '\r', ' ', '.', '-', '(', ')']) {
            expect(new Telefone(`11${sep}98765${sep}4321`).strip(), JSON.stringify(sep)).toBe(
                '11987654321',
            );
        }
    });

    it('drops +55 wherever the rest leads', () => {
        expect(new Telefone('+5511987654321').strip()).toBe('11987654321');
        expect(new Telefone('+55190').strip()).toBe('190');
        expect(new Telefone('+55').strip()).toBe('');
        expect(new Telefone('+5').strip()).toBe('+5');
        expect(new Telefone('+65511987654321').strip()).toBe('+65511987654321');
    });

    it('drops a bare 55 only before 10 or 11 digits', () => {
        expect(new Telefone('551123456789').strip()).toBe('1123456789');
        expect(new Telefone('5511987654321').strip()).toBe('11987654321');
        expect(new Telefone('55987654321').strip()).toBe('55987654321');
        expect(new Telefone('5523456789').strip()).toBe('5523456789');
        expect(new Telefone('55119876543210').strip()).toBe('55119876543210');
        expect(new Telefone('x5511987654321').strip()).toBe('x5511987654321');
        expect(new Telefone('5511987654321x').strip()).toBe('5511987654321x');
    });

    it('drops 0 and a carrier selection code (two digits from 1 to 9) before 10 or 11 digits', () => {
        expect(new Telefone('0211123456789').strip()).toBe('1123456789');
        expect(new Telefone('02111987654321').strip()).toBe('11987654321');
        expect(new Telefone('0991123456789').strip()).toBe('1123456789');
        expect(new Telefone('0101123456789').strip()).toBe('0101123456789');
        expect(new Telefone('0011123456789').strip()).toBe('0011123456789');
        expect(new Telefone('021119876543210').strip()).toBe('021119876543210');
        expect(new Telefone('x0211123456789').strip()).toBe('x0211123456789');
        expect(new Telefone('0211123456789x').strip()).toBe('0211123456789x');
    });

    it('drops the national prefix 0 alone before 10 or 11 digits', () => {
        expect(new Telefone('01123456789').strip()).toBe('1123456789');
        expect(new Telefone('011987654321').strip()).toBe('11987654321');
        expect(new Telefone('0123456789').strip()).toBe('0123456789');
        expect(new Telefone('x01123456789').strip()).toBe('x01123456789');
        expect(new Telefone('01123456789x').strip()).toBe('01123456789x');
    });

    it('keeps the 0 of a non-geographic number', () => {
        expect(new Telefone('0800 123 4567').strip()).toBe('08001234567');
        expect(new Telefone('0303 123 4567').strip()).toBe('03031234567');
    });
});

describe('format() and formatE164()', () => {
    it('applies the national masks', () => {
        expect(new Telefone('1123456789').format()).toBe('(11) 2345-6789');
        expect(new Telefone('9123456789').format()).toBe('(91) 2345-6789');
        expect(new Telefone('91987654321').format()).toBe('(91) 98765-4321');
        expect(new Telefone('11987654321').format()).toBe('(11) 98765-4321');
        expect(new Telefone('08001234567').format()).toBe('0800 123 4567');
        expect(new Telefone('190').format()).toBe('190');
    });

    it('leaves a value that fits no mask stripped', () => {
        expect(new Telefone('0123456789').format()).toBe('0123456789');
        expect(new Telefone('1198765432').format()).toBe('(11) 9876-5432');
        expect(new Telefone('11234567890').format()).toBe('(11) 23456-7890');
        expect(new Telefone('119876543210').format()).toBe('119876543210');
        expect(new Telefone('080012345678').format()).toBe('(80) 01234-5678');
        expect(new Telefone('0800123456789').format()).toBe('0800123456789');
        expect(new Telefone('x1123456789').format()).toBe('x1123456789');
        expect(new Telefone('1123456789x').format()).toBe('1123456789x');
    });

    it('writes +55 before a number with an area code only', () => {
        expect(new Telefone('(11) 2345-6789').formatE164()).toBe('+551123456789');
        expect(new Telefone('11987654321').formatE164()).toBe('+5511987654321');
        expect(new Telefone('0800 123 4567').formatE164()).toBe('08001234567');
        expect(new Telefone('190').formatE164()).toBe('190');
        expect(new Telefone('987654321').formatE164()).toBe('987654321');
        expect(new Telefone('119876543210').formatE164()).toBe('119876543210');
        expect(new Telefone('x1123456789').formatE164()).toBe('x1123456789');
        expect(new Telefone('1123456789x').formatE164()).toBe('1123456789x');
    });
});

describe('info() and meta', () => {
    it('is null for an invalid number', () => {
        expect(new Telefone('2345-6789').info()).toBeNull();
    });

    it('is null for a value accepted by the allow list only', () => {
        const t = new Telefone('123').allowList(['123']);
        expect(t.isValid()).toBe(true);
        expect(t.validate().meta).toBeNull();
        expect(t.info()).toBeNull();
    });

    it('carries the type and the state in meta', () => {
        const meta = new Telefone('(61) 3333-4444').validate().meta;
        expect(meta?.type).toBe('landline');
        expect(meta?.uf).toBe('DF');
        expect(new Telefone('0800 123 4567').validate().meta?.uf).toBeNull();
    });
});

describe('lists and exceptions', () => {
    it('denyList() and allowList() compare in national form', () => {
        expect(new Telefone('+55 11 98765-4321').denyList(['11987654321']).validate().reason).toBe(
            'denied',
        );
        expect(new Telefone('(11) 1234-5678').allowList(['011 1234 5678']).isValid()).toBe(true);
    });

    it('validateOrFail() throws with the document name and the reason', () => {
        expect(() => new Telefone('11987654321').validateOrFail()).not.toThrow();
        try {
            new Telefone('(20) 98765-4321').validateOrFail();
            expect.unreachable();
        } catch (e) {
            expect(e).toBeInstanceOf(ValidationException);
            expect((e as ValidationException).document).toBe('telefone');
            expect((e as ValidationException).reason).toBe('unknown_uf');
        }
    });
});

/** Faz Math.random() devolver, em ordem, os valores que sorteiam `indexes` entre `size` opções. */
function draw(draws: [number, number][]): void {
    const spy = vi.spyOn(Math, 'random');
    for (const [i, size] of draws) {
        spy.mockReturnValueOnce((i + 0.5) / size);
    }
}

describe('generate()', () => {
    it('generates valid numbers of every kind (300 samples each)', () => {
        const types = [
            'mobile',
            'landline',
            'satellite',
            'toll_free',
            'shared_cost',
            'donation',
            'premium_rate',
            'emergency',
            'public_utility',
        ] as const;
        for (const type of types) {
            for (let i = 0; i < 300; i++) {
                const value = Telefone.generate(type);
                expect(new Telefone(value).info()?.type, `${type} ${value}`).toBe(type);
            }
        }
    });

    it('uses mobile by default and the ranges in use: 9 for mobile, 2 to 5 for landline', () => {
        for (let i = 0; i < 300; i++) {
            expect(Telefone.generate()).toMatch(/^[1-9]{2}9\d{8}$/);
            expect(Telefone.generate('landline')).toMatch(/^[1-9]{2}[2-5]\d{7}$/);
            expect(Telefone.generate('satellite')).toMatch(/^[1-9]{2}700\d{6}$/);
        }
    });

    it('keeps the area code it is given, in any accepted form', () => {
        expect(Telefone.generate('mobile', '61')).toMatch(/^619\d{8}$/);
        expect(Telefone.generate('landline', 21)).toMatch(/^21[2-5]\d{7}$/);
        expect(Telefone.generate('mobile', '(011)')).toMatch(/^119\d{8}$/);
    });

    it('draws the area code among the 67 in force when none is given', () => {
        const codes = all();
        draw([[0, codes.length]]);
        expect(Telefone.generate('mobile').slice(0, 2)).toBe('11');
        draw([[codes.length - 1, codes.length]]);
        expect(Telefone.generate('mobile').slice(0, 2)).toBe('99');
        draw([[2, 4]]);
        expect(Telefone.generate('landline', '11').slice(2, 3)).toBe('4');
    });

    it('draws among the codes and series of the kind asked for', () => {
        draw([[1, 2]]);
        expect(Telefone.generate('shared_cost').slice(0, 4)).toBe('0303');
        draw([[0, 2]]);
        expect(Telefone.generate('shared_cost').slice(0, 4)).toBe('0300');
        const emergency = [...SHORT_CODES].filter(([, t]) => t === 'emergency').map(([c]) => c);
        draw([[0, emergency.length]]);
        expect(Telefone.generate('emergency')).toBe('100');
        draw([[emergency.length - 1, emergency.length]]);
        expect(Telefone.generate('emergency')).toBe('911');
    });

    it('ignores the area code for numbers without one', () => {
        expect(Telefone.generate('toll_free', '20')).toMatch(/^0800\d{7}$/);
        expect(Telefone.generate('emergency', '20')).toMatch(/^\d{3}$/);
    });

    it('formats when asked', () => {
        expect(Telefone.generate('mobile', '11', true)).toMatch(/^\(11\) 9\d{4}-\d{4}$/);
        expect(Telefone.generate('landline', '11', true)).toMatch(/^\(11\) [2-5]\d{3}-\d{4}$/);
        expect(Telefone.generate('toll_free', null, true)).toMatch(/^0800 \d{3} \d{4}$/);
        expect(Telefone.generate('mobile', '11', false)).toMatch(/^119\d{8}$/);
    });

    it('throws for an area code that is not in force', () => {
        try {
            Telefone.generate('mobile', '20');
            expect.unreachable();
        } catch (e) {
            expect(e).toBeInstanceOf(ValidationException);
            expect((e as ValidationException).document).toBe('telefone');
            expect((e as ValidationException).reason).toBe('unknown_uf');
            expect((e as ValidationException).normalized).toBe('20');
        }
        expect(() => Telefone.generate('landline', 52)).toThrow(ValidationException);
    });

    it('throws for an unknown kind (plain JavaScript callers)', () => {
        expect(() => Telefone.generate('fax' as never)).toThrow(
            new RangeError('telefone: unknown type "fax"'),
        );
    });
});
