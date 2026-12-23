import { Faker, SimpleFaker, base, faker as defaultFaker } from '@faker-js/faker';
import { isValid as isValidCpf } from '@capibr/cpf';
import { generate as generateCpf } from '@capibr/cpf';
import { InvalidStateRuleException, isValid as isValidIe, StateEnum } from '@capibr/ie';
import { afterEach, describe, it, expect } from 'vitest';
import { capibr, withFaker, type CapibrFaker, type FakerLike } from '../src/index.js';

const ORIGINAL_RANDOM = Math.random;
const UFS = Object.keys(StateEnum);

afterEach(() => {
    Math.random = ORIGINAL_RANDOM;
});

/** Um faker substituto em que todo sorteio dá `value`. */
function constant(value: number): FakerLike {
    return {
        number: { float: () => value } as unknown as FakerLike['number'],
        defaultRefDate: () => new Date(Date.UTC(2026, 11, 23)),
    };
}

/**
 * Um faker substituto cujo primeiro sorteio é `first` e cujos sorteios seguintes vêm de um
 * faker com semente (um sorteio constante para sempre deixaria em laço os geradores que
 * sorteiam de novo).
 */
function firstThen(first: number): FakerLike {
    const rest = new Faker({ locale: base });
    rest.seed(1);
    let used = false;
    return {
        number: {
            float: () => {
                if (used) {
                    return rest.number.float();
                }
                used = true;
                return first;
            },
        } as unknown as FakerLike['number'],
        defaultRefDate: () => rest.defaultRefDate(),
    };
}

/** Uma sequência de chamadas de todos os tipos, para comparar duas execuções. */
function run(br: CapibrFaker): unknown[] {
    return [
        br.cpf(),
        br.cnpj({ alphanumeric: true }),
        br.ie(),
        br.placa(),
        br.telefone(),
        br.contaBancaria(),
        br.pessoa(),
        br.empresa(),
        br.veiculo(),
        br.chaveNfe(),
    ];
}

describe('withFaker', () => {
    it('draws Math.random from faker.number.float while fn runs', () => {
        const faker = new Faker({ locale: base });
        faker.seed(42);
        const expected = [faker.number.float(), faker.number.float(), faker.number.float()];
        faker.seed(42);
        const drawn = withFaker(faker, () => [Math.random(), Math.random(), Math.random()]);
        expect(drawn).toEqual(expected);
    });

    it('returns what fn returns and puts the previous Math.random back', () => {
        const previous = () => 0.5;
        Math.random = previous;
        expect(withFaker(constant(0), () => 'done')).toBe('done');
        expect(Math.random).toBe(previous);
    });

    it('puts the previous Math.random back when fn throws', () => {
        const previous = () => 0.5;
        Math.random = previous;
        expect(() =>
            withFaker(constant(0), () => {
                throw new Error('boom');
            }),
        ).toThrow('boom');
        expect(Math.random).toBe(previous);
    });

    it('nests: the inner faker draws inside, the outer one again after it', () => {
        const outer = constant(0.25);
        const inner = constant(0.75);
        const drawn = withFaker(outer, () => [
            Math.random(),
            withFaker(inner, () => Math.random()),
            Math.random(),
        ]);
        expect(drawn).toEqual([0.25, 0.75, 0.25]);
        expect(Math.random).toBe(ORIGINAL_RANDOM);
    });

    it('seeds the generate() of any Capibr package', () => {
        const faker = new Faker({ locale: base });
        faker.seed(7);
        const first = withFaker(faker, () => generateCpf(true));
        faker.seed(7);
        expect(withFaker(faker, () => generateCpf(true))).toBe(first);
        expect(isValidCpf(first)).toBe(true);
    });
});

