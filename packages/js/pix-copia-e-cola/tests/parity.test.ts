import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { describe, it, expect } from 'vitest';
import { documentMeta, type DocumentMeta } from '@capibr/core';
import { build, format, parse, strip, validate } from '../src/functions.js';
import type { PixCopiaEColaInfo, PixCopiaEColaOptions } from '../src/pix-copia-e-cola.js';

interface SpecCase {
    input: string;
    valid: boolean;
    reason?: string;
    normalized?: string;
    formatted?: string;
    meta?: Partial<DocumentMeta> | null;
    details?: PixCopiaEColaInfo | null;
}

interface BuildCase {
    options: PixCopiaEColaOptions;
    output?: string;
    error?: true;
}

interface SpecFile {
    document: string;
    cases: SpecCase[];
    buildCases: BuildCase[];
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
const spec = JSON.parse(readFileSync(findSpec(here, 'pix-copia-e-cola.json'), 'utf-8')) as SpecFile;

describe('Parity: spec/pix-copia-e-cola.json, same answers in PHP and TypeScript', () => {
    it('is the PIX copia e cola spec', () => {
        expect(spec.document).toBe('pix-copia-e-cola');
        expect(spec.cases.length).toBeGreaterThan(0);
    });

    for (const [i, c] of spec.cases.entries()) {
        it(`case ${i} ${c.valid ? 'accepts' : 'rejects'} ${JSON.stringify(c.input)}`, () => {
            const result = validate(c.input);
            expect(result.valid).toBe(c.valid);
            expect(result.reason).toBe(c.reason ?? null);
            if (c.normalized !== undefined) {
                expect(result.normalized).toBe(c.normalized);
                expect(strip(c.input)).toBe(c.normalized);
            }
            if (c.formatted !== undefined) {
                expect(format(c.input)).toBe(c.formatted);
            }
            if (!c.valid) {
                expect(result.meta).toBeNull();
            } else if (c.meta !== undefined) {
                // A field the spec leaves out is expected to be null.
                expect(result.meta).toEqual(c.meta === null ? null : documentMeta(c.meta));
            }
            if (c.details !== undefined) {
                expect(parse(c.input)).toEqual(c.details);
            }
        });
    }

    for (const [i, c] of spec.buildCases.entries()) {
        it(`build case ${i} ${c.error === true ? 'throws for' : 'builds'} ${JSON.stringify(c.options)}`, () => {
            if (c.error === true) {
                expect(() => build(c.options)).toThrow(RangeError);
            } else {
                expect(build(c.options)).toBe(c.output);
            }
        });
    }
});
