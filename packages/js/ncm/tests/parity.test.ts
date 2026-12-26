import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { describe, it, expect } from 'vitest';
import { LEAVES, PERIODS, ROWS } from '../src/data.js';
import {
    chapter,
    find,
    format,
    isValid,
    isValidOn,
    search,
    type NcmInfo,
    type NcmItem,
} from '../src/index.js';

interface SpecFile {
    document: string;
    counts: { items: number; codes: number; chapters: number; endedPeriods: number };
    cases: { input: string; valid: boolean; find?: NcmInfo }[];
    format: { input: string; formatted: string | null }[];
    chapter: { input: string; chapter: NcmItem | null }[];
    search: { text: string; limit?: number; codes: string[] }[];
    searchLimitErrors: number[];
    isValidOn: { input: string; date: string; valid: boolean }[];
    dateErrors: string[];
}

/**
 * Sobe a partir de `start` até o `spec/<file>` mais próximo. Um caminho relativo fixo quebra
 * quando os testes rodam de uma cópia do pacote, como a sandbox do Stryker em `.stryker-tmp/`.
 */
function findSpec(start: string, file: string): string {
    let dir = start;
    for (;;) {
        const candidate = join(dir, 'spec', file);
        if (existsSync(candidate)) {
            return candidate;
        }
        const parent = dirname(dir);
        if (parent === dir) {
            throw new Error(`spec/${file} not found above ${start}`);
        }
        dir = parent;
    }
}

const here = dirname(fileURLToPath(import.meta.url));
const spec = JSON.parse(readFileSync(findSpec(here, 'ncm.json'), 'utf-8')) as SpecFile;

describe('Parity: spec/ncm.json, same answers in every language', () => {
    it('is the NCM spec, with the counts of the embedded data', () => {
        expect(spec.document).toBe('ncm');
        expect(ROWS).toHaveLength(spec.counts.items);
        expect(LEAVES).toHaveLength(spec.counts.codes);
        expect(ROWS.filter((row) => row.code.length === 2)).toHaveLength(spec.counts.chapters);
        const ended = [...PERIODS.values()].reduce((sum, list) => sum + list.length, 0);
        expect(ended).toBe(spec.counts.endedPeriods);
    });

    for (const [i, c] of spec.cases.entries()) {
        it(`case ${i} reads ${JSON.stringify(c.input)}`, () => {
            expect(isValid(c.input)).toBe(c.valid);
            expect(find(c.input)).toEqual(c.find ?? null);
        });
    }

    for (const [i, c] of spec.format.entries()) {
        it(`format case ${i} reads ${JSON.stringify(c.input)}`, () => {
            expect(format(c.input)).toBe(c.formatted);
        });
    }

    for (const [i, c] of spec.chapter.entries()) {
        it(`chapter case ${i} reads ${JSON.stringify(c.input)}`, () => {
            expect(chapter(c.input)).toEqual(c.chapter);
        });
    }

    for (const [i, c] of spec.search.entries()) {
        it(`search case ${i} looks for ${JSON.stringify(c.text)}`, () => {
            const found = c.limit === undefined ? search(c.text) : search(c.text, c.limit);
            expect(found.map((entry) => entry.code)).toEqual(c.codes);
        });
    }

    it('rejects the limits of searchLimitErrors', () => {
        for (const limit of spec.searchLimitErrors) {
            expect(() => search('cavalos', limit), String(limit)).toThrow(RangeError);
        }
    });

    for (const [i, c] of spec.isValidOn.entries()) {
        it(`isValidOn case ${i} reads ${JSON.stringify(c.input)} on ${c.date}`, () => {
            expect(isValidOn(c.input, c.date)).toBe(c.valid);
        });
    }

    it('rejects the dates of dateErrors', () => {
        for (const date of spec.dateErrors) {
            expect(() => isValidOn('01012100', date), date).toThrow(RangeError);
        }
    });
});