describe('capibr', () => {
    it('gives the same values after the same seed, and others after another seed', () => {
        const faker = new Faker({ locale: base });
        const br = capibr(faker);
        faker.seed(123);
        const first = run(br);
        faker.seed(123);
        expect(run(br)).toEqual(first);
        faker.seed(124);
        expect(run(br)).not.toEqual(first);
    });

    it('draws from its own instance only', () => {
        const a = new Faker({ locale: base });
        const b = new Faker({ locale: base });
        a.seed(5);
        const fromA = capibr(a).cpf();
        a.seed(5);
        b.seed(99);
        capibr(b).cpf();
        expect(capibr(a).cpf()).toBe(fromA);
    });

    it('leaves Math.random as it was, and never reads it', () => {
        const throwing = (): number => {
            throw new Error('Math.random was read');
        };
        // O Faker dá a semente de uma instância nova a partir de Math.random: crie-a primeiro.
        const br = capibr(new Faker({ locale: base }));
        Math.random = throwing;
        expect(isValidCpf(br.cpf())).toBe(true);
        expect(br.pessoa().cpf).toHaveLength(11);
        expect(Math.random).toBe(throwing);
    });

    it('works with a SimpleFaker and with the default faker instance', () => {
        const simple = new SimpleFaker();
        simple.seed(1);
        const value = capibr(simple).cnh();
        simple.seed(1);
        expect(capibr(simple).cnh()).toBe(value);
        defaultFaker.seed(1);
        const fromDefault = capibr(defaultFaker).cnh();
        defaultFaker.seed(1);
        expect(capibr(defaultFaker).cnh()).toBe(fromDefault);
    });

    it('can be a field of a Faker subclass', () => {
        class BrFaker extends Faker {
            readonly br = capibr(this);
        }
        const faker = new BrFaker({ locale: base });
        faker.seed(3);
        const value = faker.br.cpf({ formatted: true });
        faker.seed(3);
        expect(faker.br.cpf({ formatted: true })).toBe(value);
        expect(value).toMatch(/^\d{3}\.\d{3}\.\d{3}-\d{2}$/);
    });

    it('draws the state of ie() among the 27, the first and the last included', () => {
        expect(isValidIe(capibr(firstThen(0)).ie(), UFS[0] as string)).toBe(true);
        expect(isValidIe(capibr(firstThen(0.999999)).ie(), UFS[26] as string)).toBe(true);
        expect(UFS).toHaveLength(27);
    });

    it('passes the state given to ie() through, and rejects one that is not a UF', () => {
        const br = capibr(new Faker({ locale: base }));
        expect(isValidIe(br.ie({ uf: 'rs' }), 'RS')).toBe(true);
        expect(isValidIe(br.ie({ uf: 51 }), 'MT')).toBe(true);
        expect(() => br.ie({ uf: 'XX' })).toThrow(InvalidStateRuleException);
    });

    it('draws the bank of contaBancaria() among the supported ones, the last included', () => {
        expect(capibr(firstThen(0)).contaBancaria().bank).toBe('001');
        expect(capibr(firstThen(0.999999)).contaBancaria().bank).toBe('341');
    });

    it('writes the bank given to contaBancaria() as its three-digit code', () => {
        const br = capibr(new Faker({ locale: base }));
        expect(br.contaBancaria({ bank: 1 }).bank).toBe('001');
        expect(br.contaBancaria({ bank: ' 237 ' }).bank).toBe('237');
        expect(() => br.contaBancaria({ bank: '999' })).toThrow(RangeError);
    });

    it("counts ages and dates from faker's reference date unless one is given", () => {
        const faker = new Faker({ locale: base });
        const br = capibr(faker);
        faker.setDefaultRefDate('2000-06-15T12:00:00Z');
        for (let seed = 0; seed < 50; seed++) {
            faker.seed(seed);
            const p = br.pessoa({ minAge: 20, maxAge: 20 });
            expect(p.age).toBe(20);
            expect(['1979', '1980']).toContain(p.birthDate.slice(0, 4));
            expect(br.empresa().openingDate < '2000-06-15').toBe(true);
            expect(br.veiculo().modelYear).toBeLessThanOrEqual(2001);
        }
        expect(br.pessoa({ minAge: 20, maxAge: 20, referenceDate: '2026-12-23' }).age).toBe(20);
        expect(
            br.pessoa({ minAge: 20, maxAge: 20, referenceDate: '2026-12-23' }).birthDate,
        ).toMatch(/^200[56]-/);
    });

    it('reads the reference date as a UTC day', () => {
        const faker = new Faker({ locale: base });
        faker.setDefaultRefDate('2010-01-01T23:30:00-03:00');
        // 2010-01-02 em UTC: o ano do modelo de um veículo é no máximo o ano seguinte.
        faker.seed(0);
        const years = Array.from({ length: 200 }, () => capibr(faker).veiculo().modelYear);
        expect(Math.max(...years)).toBe(2011);
        expect(Math.min(...years)).toBe(1990);
    });
});
