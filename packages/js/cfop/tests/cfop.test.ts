import { afterEach, describe, it, expect, vi } from 'vitest';
import { all, find, format, inForce, isValid, search } from '../src/cfop.js';
import type { CfopInfo } from '../src/types.js';

const SPACES = ['\t', '\n', '\v', '\f', '\r', ' '];

const TITLE_5102 =
    'Venda de mercadoria adquirida ou recebida de terceiros, ou qualquer venda de mercadoria efetuada pelo MEI com exceção das saídas classificadas nos códigos 5.501, 5.502, 5.504 e 5.505.';

describe('find()', () => {
    it('answers the entry of a code, with every field of the table', () => {
        expect(find('5102')).toEqual({
            code: '5102',
            formatted: '5.102',
            title: TITLE_5102,
            description: expect.stringMatching(/^Classificam-se neste código as vendas/) as string,
            startDate: '2006-01-01',
            endDate: null,
            direction: 'exit',
            scope: 'state',
            allowedInNfe: true,
            communication: false,
            transport: false,
            goodsReturn: false,
            shipmentReturn: false,
            annulment: false,
            shipment: false,
            fuel: false,
            fuelIndicator: 0,
            ibsCbsOnlyTaxpayer: false,
        });
    });

    it('reads the direction and the scope from the first digit', () => {
        const cases: [string, string, string][] = [
            ['1101', 'entry', 'state'],
            ['2102', 'entry', 'interstate'],
            ['3101', 'entry', 'foreign'],
            ['5101', 'exit', 'state'],
            ['6101', 'exit', 'interstate'],
            ['7101', 'exit', 'foreign'],
        ];
        for (const [code, direction, scope] of cases) {
            expect(find(code)?.direction, code).toBe(direction);
            expect(find(code)?.scope, code).toBe(scope);
        }
    });

    it('takes a dot after the first digit and ASCII whitespace around', () => {
        expect(find('5.102')?.code).toBe('5102');
        expect(find('7.949')?.code).toBe('7949');
        for (const space of SPACES) {
            expect(find(`${space}6.108${space}`)?.code, JSON.stringify(space)).toBe('6108');
        }
        expect(find('  \t5102\r\n ')?.code).toBe('5102');
        expect(find('3949')?.code).toBe('3949');
        expect(find('2949')?.code).toBe('2949');
    });

    it('takes an integer', () => {
        expect(find(5102)?.code).toBe('5102');
        expect(find(1101)?.title).toBe('Compra para industrialização ou produção rural.');
        expect(find(5102.5)).toBeNull();
        expect(find(Number.NaN)).toBeNull();
        expect(find(Number.POSITIVE_INFINITY)).toBeNull();
        expect(find(-5102)).toBeNull();
        expect(find(0)).toBeNull();
    });

    it('answers null for a value without the shape of a CFOP', () => {
        for (const value of [
            '',
            ' ',
            '4102',
            '8102',
            '0102',
            '9102',
            '510',
            '51022',
            '5.1023',
            '5..102',
            '5,102',
            '5 102',
            '5-102',
            '.5102',
            '5102.',
            'x5102',
            '5102x',
            '+5102',
            '\u00a05102',
            '5102\u00a0',
            '５１０２',
            '٥١٠٢',
        ]) {
            expect(find(value), JSON.stringify(value)).toBeNull();
        }
    });

    it('answers null for a code that is not in the table', () => {
        expect(find('5100')).toBeNull();
        expect(find(1000)).toBeNull();
    });

    it('answers null for a value that is neither a string nor a number', () => {
        for (const value of [null, undefined, {}, ['5102'], true, 5102n]) {
            expect(find(value as unknown as string)).toBeNull();
        }
    });

    it('gives a copy: changing it does not change the table', () => {
        const entry = find('5102') as { title: string };
        entry.title = 'x';
        expect(find('5102')?.title).toBe(TITLE_5102);
    });
});

describe('inForce()', () => {
    const window = { startDate: '2020-02-01', endDate: '2020-12-31' };

    it('holds from the start date to the end date, both included', () => {
        expect(inForce(window, '2020-01-31')).toBe(false);
        expect(inForce(window, '2020-02-01')).toBe(true);
        expect(inForce(window, '2020-12-31')).toBe(true);
        expect(inForce(window, '2021-01-01')).toBe(false);
    });

    it('holds from the start date on when there is no end date', () => {
        const open = { startDate: '2020-02-01', endDate: null };
        expect(inForce(open, '2020-01-31')).toBe(false);
        expect(inForce(open, '2020-02-01')).toBe(true);
        expect(inForce(open, '9999-12-31')).toBe(true);
    });
});

