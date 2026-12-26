import { afterEach, describe, it, expect, vi } from 'vitest';
import { ReasonCode, ValidationException } from '@capibr/core';
import { validate as validatePaymentCard } from '@capibr/payment-card';
import { isValid as isValidCep } from '@capibr/cep';
import { isValid as isValidCnh } from '@capibr/cnh';
import { isValid as isValidCnpj } from '@capibr/cnpj';
import { isValid as isValidCns } from '@capibr/cns';
import { isValid as isValidCpf } from '@capibr/cpf';
import { isValid as isValidIe } from '@capibr/ie';
import { isValid as isValidPis } from '@capibr/pis';
import { validate as validatePix } from '@capibr/pix';
import { validate as validateLicensePlate } from '@capibr/license-plate';
import { isValid as isValidRenavam } from '@capibr/renavam';
import { isValid as isValidRg } from '@capibr/rg';
import { info as phoneInfo } from '@capibr/phone';
import { isValid as isValidTituloEleitor } from '@capibr/titulo-eleitor';
import { paymentCard, company, person, vehicle, withSeed, type Person } from '../src/index.js';
import {
    ACTIVITIES,
    CEP_RANGES,
    COMPANY_SUFFIXES,
    FIRST_NAMES,
    FOLD,
    SURNAMES,
    TITULO_UF_CODES,
    UFS,
} from '../src/tables.js';

const REFERENCE = '2026-12-23';
const SEEDS = Array.from({ length: 300 }, (_, i) => i * 7919 - 1000);

/** Anos completos entre uma data de nascimento ISO e uma data de referência ISO. */
function ageOn(birth: string, reference: string): number {
    const [by, bm, bd] = birth.split('-').map(Number) as [number, number, number];
    const [ry, rm, rd] = reference.split('-').map(Number) as [number, number, number];
    return ry - by - (rm < bm || (rm === bm && rd < bd) ? 1 : 0);
}

/** `true` quando os cinco primeiros dígitos de `cep` caem numa faixa de `uf`. */
function cepInState(cep: string, uf: string): boolean {
    const prefix = Number(cep.replace('-', '').slice(0, 5));
    return (CEP_RANGES[uf] ?? []).some(([low, high]) => prefix >= low && prefix <= high);
}

/** Forma ASCII de um nome, escrita letra a letra (sem depender do código testado). */
function ascii(name: string): string {
    return name
        .normalize('NFD')
        .replace(/[\u0300-\u036f]/g, '')
        .toLowerCase();
}

function checkPerson(p: Person, reference: string): void {
    const [first, middle, last] = p.name.split(' ') as [string, string, string];
    expect(p.name.split(' ')).toHaveLength(3);
    expect(FIRST_NAMES[p.sex]).toContain(first);
    expect(SURNAMES).toContain(middle);
    expect(SURNAMES).toContain(last);
    expect(middle).not.toBe(last);
    expect(UFS).toContain(p.uf);
    expect(ageOn(p.birthDate, reference)).toBe(p.age);
    expect(isValidCpf(p.cpf)).toBe(true);
    expect(isValidRg(p.rg)).toBe(true);
    expect(p.rg).toMatch(/^\d{9}$/);
    expect(isValidCnh(p.cnh)).toBe(true);
    expect(isValidTituloEleitor(p.tituloEleitor)).toBe(true);
    expect(p.tituloEleitor.slice(8, 10)).toBe(TITULO_UF_CODES[p.uf]);
    expect(isValidPis(p.pis)).toBe(true);
    expect(isValidCns(p.cns)).toBe(true);
    expect(isValidCep(p.cep)).toBe(true);
    expect(cepInState(p.cep, p.uf)).toBe(true);
    const phone = phoneInfo(p.phone);
    const mobile = phoneInfo(p.mobile);
    expect(phone).toEqual({ type: 'landline', ddd: phone?.ddd, uf: p.uf });
    expect(mobile).toEqual({ type: 'mobile', ddd: phone?.ddd, uf: p.uf });
    expect(p.email).toMatch(
        new RegExp(`^${ascii(first)}\\.${ascii(last)}[1-9][0-9]@example\\.(com|net|org)$`),
    );
}

afterEach(() => {
    vi.useRealTimers();
});

