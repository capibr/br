import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { describe, expect, it } from 'vitest';
import {
    addBusinessDays,
    businessDaysBetween,
    isBusinessDay,
    nextBusinessDay,
} from '../src/index.js';

interface Args {
    date?: string;
    start?: string;
    end?: string;
    amount?: number;
    uf?: string;
    optional?: boolean;
}

interface SpecCase {
    function: 'isBusinessDay' | 'addBusinessDays' | 'businessDaysBetween' | 'nextBusinessDay';
    args: Args;
    expected?: unknown;
    error?: true;
}

interface SpecFile {
    document: string;
    cases: SpecCase[];
}

/**
 * Walks up from `start` to the nearest `spec/<file>`. A fixed relative path breaks when the
 * tests run from a copy of the package, such as the Stryker sandbox under `.stryker-tmp/`.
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
const spec = JSON.parse(readFileSync(findSpec(here, 'dias-uteis.json'), 'utf-8')) as SpecFile;

function run(c: SpecCase): unknown {
    const a = c.args;
    const options = { uf: a.uf, optional: a.optional };
    switch (c.function) {
        case 'isBusinessDay':
            return isBusinessDay(a.date as string, options);
        case 'addBusinessDays':
            return addBusinessDays(a.date as string, a.amount as number, options);
        case 'businessDaysBetween':
            return businessDaysBetween(a.start as string, a.end as string, options);
        case 'nextBusinessDay':
            return nextBusinessDay(a.date as string, options);
    }
}

describe('Parity: spec/dias-uteis.json, same answers in PHP and TypeScript', () => {
    it('is the dias-uteis spec', () => {
        expect(spec.document).toBe('dias-uteis');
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
