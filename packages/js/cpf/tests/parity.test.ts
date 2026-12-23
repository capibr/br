import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { describe, it, expect } from 'vitest';
import { validate } from '../src/functions.js';

interface SpecCase {
    input: string;
    valid: boolean;
    reason?: string;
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
const spec = JSON.parse(readFileSync(findSpec(here, 'cpf.json'), 'utf-8')) as SpecFile;

describe('Parity: spec/cpf.json, same answers in PHP and TypeScript', () => {
    it('is the CPF spec', () => {
        expect(spec.document).toBe('cpf');
        expect(spec.cases.length).toBeGreaterThan(0);
    });

    for (const c of spec.cases) {
        it(`${c.valid ? 'accepts' : 'rejects'} ${c.input}`, () => {
            const result = validate(c.input);
            expect(result.valid).toBe(c.valid);
            if (c.reason !== undefined) {
                expect(result.reason).toBe(c.reason);
            }
        });
    }
});