describe('person()', () => {
    it('gives documents that pass their validators and agree with the state', () => {
        for (const seed of SEEDS) {
            checkPerson(person({ seed, referenceDate: REFERENCE }), REFERENCE);
        }
    });

    it('draws without a seed too, and the draws differ', () => {
        const people = Array.from({ length: 50 }, () => person({ referenceDate: REFERENCE }));
        for (const p of people) {
            checkPerson(p, REFERENCE);
        }
        expect(new Set(people.map((p) => p.cpf)).size).toBeGreaterThan(45);
        expect(new Set(people.map((p) => p.uf)).size).toBeGreaterThan(10);
        expect(new Set(people.map((p) => p.sex)).size).toBe(2);
    });

    it('keeps every state, sex and age range asked for', () => {
        for (const [i, uf] of UFS.entries()) {
            for (const sex of ['F', 'M'] as const) {
                const p = person({
                    seed: i,
                    uf: uf.toLowerCase(),
                    sex,
                    minAge: 20 + i,
                    maxAge: 22 + i,
                    referenceDate: REFERENCE,
                });
                checkPerson(p, REFERENCE);
                expect([p.uf, p.sex]).toEqual([uf, sex]);
                expect(p.age).toBeGreaterThanOrEqual(20 + i);
                expect(p.age).toBeLessThanOrEqual(22 + i);
            }
        }
    });

    it('reaches both ends of the age range and of the birth date window', () => {
        const ages = new Set<number>();
        for (let seed = 0; seed < 100; seed++) {
            ages.add(person({ seed, minAge: 40, maxAge: 41, referenceDate: REFERENCE }).age);
        }
        expect([...ages].sort()).toEqual([40, 41]);

        const births = Array.from(
            { length: 3000 },
            (_, seed) =>
                person({ seed, minAge: 40, maxAge: 40, referenceDate: '2025-03-01' }).birthDate,
        ).sort();
        // Em 2025-03-01, quem nasceu em 1984-03-02 tem 40 anos, e quem nasceu em 1985-03-01 também.
        expect(births[0]).toBe('1984-03-02');
        expect(births.at(-1)).toBe('1985-03-01');
    });

    it('counts ages across 29 February', () => {
        for (let seed = 0; seed < 200; seed++) {
            for (const reference of ['2024-02-29', '2025-02-28', '2025-03-01']) {
                const p = person({ seed, minAge: 30, maxAge: 31, referenceDate: reference });
                expect(ageOn(p.birthDate, reference)).toBe(p.age);
            }
        }
    });

    it('masks the documents that have a mask when formatted', () => {
        const p = person({ seed: 5, uf: 'SP', formatted: true, referenceDate: REFERENCE });
        checkPerson(p, REFERENCE);
        expect(p.cpf).toMatch(/^\d{3}\.\d{3}\.\d{3}-\d{2}$/);
        expect(p.pis).toMatch(/^\d{3}\.\d{5}\.\d{2}-\d$/);
        expect(p.cns).toMatch(/^\d{3} \d{4} \d{4} \d{4}$/);
        expect(p.cep).toMatch(/^\d{5}-\d{3}$/);
        expect(p.phone).toMatch(/^\(\d{2}\) \d{4}-\d{4}$/);
        expect(p.mobile).toMatch(/^\(\d{2}\) 9\d{4}-\d{4}$/);
        const plain = person({ seed: 5, uf: 'SP', referenceDate: REFERENCE });
        expect(plain.cpf).toBe(p.cpf.replace(/\D/g, ''));
        expect(plain.cep).toMatch(/^\d{8}$/);
        expect(plain.mobile).toMatch(/^\d{11}$/);
    });

    it('builds the PIX key from the person', () => {
        for (const formatted of [false, true]) {
            for (let seed = 0; seed < 20; seed++) {
                const o = { seed, formatted, referenceDate: REFERENCE };
                const byCpf = person({ ...o, pix: 'cpf' });
                expect(byCpf.pix).toEqual({ type: 'cpf', key: byCpf.cpf.replace(/\D/g, '') });
                const byEmail = person({ ...o, pix: 'email' });
                expect(byEmail.pix).toEqual({ type: 'email', key: byEmail.email });
                const byPhone = person({ ...o, pix: 'phone' });
                expect(byPhone.pix).toEqual({
                    type: 'phone',
                    key: `+55${byPhone.mobile.replace(/\D/g, '')}`,
                });
                const byEvp = person({ ...o, pix: 'evp' });
                expect(byEvp.pix?.type).toBe('evp');
                for (const p of [byCpf, byEmail, byPhone, byEvp]) {
                    const result = validatePix(p.pix?.key ?? '');
                    expect(result.valid).toBe(true);
                    expect(result.meta?.keyType).toBe(p.pix?.type);
                }
                expect(person(o).pix).toBeNull();
            }
        }
    });

    it('takes today (UTC) as the reference date by default', () => {
        vi.useFakeTimers();
        vi.setSystemTime(new Date('2030-06-15T23:30:00Z'));
        const p = person({ seed: 1 });
        expect(p).toEqual(person({ seed: 1, referenceDate: '2030-06-15' }));
        vi.setSystemTime(new Date('2030-06-16T00:00:00Z'));
        expect(person({ seed: 1 })).toEqual(person({ seed: 1, referenceDate: '2030-06-16' }));
    });

    it('rejects an unknown state with unknown_uf', () => {
        for (const uf of ['XX', 'ZZ', 'S P', '', '\fSP', 'S\u00a0P', '\u017fp']) {
            expect(() => person({ uf })).toThrow(ValidationException);
        }
        try {
            person({ uf: 'xx' });
        } catch (e) {
            expect(e).toBeInstanceOf(ValidationException);
            expect((e as ValidationException).reason).toBe(ReasonCode.UnknownUf);
            expect((e as ValidationException).normalized).toBe('XX');
            expect((e as ValidationException).document).toBe('fake-data');
        }
        expect(() => person({ uf: 35 as unknown as string })).toThrow(/fake-data: unknown_uf/);
    });

    it('rejects options out of range with a RangeError', () => {
        const bad: Record<string, unknown>[] = [
            { sex: 'm' },
            { sex: '' },
            { minAge: 17 },
            { minAge: 101 },
            { maxAge: 17 },
            { maxAge: 101 },
            { minAge: 18.5 },
            { maxAge: '40' },
            { minAge: 41, maxAge: 40 },
            { pix: 'cnpj' },
            { pix: 1 },
            { seed: 1.5 },
            { seed: '1' },
            { seed: Number.MAX_SAFE_INTEGER + 1 },
            { seed: -Number.MAX_SAFE_INTEGER - 1 },
            { seed: Infinity },
            { referenceDate: '2026-02-29' },
            { referenceDate: 20260101 },
        ];
        for (const options of bad) {
            expect(() => person(options as never), JSON.stringify(options)).toThrow(RangeError);
        }
        expect(() => person({ sex: 'X' as never })).toThrow(
            "fake-data: sex must be 'F' or 'M', got \"X\"",
        );
        expect(() => person({ minAge: 17 })).toThrow(
            'fake-data: ages must be integers from 18 to 100, got 17',
        );
        expect(() => person({ maxAge: 101 })).toThrow(
            'fake-data: ages must be integers from 18 to 100, got 101',
        );
        expect(() => person({ minAge: 41, maxAge: 40 })).toThrow(
            'fake-data: minAge (41) is above maxAge (40)',
        );
        expect(() => person({ pix: 'cnpj' as never })).toThrow(
            "fake-data: pix must be 'cpf', 'email', 'phone' or 'evp', got \"cnpj\"",
        );
        expect(() => person({ seed: 0.5 })).toThrow(
            'fake-data: the seed must be an integer from -9007199254740991 to 9007199254740991',
        );
        expect(() => person({ referenceDate: '2026-1-01' })).toThrow(
            'fake-data: the reference date must be a YYYY-MM-DD date from 1900 on, got "2026-1-01"',
        );
    });

    it('accepts the age bounds 18 and 100 and the largest seeds', () => {
        expect(person({ minAge: 18, maxAge: 18, referenceDate: REFERENCE }).age).toBe(18);
        expect(person({ minAge: 100, maxAge: 100, referenceDate: REFERENCE }).age).toBe(100);
        for (const seed of [Number.MAX_SAFE_INTEGER, -Number.MAX_SAFE_INTEGER]) {
            checkPerson(person({ seed, referenceDate: REFERENCE }), REFERENCE);
        }
    });
});

