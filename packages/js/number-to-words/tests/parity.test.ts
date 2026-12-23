import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { describe, expect, it } from 'vitest';
import { moeda, numero, ordinal } from '../src/index.js';

interface SpecCase {
    function: 'cardinal' | 'currency' | 'ordinal';
    args: { value: number | string; feminine?: boolean; alternateFourteen?: boolean };
    expected?: string;
    error?: true;
}

interface SpecFile {
    document: string;
    cases: SpecCase[];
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
const spec = JSON.parse(readFileSync(findSpec(here, 'number-to-words.json'), 'utf-8')) as SpecFile;

function run(c: SpecCase): string {
    const { value, feminine, alternateFourteen } = c.args;
    switch (c.function) {
        case 'cardinal':
            return numero(value, { feminino: feminine, quatorze: alternateFourteen });
        case 'currency':
            return moeda(value, { quatorze: alternateFourteen });
        case 'ordinal':
            return ordinal(value, { feminino: feminine });
    }
}

describe('Parity: spec/number-to-words.json, same answers in every language', () => {
    it('is the number-to-words spec', () => {
        expect(spec.document).toBe('number-to-words');
        expect(spec.cases.length).toBeGreaterThanOrEqual(30);
    });

    for (const [i, c] of spec.cases.entries()) {
        it(`case ${i} ${c.function} ${JSON.stringify(c.args)}`, () => {
            if (c.error) {
                expect(() => run(c)).toThrow();
            } else {
                expect(run(c)).toBe(c.expected);
            }
        });
    }
});