describe('isValid()', () => {
    afterEach(() => {
        vi.useRealTimers();
    });

    it('is true for a code of the table in force on the date', () => {
        expect(isValid('5102', '2026-12-24')).toBe(true);
        expect(isValid(5102, new Date(2026, 11, 24))).toBe(true);
        expect(isValid('5.102', '2006-01-01')).toBe(true);
        expect(isValid('5102', '2005-12-31')).toBe(false);
        expect(isValid('5452', '2019-11-30')).toBe(false);
        expect(isValid('5452', '2019-12-01')).toBe(true);
    });

    it('is false for a code that is not in the table', () => {
        expect(isValid('5100', '2026-12-24')).toBe(false);
        expect(isValid('4102', '2026-12-24')).toBe(false);
        expect(isValid(null as unknown as string, '2026-12-24')).toBe(false);
    });

    it('uses today, in the local time zone, when the date is left out', () => {
        vi.useFakeTimers();
        vi.setSystemTime(new Date(2019, 10, 30, 23, 59));
        expect(isValid('5452')).toBe(false);
        expect(isValid('5102')).toBe(true);
        vi.setSystemTime(new Date(2019, 11, 1, 0, 1));
        expect(isValid('5452')).toBe(true);
    });

    it('throws for a bad date, even when the code is not in the table', () => {
        expect(() => isValid('5102', '2026-02-30')).toThrow(RangeError);
        expect(() => isValid('5100', '2026-02-30')).toThrow(RangeError);
        expect(() => isValid('5100', 20261224 as unknown as string)).toThrow(TypeError);
    });
});

describe('format()', () => {
    it('puts a dot after the first digit', () => {
        expect(format('5102')).toBe('5.102');
        expect(format(5102)).toBe('5.102');
        expect(format('5.102')).toBe('5.102');
        expect(format(' 7949\n')).toBe('7.949');
    });

    it('goes by the shape only, in the table or not', () => {
        expect(format('5100')).toBe('5.100');
        expect(format('4102')).toBeNull();
        expect(format('51023')).toBeNull();
        expect(format('')).toBeNull();
        expect(format(5102.5)).toBeNull();
        expect(format(null as unknown as string)).toBeNull();
    });
});

describe('search()', () => {
    const codes = (entries: CfopInfo[]): string[] => entries.map((entry) => entry.code);

    it('keeps the entries whose title or description holds every term', () => {
        expect(codes(search('combustiveis armazenagem'))).toEqual([
            '1663',
            '1664',
            '2663',
            '2664',
            '5663',
            '5664',
            '5665',
            '5666',
            '6663',
            '6664',
            '6665',
            '6666',
        ]);
    });

    it('ignores accents, case and the ASCII whitespace between terms', () => {
        const expected = codes(search('anulacao transporte'));
        expect(expected).toHaveLength(6);
        for (const space of SPACES) {
            expect(codes(search(`${space}ANULAÇÃO${space}${space}Transporte${space}`))).toEqual(
                expected,
            );
        }
        expect(codes(search('ANULAC\u0327A\u0303O transporte'))).toEqual(expected);
    });

    it('reads the description too', () => {
        expect(codes(search('Classificam-se')).length).toBeGreaterThan(500);
        expect(codes(search('comodato'))).toContain('5908');
    });

    it('gives nothing for a search without terms or without a match', () => {
        expect(search('')).toEqual([]);
        expect(search(' \t\n')).toEqual([]);
        expect(search('xyzzy')).toEqual([]);
        expect(search('5102')).toEqual([]);
        expect(search(null as unknown as string)).toEqual([]);
    });

    it('gives copies: changing them does not change the table', () => {
        const [first] = search('comodato') as [{ title: string }];
        first.title = 'x';
        expect(search('comodato')[0]?.title).not.toBe('x');
    });
});

describe('all()', () => {
    it('lists every entry in ascending order of code', () => {
        const entries = all();
        expect(entries).toHaveLength(619);
        expect(entries[0]?.code).toBe('1101');
        expect(entries.at(-1)?.code).toBe('7949');
        const sorted = codes(entries).slice().sort();
        expect(codes(entries)).toEqual(sorted);
    });

    it('gives copies: changing them does not change the table', () => {
        const [first] = all() as [{ title: string }];
        first.title = 'x';
        expect(all()[0]?.title).toBe('Compra para industrialização ou produção rural.');
    });

    function codes(entries: CfopInfo[]): string[] {
        return entries.map((entry) => entry.code);
    }
});