describe('company()', () => {
    it('gives documents that pass their validators and agree with the state', () => {
        for (const seed of SEEDS) {
            const alphanumeric = seed % 2 === 0;
            const e = company({ seed, alphanumeric, referenceDate: REFERENCE });
            const words = e.tradeName.split(' ');
            const surname = words.at(-1) as string;
            const activity = ACTIVITIES.find((a) => e.tradeName === `${a.trade} ${surname}`);
            expect(SURNAMES).toContain(surname);
            expect(activity).toBeDefined();
            expect(COMPANY_SUFFIXES.map((s) => `${surname} ${activity?.legal} ${s}`)).toContain(
                e.legalName,
            );
            expect(isValidCnpj(e.cnpj)).toBe(true);
            expect(/[A-Z]/.test(e.cnpj)).toBe(alphanumeric);
            expect(isValidIe(e.ie, e.uf)).toBe(true);
            expect(isValidCep(e.cep)).toBe(true);
            expect(cepInState(e.cep, e.uf)).toBe(true);
            expect(phoneInfo(e.phone)).toMatchObject({ type: 'landline', uf: e.uf });
            expect(e.email).toBe(`contato@${ascii(e.tradeName).replace(/ /g, '-')}.example.com`);
            expect(e.email).toMatch(/^contato@[a-z]+-[a-z]+\.example\.com$/);
            expect(e.openingDate >= '1986-12-29').toBe(true);
            expect(e.openingDate <= '2026-11-23').toBe(true);
        }
    });

    it('reaches both ends of the opening date range', () => {
        const dates = Array.from({ length: 3000 }, (_, seed) =>
            withSeed(seed, () => company({ uf: 'SP', referenceDate: REFERENCE }).openingDate),
        ).sort();
        expect(dates[0]! >= '1986-12-29').toBe(true);
        expect(dates.at(-1)! <= '2026-11-23').toBe(true);
    });

    it('keeps the state asked for, masks when formatted and draws without a seed', () => {
        for (const uf of UFS) {
            const e = company({ uf, formatted: true, referenceDate: REFERENCE });
            expect(e.uf).toBe(uf);
            expect(isValidIe(e.ie, uf)).toBe(true);
            expect(e.cnpj).toMatch(/^\d{2}\.\d{3}\.\d{3}\/\d{4}-\d{2}$/);
            expect(e.cep).toMatch(/^\d{5}-\d{3}$/);
            expect(e.phone).toMatch(/^\(\d{2}\) \d{4}-\d{4}$/);
        }
        expect(company().cnpj).toMatch(/^\d{14}$/);
    });

    it('rejects an unknown state and a bad reference date', () => {
        expect(() => company({ uf: 'XX' })).toThrow(ValidationException);
        expect(() => company({ referenceDate: '1899-12-31' })).toThrow(RangeError);
    });
});

