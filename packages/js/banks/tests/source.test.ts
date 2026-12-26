import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { describe, it, expect } from 'vitest';
import { all, type Bank } from '../src/index.js';

/**
 * Sobe a partir de `start` até o `scripts/data/<file>` mais próximo, a raiz do repositório (os
 * testes também rodam de uma cópia do pacote, como a sandbox do Stryker em `.stryker-tmp/`).
 */
function findData(start: string, file: string): string {
    let dir = start;
    for (;;) {
        const candidate = join(dir, 'scripts', 'data', file);
        if (existsSync(candidate)) {
            return candidate;
        }
        const parent = dirname(dir);
        if (parent === dir) {
            throw new Error(`scripts/data/${file} not found above ${start}`);
        }
        dir = parent;
    }
}

interface Generator {
    parseCsv(text: string): string[][];
    toBanks(rows: string[][]): Bank[];
}

const here = dirname(fileURLToPath(import.meta.url));
const generatorPath = pathToFileURL(findData(here, 'banks.mjs')).href;
const csv = readFileSync(findData(here, join('banks', 'ParticipantesSTR.csv')), 'utf-8');

describe('the embedded table', () => {
    it('is what scripts/data/banks.mjs reads from the official CSV', async () => {
        const generator = (await import(generatorPath)) as Generator;
        const rows = generator.parseCsv(csv.replace(/^\uFEFF/, ''));
        expect(rows).toHaveLength(474);
        expect(all()).toEqual(generator.toBanks(rows));
    });
});
