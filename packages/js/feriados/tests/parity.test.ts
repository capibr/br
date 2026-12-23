import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { describe, expect, it } from 'vitest';
import { easter, holidays, isHoliday, nextHoliday, type Holiday } from '../src/index.js';

interface Args {
    year?: number;
    date?: string;
    uf?: string;
    optional?: boolean;
}

interface SpecCase {
    function: 'holidays' | 'isHoliday' | 'nextHoliday' | 'easter';
    args: Args;
    expected?: unknown;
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
const spec = JSON.parse(readFileSync(findSpec(here, 'feriados.json'), 'utf-8')) as SpecFile;

function strip({ date, name, type, uf }: Holiday): Omit<Holiday, 'law'> {
    return { date, name, type, uf };
}

function run(c: SpecCase): unknown {
    const options = { uf: c.args.uf, optional: c.args.optional };
    switch (c.function) {
        case 'holidays':
            return holidays(c.args.year as number, options).map(strip);
        case 'isHoliday':
            return isHoliday(c.args.date as string, options);
        case 'nextHoliday':
            return strip(nextHoliday(c.args.date as string, options));
        case 'easter':
            return easter(c.args.year as number);
    }
}

describe('Parity: spec/feriados.json, same answers in PHP and TypeScript', () => {
    it('is the feriados spec', () => {
        expect(spec.document).toBe('feriados');
        expect(spec.cases.length).toBeGreaterThanOrEqual(30);
    });

    for (const [i, c] of spec.cases.entries()) {
        it(`case ${i} ${c.function} ${JSON.stringify(c.args)}`, () => {
            if (c.error) {
                expect(() => run(c)).toThrow();
            } else {
                expect(run(c)).toEqual(c.expected);
            }
        });
    }
});