describe('vehicle()', () => {
    it('gives a valid plate and RENAVAM and a model year around the reference year', () => {
        const years = new Set<number>();
        for (const seed of SEEDS) {
            const oldPlate = seed % 3 === 0;
            const v = vehicle({ seed, oldPlate, referenceDate: REFERENCE });
            const plate = validateLicensePlate(v.licensePlate);
            expect(plate.valid).toBe(true);
            expect(plate.meta?.pattern).toBe(oldPlate ? 'old' : 'mercosul');
            expect(isValidRenavam(v.renavam)).toBe(true);
            expect(v.modelYear).toBeGreaterThanOrEqual(2006);
            expect(v.modelYear).toBeLessThanOrEqual(2027);
            years.add(v.modelYear);
        }
        expect(Math.min(...years)).toBe(2006);
        expect(Math.max(...years)).toBe(2027);
    });

    it('masks the plate when formatted and draws without a seed', () => {
        expect(vehicle({ seed: 1, formatted: true, oldPlate: true }).licensePlate).toMatch(
            /^[A-Z]{3}-\d{4}$/,
        );
        expect(vehicle().licensePlate).toMatch(/^[A-Z]{3}\d[A-Z]\d{2}$/);
    });
});

describe('paymentCard()', () => {
    it('gives a number of the brand that passes Luhn and a future expiry', () => {
        const brands = ['visa', 'mastercard', 'amex', 'elo', 'hipercard'] as const;
        const months = new Set<string>();
        const years = new Set<string>();
        for (const seed of SEEDS) {
            const brand = brands[Math.abs(seed) % brands.length] as (typeof brands)[number];
            const c = paymentCard({ seed, brand, referenceDate: REFERENCE });
            const result = validatePaymentCard(c.number);
            expect(result.valid).toBe(true);
            expect(result.meta?.brand).toBe(brand);
            expect(c.brand).toBe(brand);
            expect(c.expiry).toMatch(/^(0[1-9]|1[0-2])\/(2[7-9]|3[0-4])$/);
            months.add(c.expiry.slice(0, 2));
            years.add(c.expiry.slice(3));
        }
        expect(months.size).toBe(12);
        expect([...years].sort()).toEqual(['27', '28', '29', '30', '31', '32', '33', '34']);
    });

    it('defaults to Visa, masks when formatted, pads the year and rejects other brands', () => {
        expect(paymentCard().brand).toBe('visa');
        expect(paymentCard({ formatted: true }).number).toMatch(/^4\d{3} \d{4} \d{4} \d{4}$/);
        expect(paymentCard({ seed: 1, referenceDate: '2099-01-01' }).expiry).toMatch(
            /^\d{2}\/0\d$/,
        );
        expect(() => paymentCard({ brand: 'diners' as never })).toThrow(RangeError);
    });
});

