import { describe, it, expect } from 'vitest';
import { all, byUf, info, isValid } from '../src/ddd.js';

describe('info()', () => {
    it('answers the state, the states reached and the cities of a code', () => {
        expect(info('61')).toEqual({
            ddd: '61',
            uf: 'DF',
            ufs: ['DF', 'GO'],
            cities: ['Brasília', 'Luziânia', 'Valparaíso de Goiás'],
        });
        expect(info('11')?.cities[0]).toBe('São Paulo');
    });

    it('takes a number', () => {
        expect(info(11)?.ddd).toBe('11');
        expect(info(99)?.uf).toBe('MA');
        expect(info(11.5)).toBeNull();
        expect(info(0)).toBeNull();
        expect(info(111)).toBeNull();
    });

    it('drops ASCII whitespace and parentheses, and one leading 0', () => {
        for (const sep of ['\t', '\n', '\v', '\f', '\r', ' ', '(', ')']) {
            expect(info(`1${sep}1`)?.ddd, JSON.stringify(sep)).toBe('11');
        }
        expect(info('011')?.ddd).toBe('11');
        expect(info('(011)')?.ddd).toBe('11');
        expect(info('0011')).toBeNull();
        expect(info('110')).toBeNull();
        expect(info('1100')).toBeNull();
        expect(info('x11')).toBeNull();
        expect(info('11x')).toBeNull();
        expect(info('1-1')).toBeNull();
        expect(info('\u00a011')).toBeNull();
    });

    it('rejects codes that are not in force', () => {
        for (const code of ['10', '20', '23', '30', '52', '56', '90', '00']) {
            expect(info(code), code).toBeNull();
        }
    });

    it('rejects a value that is neither a string nor a number', () => {
        expect(info(null as unknown as string)).toBeNull();
        expect(info(undefined as unknown as string)).toBeNull();
        expect(info({} as unknown as string)).toBeNull();
        expect(info(['11'] as unknown as string)).toBeNull();
    });

    it('gives a copy: changing it does not change the table', () => {
        const first = info('11') as { ufs: string[]; cities: string[] };
        first.ufs.push('XX');
        first.cities.length = 0;
        expect(info('11')?.ufs).toEqual(['SP']);
        expect(info('11')?.cities).toHaveLength(5);
    });
});

describe('isValid()', () => {
    it('is true for a code in force only', () => {
        expect(isValid('11')).toBe(true);
        expect(isValid(' (85) ')).toBe(true);
        expect(isValid('52')).toBe(false);
        expect(isValid('')).toBe(false);
    });
});

describe('byUf()', () => {
    it('lists the codes of a state in ascending order', () => {
        expect(byUf('SP')).toEqual(['11', '12', '13', '14', '15', '16', '17', '18', '19']);
        expect(byUf('RS')).toEqual(['51', '53', '54', '55']);
        expect(byUf('DF')).toEqual(['61']);
    });

    it('includes a code that reaches the state from another one', () => {
        expect(byUf('GO')).toEqual(['61', '62', '64']);
    });

    it('takes any case and trims the PHP trim() set from the ends', () => {
        expect(byUf('rj')).toEqual(['21', '22', '24']);
        for (const sep of ['\t', '\n', '\v', '\0', '\r', ' ']) {
            expect(byUf(`${sep}es${sep}`), JSON.stringify(sep)).toEqual(['27', '28']);
        }
    });

    it('keeps inner whitespace and the form feed, so the value names no state', () => {
        for (const sep of ['\t', '\n', '\v', '\f', '\r', ' ']) {
            expect(byUf(`e${sep}s`), JSON.stringify(sep)).toEqual([]);
        }
        expect(byUf('\fes')).toEqual([]);
    });

    it('gives [] for a value that names no state', () => {
        expect(byUf('XX')).toEqual([]);
        expect(byUf('')).toEqual([]);
        expect(byUf('S\u00a0P')).toEqual([]);
        expect(byUf('\u017fp')).toEqual([]);
        expect(byUf(null as unknown as string)).toEqual([]);
        expect(byUf(35 as unknown as string)).toEqual([]);
    });
});

describe('all()', () => {
    it('lists the 67 codes in ascending order, each with its state first in ufs', () => {
        const codes = all();
        expect(codes).toHaveLength(67);
        expect(codes.map((c) => c.ddd)).toEqual([...codes.map((c) => c.ddd)].sort());
        for (const c of codes) {
            expect(c.ufs[0]).toBe(c.uf);
            expect(c.cities.length).toBeGreaterThan(0);
        }
    });

    it('gives copies', () => {
        const codes = all() as { cities: string[] }[];
        (codes[0] as { cities: string[] }).cities.length = 0;
        expect(all()[0]?.cities).toHaveLength(5);
    });
});
