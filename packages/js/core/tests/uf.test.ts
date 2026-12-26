import { describe, it, expect } from 'vitest';
import { normalizeUf, UFS } from '../src/support/uf.js';

describe('UFS', () => {
    it('lists the 26 states and the Federal District in alphabetical order', () => {
        expect(UFS).toHaveLength(27);
        expect([...UFS].sort()).toEqual(UFS);
        expect(UFS[0]).toBe('AC');
        expect(UFS[26]).toBe('TO');
        expect(UFS).toContain('DF');
    });
});

describe(normalizeUf.name, () => {
    it.each(UFS.map((uf) => [uf]))('accepts %s', (uf) => {
        expect(normalizeUf(uf)).toBe(uf);
        expect(normalizeUf(uf.toLowerCase())).toBe(uf);
    });

    it.each([
        [' Sp ', 'SP'],
        ['\t df\n', 'DF'],
        ['\0mt\0', 'MT'],
        ['\vRJ\r', 'RJ'],
        ['  \t\n\r\0\vba\v\0\r\n\t  ', 'BA'],
        ['sP', 'SP'],
    ])('trims the PHP trim() set and uppercases ASCII letters: %j', (value, uf) => {
        expect(normalizeUf(value)).toBe(uf);
    });

    it.each([
        '',
        ' ',
        ' \t\n\r\0\v',
        '\fSP',
        'SP\f',
        'S P',
        'S\u00a0P',
        '\u00a0SP',
        'SP\u2003',
        '\ufeffSP',
        '\uff33\uff30',
        '\u017fp',
        'XX',
        'S',
        'SPP',
        'SP1',
        'São Paulo',
        'constructor',
        '__proto__',
    ])('rejects %j', (value) => {
        expect(normalizeUf(value)).toBeNull();
    });
});
