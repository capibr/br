import { describe, it, expect } from 'vitest';
import { chapter, find, format, isValid, isValidOn, search } from '../src/ncm.js';

const TRIMMED = [' ', '\t', '\n', '\r', '\0', '\v'];

describe('reading a code', () => {
    it('takes off the characters of PHP trim() at either end', () => {
        for (const edge of TRIMMED) {
            const label = JSON.stringify(edge);
            expect(isValid(`${edge}01012100`), label).toBe(true);
            expect(isValid(`0101.21.00${edge}`), label).toBe(true);
            expect(isValid(`${edge}${edge}0101.21.00${edge}${edge}`), label).toBe(true);
            expect(isValid(`0101${edge}2100`), label).toBe(false);
        }
    });

    it('keeps other characters at the ends', () => {
        for (const edge of ['\f', '\u00a0', '\u2003', '\ufeff', '-', '.', 'x']) {
            const label = JSON.stringify(edge);
            expect(isValid(`${edge}01012100`), label).toBe(false);
            expect(isValid(`01012100${edge}`), label).toBe(false);
        }
    });

    it('takes digits only or the dotted mask of the table', () => {
        expect(format('01')).toBe('01');
        expect(format('0101')).toBe('0101');
        expect(format('01012')).toBe('0101.2');
        expect(format('0101.2')).toBe('0101.2');
        expect(format('010121')).toBe('0101.21');
        expect(format('0101.21')).toBe('0101.21');
        expect(format('0101211')).toBe('0101.21.1');
        expect(format('0101.21.1')).toBe('0101.21.1');
        expect(format('01012100')).toBe('0101.21.00');
        expect(format('0101.21.00')).toBe('0101.21.00');
        for (const bad of [
            '0',
            '010',
            '010121000',
            '0101.',
            '01.01',
            '0101.21.',
            '01012.100',
            '0.101',
        ]) {
            expect(format(bad), bad).toBeNull();
        }
        expect(format('٠١٠١٢١٠٠')).toBeNull();
        expect(format('０１０１２１００')).toBeNull();
    });

    it('answers no for a value that is not a string', () => {
        for (const value of [null, undefined, 1012100, ['01012100'], {}]) {
            const code = value as unknown as string;
            expect(isValid(code)).toBe(false);
            expect(find(code)).toBeNull();
            expect(format(code)).toBeNull();
            expect(chapter(code)).toBeNull();
            expect(isValidOn(code, '2024-01-01')).toBe(false);
        }
    });
});

describe('isValid()', () => {
    it('accepts an 8-digit code of the table only', () => {
        expect(isValid('01012100')).toBe(true);
        expect(isValid('97069000')).toBe(true);
        expect(isValid('01012101')).toBe(false);
        expect(isValid('02071200')).toBe(false);
        for (const level of ['01', '0101', '01012', '010229', '0102291']) {
            expect(find(level), level).not.toBeNull();
            expect(isValid(level), level).toBe(false);
        }
    });
});

describe('find()', () => {
    it('answers the item with its start date and the items above it', () => {
        expect(find('0207.12.10')).toEqual({
            code: '02071210',
            formatted: '0207.12.10',
            description: 'Com miudezas',
            startDate: '2023-04-01',
            hierarchy: [
                { code: '02', formatted: '02', description: expect.any(String) as string },
                { code: '0207', formatted: '0207', description: expect.any(String) as string },
                {
                    code: '02071',
                    formatted: '0207.1',
                    description: 'De aves da espécie Gallus domesticus:',
                },
                {
                    code: '020712',
                    formatted: '0207.12',
                    description: 'Não cortadas em pedaços, congeladas',
                },
            ],
        });
        expect(find('01')).toEqual({
            code: '01',
            formatted: '01',
            description: 'Animais vivos.',
            startDate: '2022-04-01',
            hierarchy: [],
        });
    });

    it('gives a new object each time', () => {
        const first = find('01012100') as { hierarchy: unknown[] };
        first.hierarchy.length = 0;
        expect(find('01012100')?.hierarchy).toHaveLength(3);
        expect(find('01012100')).not.toBe(find('01012100'));
    });
});

describe('chapter()', () => {
    it('answers the chapter of a well-formed code, whether or not the code exists', () => {
        expect(chapter('0101.21.99')).toEqual({
            code: '01',
            formatted: '01',
            description: 'Animais vivos.',
        });
        expect(chapter('97')?.code).toBe('97');
        expect(chapter('7701.00.00')).toBeNull();
        expect(chapter('9999')).toBeNull();
        expect(chapter('0')).toBeNull();
        expect(chapter('')).toBeNull();
    });
});