describe('withSeed()', () => {
    it('gives the same data for the same seed and other data for another seed', () => {
        const a = withSeed(42, () => [person(), company(), vehicle(), paymentCard()]);
        const b = withSeed(42, () => [person(), company(), vehicle(), paymentCard()]);
        const c = withSeed(43, () => [person(), company(), vehicle(), paymentCard()]);
        expect(b).toEqual(a);
        expect(c).not.toEqual(a);
    });

    it('puts Math.random back afterwards, even when the callback throws', () => {
        const original = Math.random;
        expect(withSeed(1, () => Math.random === original)).toBe(false);
        expect(Math.random).toBe(original);
        expect(() =>
            withSeed(1, () => {
                throw new Error('boom');
            }),
        ).toThrow('boom');
        expect(Math.random).toBe(original);
    });

    it('puts back a Math.random the caller installed, as PHP, Python and Java put back theirs', () => {
        const original = Math.random;
        const fixed = (): number => 0.999;
        Math.random = fixed;
        try {
            withSeed(5, () => Math.random());
            expect(Math.random).toBe(fixed);
            expect(() =>
                withSeed(5, () => {
                    throw new Error('boom');
                }),
            ).toThrow('boom');
            expect(Math.random).toBe(fixed);
        } finally {
            Math.random = original;
        }
    });

    it('lets a seeded call inside go on with the outer sequence afterwards', () => {
        const outer = withSeed(9, () => [
            paymentCard(),
            paymentCard({ seed: 3 }),
            paymentCard({ seed: 4 }),
            paymentCard(),
        ]);
        expect(outer[1]).toEqual(paymentCard({ seed: 3 }));
        expect(outer[2]).toEqual(paymentCard({ seed: 4 }));
        const plain = withSeed(9, () => [paymentCard(), paymentCard()]);
        expect([outer[0], outer[3]]).toEqual(plain);
    });

    it('turns a seed into numbers in [0, 1)', () => {
        const values = withSeed(7, () => Array.from({ length: 1000 }, () => Math.random()));
        expect(Math.min(...values)).toBeGreaterThanOrEqual(0);
        expect(Math.max(...values)).toBeLessThan(1);
        expect(new Set(values).size).toBe(1000);
    });

    it('checks the seed', () => {
        expect(() => withSeed(Number.NaN, () => 1)).toThrow(RangeError);
    });
});

describe('tables', () => {
    it('fold every accented letter of the names into ASCII', () => {
        const names = [
            ...FIRST_NAMES.F,
            ...FIRST_NAMES.M,
            ...SURNAMES,
            ...ACTIVITIES.map((a) => a.trade),
        ];
        for (const name of names) {
            const folded = [...name.toLowerCase()].map((c) => FOLD[c] ?? c).join('');
            expect(folded).toMatch(/^[a-z ]+$/);
            expect(folded).toBe(ascii(name));
        }
    });

    it('cover every state', () => {
        expect(Object.keys(CEP_RANGES).sort()).toEqual([...UFS]);
        expect(Object.keys(TITULO_UF_CODES).sort()).toEqual([...UFS]);
        expect(new Set(Object.values(TITULO_UF_CODES)).size).toBe(27);
    });
});
