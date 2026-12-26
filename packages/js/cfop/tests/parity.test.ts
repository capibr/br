import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { describe, it, expect } from 'vitest';
import { all, find, format, isValid, search, type CfopInfo } from '../src/index.js';

interface SpecFile {
    document: string;
    count: number;
    codes: string[];
    find: { input: string | number; info?: CfopInfo }[];
    isValid: { input: string | number; date?: string; valid?: boolean; error?: true }[];
    format: { input: string | number; formatted: string | null }[];
    search: { text: string; codes: string[] }[];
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
const spec = JSON.parse(readFileSync(findSpec(here, 'cfop.json'), 'utf-8')) as SpecFile;

describe('Parity: spec/cfop.json, same answers in every language', () => {
    it('is the CFOP spec', () => {
        expect(spec.document).toBe('cfop');
        expect(spec.find.length).toBeGreaterThan(0);
    });

    it(`lists ${spec.count} entries, each answered by find()`, () => {
        const entries = all();
        expect(entries).toHaveLength(spec.count);
        expect(entries.map((entry) => entry.code)).toEqual(spec.codes);
        for (const entry of entries) {
            expect(find(entry.code)).toEqual(entry);
        }
    });

    for (const [i, c] of spec.find.entries()) {
        it(`find case ${i} reads ${JSON.stringify(c.input)}`, () => {
            expect(find(c.input)).toEqual(c.info ?? null);
        });
    }

    for (const [i, c] of spec.isValid.entries()) {
        it(`isValid case ${i} reads ${JSON.stringify(c.input)} on ${c.date ?? 'today'}`, () => {
            if (c.error === true) {
                expect(() => isValid(c.input, c.date)).toThrow(RangeError);
            } else {
                expect(isValid(c.input, c.date)).toBe(c.valid);
            }
        });
    }

    for (const [i, c] of spec.format.entries()) {
        it(`format case ${i} reads ${JSON.stringify(c.input)}`, () => {
            expect(format(c.input)).toBe(c.formatted);
        });
    }

    for (const [i, c] of spec.search.entries()) {
        it(`search case ${i} reads ${JSON.stringify(c.text)}`, () => {
            expect(search(c.text).map((entry) => entry.code)).toEqual(c.codes);
        });
    }
});