describe('search()', () => {
    it('matches every word against the code and the items above it, in code order', () => {
        expect(search('cavalos').map((r) => r.code)).toEqual([
            '01012100',
            '01012900',
            '01013000',
            '01019000',
        ]);
        expect(search('cavalos raca pura').map((r) => r.code)).toEqual(['01012100']);
        expect(search('cavalos', 2).map((r) => r.code)).toEqual(['01012100', '01012900']);
        expect(search('cavalos', 1)).toEqual([find('01012100')]);
    });

    it('splits words on each ASCII whitespace character', () => {
        for (const space of ['\t', '\n', '\v', '\f', '\r', ' ', '  ']) {
            const text = `cavalos${space}pura`;
            expect(
                search(text).map((r) => r.code),
                JSON.stringify(space),
            ).toEqual(['01012100']);
        }
        expect(search('cavalos\u00a0pura')).toEqual([]);
    });

    it('ignores case and accents', () => {
        const coffee = search('cafe torrado', 50).map((r) => r.code);
        expect(coffee).toHaveLength(12);
        expect(search('CAFÉ TORRADO', 50).map((r) => r.code)).toEqual(coffee);
        expect(search('cafe\u0301 torrado', 50).map((r) => r.code)).toEqual(coffee);
    });

    it('leaves the chapter out of the searched text', () => {
        expect(search('floricultura')).toEqual([]);
    });

    it('returns 20 codes by default and stops at the limit', () => {
        expect(search('outros')).toHaveLength(20);
        expect(search('outros', 21)).toHaveLength(21);
        expect(search('reprodutores raca pura', 50)).toHaveLength(9);
        expect(search('reprodutores raca pura', 9)).toHaveLength(9);
    });

    it('answers [] for a text with no words or no match', () => {
        for (const text of ['', ' ', ' \t\n', '\u0301', 'zzzz', 'cavalos zzzz']) {
            expect(search(text), JSON.stringify(text)).toEqual([]);
        }
        expect(search(null as unknown as string)).toEqual([]);
        expect(search(42 as unknown as string)).toEqual([]);
    });

    it('rejects a limit that is not a positive integer', () => {
        for (const limit of [0, -1, 1.5, Number.NaN, Number.POSITIVE_INFINITY]) {
            expect(() => search('cavalos', limit), String(limit)).toThrow(
                new RangeError(`The limit must be a positive integer, got ${String(limit)}.`),
            );
        }
    });
});

describe('isValidOn()', () => {
    it('reads the current table from the start date of each code', () => {
        expect(isValidOn('02071210', '2023-03-31')).toBe(false);
        expect(isValidOn('02071210', '2023-04-01')).toBe(true);
        expect(isValidOn('01012100', '2022-04-01')).toBe(true);
        expect(isValidOn('01012100', '9999-12-31')).toBe(true);
    });

    it('reads the ended periods, both ends included', () => {
        expect(isValidOn('02071200', '2022-04-01')).toBe(true);
        expect(isValidOn('02071200', '2023-03-31')).toBe(true);
        expect(isValidOn('02071200', '2023-04-01')).toBe(false);
        expect(isValidOn('0207.12.00', '2022-12-31')).toBe(true);
    });

    it('answers false for a code that is not an 8-digit code', () => {
        expect(isValidOn('0101', '2024-01-01')).toBe(false);
        expect(isValidOn('01', '2024-01-01')).toBe(false);
        expect(isValidOn('0101.21', '2024-01-01')).toBe(false);
        expect(isValidOn('', '2024-01-01')).toBe(false);
    });

    it('takes a Date with its local year, month and day', () => {
        expect(isValidOn('02071210', new Date(2023, 3, 1))).toBe(true);
        expect(isValidOn('02071210', new Date(2023, 2, 31, 23, 59))).toBe(false);
        expect(isValidOn('02071200', new Date(2023, 2, 31, 23, 59))).toBe(true);
        expect(isValidOn('02071210', new Date(2023, 9, 5))).toBe(true);
    });

    it('rejects a date before 2022-04-01', () => {
        expect(() => isValidOn('01012100', '2022-03-31')).toThrow(
            new RangeError('The history starts on 2022-04-01, got 2022-03-31.'),
        );
        expect(() => isValidOn('01012100', new Date(999, 0, 1))).toThrow(
            new RangeError('The history starts on 2022-04-01, got 0999-01-01.'),
        );
    });

    it('rejects a string that is not a calendar date as yyyy-mm-dd', () => {
        expect(() => isValidOn('01012100', '2024-1-01')).toThrow(
            new RangeError('Expected a date as yyyy-mm-dd, got "2024-1-01".'),
        );
        for (const text of ['2023-02-29', '2024-04-31', '2024-13-01', '2024-00-10', '2024-01-00']) {
            expect(() => isValidOn('01012100', text), text).toThrow(
                new RangeError(`${text} is not a calendar date.`),
            );
        }
        for (const text of ['2024-02-29', '2024-04-30', '2024-12-31', '2024-01-01']) {
            expect(isValidOn('01012100', text), text).toBe(true);
        }
    });

    it('rejects an invalid Date, a Date past 9999 and a value of another type', () => {
        expect(() => isValidOn('01012100', new Date(Number.NaN))).toThrow(
            new RangeError('Invalid Date.'),
        );
        expect(() => isValidOn('01012100', new Date(10000, 0, 1))).toThrow(
            new RangeError('Expected a date as yyyy-mm-dd, got "10000-01-01".'),
        );
        for (const value of [null, undefined, 20240101, {}]) {
            expect(() => isValidOn('01012100', value as unknown as string)).toThrow(
                new TypeError('Expected a yyyy-mm-dd string or a Date.'),
            );
        }
    });

    it('checks the date before the code', () => {
        expect(() => isValidOn('abc', '2021-01-01')).toThrow(RangeError);
    });
});
