import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { describe, it, expect } from 'vitest';
import { all, byUf, info, isValid, type DddInfo } from '../src/index.js';

interface SpecFile {
    document: string;
    count: number;
    cases: { input: string | number; valid: boolean; info?: DddInfo }[];
    byUf: { uf: string; ddds: string[] }[];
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
const spec = JSON.parse(readFileSync(findSpec(here, 'ddd.json'), 'utf-8')) as SpecFile;

describe('Parity: spec/ddd.json, same answers in PHP and TypeScript', () => {
    it('is the DDD spec', () => {
        expect(spec.document).toBe('ddd');
        expect(spec.cases.length).toBeGreaterThan(0);
    });

    it(`lists ${spec.count} codes, each answered by info()`, () => {
        const codes = all();
        expect(codes).toHaveLength(spec.count);
        for (const entry of codes) {
            expect(info(entry.ddd)).toEqual(entry);
        }
    });

    for (const [i, c] of spec.cases.entries()) {
        it(`case ${i} ${c.valid ? 'accepts' : 'rejects'} ${JSON.stringify(c.input)}`, () => {
            expect(isValid(c.input)).toBe(c.valid);
            expect(info(c.input)).toEqual(c.info ?? null);
        });
    }

    for (const [i, c] of spec.byUf.entries()) {
        it(`byUf case ${i} reads ${JSON.stringify(c.uf)}`, () => {
            expect(byUf(c.uf)).toEqual(c.ddds);
        });
    }
});
