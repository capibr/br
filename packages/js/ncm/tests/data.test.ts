import { describe, it, expect } from 'vitest';
import {
    ancestors,
    BY_CODE,
    fold,
    HISTORY_START,
    inPeriods,
    LEAVES,
    PERIODS,
    ROWS,
} from '../src/data.js';

describe('the embedded table', () => {
    it('reads every row in code order, with the start date or 2022-04-01', () => {
        expect(HISTORY_START).toBe('2022-04-01');
        expect(ROWS[0]).toEqual({
            code: '01',
            description: 'Animais vivos.',
            startDate: '2022-04-01',
        });
        expect(ROWS.at(-1)?.code).toBe('97069000');
        expect(BY_CODE.get('02071210')).toEqual({
            code: '02071210',
            description: 'Com miudezas',
            startDate: '2023-04-01',
        });
        expect(BY_CODE.get('38249983')?.startDate).toBe('2026-11-01');
        expect(
            ROWS.every((row, i) => i === 0 || (ROWS[i - 1] as { code: string }).code < row.code),
        ).toBe(true);
    });

    it('reads the ended periods of each code, in date order', () => {
        expect(PERIODS.get('29309051')).toEqual([
            ['2022-04-01', '2024-03-31'],
            ['2024-04-01', '2026-01-31'],
        ]);
        expect(PERIODS.get('02071200')).toEqual([['2022-04-01', '2023-03-31']]);
        expect(PERIODS.has('01012100')).toBe(false);
    });

    it('tells whether a day falls in a period, both ends included', () => {
        const periods = [
            ['2023-01-01', '2023-06-30'],
            ['2024-04-01', '2026-01-31'],
        ] as const;
        expect(inPeriods(periods, '2022-12-31')).toBe(false);
        expect(inPeriods(periods, '2023-01-01')).toBe(true);
        expect(inPeriods(periods, '2023-06-30')).toBe(true);
        expect(inPeriods(periods, '2023-07-01')).toBe(false);
        expect(inPeriods(periods, '2024-03-31')).toBe(false);
        expect(inPeriods(periods, '2024-04-01')).toBe(true);
        expect(inPeriods(periods, '2026-02-01')).toBe(false);
        expect(inPeriods([], '2024-04-01')).toBe(false);
    });

    it('finds the rows above a code, from the chapter down', () => {
        expect(ancestors('01012100').map((row) => row.code)).toEqual(['01', '0101', '01012']);
        expect(ancestors('01022911').map((row) => row.code)).toEqual([
            '01',
            '0102',
            '01022',
            '010229',
            '0102291',
        ]);
        expect(ancestors('04090000').map((row) => row.code)).toEqual(['04']);
        expect(ancestors('0101').map((row) => row.code)).toEqual(['01']);
        expect(ancestors('01')).toEqual([]);
    });

    it('keeps the text each 8-digit code is searched in, without the chapter', () => {
        expect(LEAVES).toHaveLength(10516);
        expect(LEAVES.every((leaf) => leaf.row.code.length === 8)).toBe(true);
        expect(LEAVES[0]).toEqual({
            row: BY_CODE.get('01012100'),
            text: 'cavalos, asininos e muares, vivos.\ncavalos:\nreprodutores de raca pura',
        });
        expect(LEAVES.find((leaf) => leaf.row.code === '04090000')?.text).toBe('mel natural.');
    });
});

describe('fold()', () => {
    it('lowercases ASCII letters and takes the accent off the Latin-1 letters', () => {
        expect(fold('ABCDEFGHIJKLMNOPQRSTUVWXYZ')).toBe('abcdefghijklmnopqrstuvwxyz');
        expect(fold('ÀÁÂÃÄÅàáâãäå')).toBe('aaaaaaaaaaaa');
        expect(fold('Çç')).toBe('cc');
        expect(fold('ÈÉÊËẼèéêëẽ')).toBe('eeeeeeeeee');
        expect(fold('ÌÍÎÏìíîï')).toBe('iiiiiiii');
        expect(fold('Ññ')).toBe('nn');
        expect(fold('ÒÓÔÕÖòóôõö')).toBe('oooooooooo');
        expect(fold('ÙÚÛÜùúûü')).toBe('uuuuuuuu');
        expect(fold('Ýýÿ')).toBe('yyy');
    });

    it('drops the combining marks from U+0300 to U+036F only', () => {
        expect(fold('e\u0301a\u0300o\u0303c\u0327')).toBe('eaoc');
        expect(fold('a\u0300b\u036fc')).toBe('abc');
        expect(fold('a\u02ffb\u0370c')).toBe('a\u02ffb\u0370c');
    });

    it('keeps everything else as it is', () => {
        expect(fold('abc 123 .,;:-/()')).toBe('abc 123 .,;:-/()');
        expect(fold('ßÆæØøÐÞ×÷µ°ºª³ΩΣЖ')).toBe('ßÆæØøÐÞ×÷µ°ºª³ΩΣЖ');
        expect(fold('𝐀\u00a0\t')).toBe('𝐀\u00a0\t');
        expect(fold('')).toBe('');
    });
});
