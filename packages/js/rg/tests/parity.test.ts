import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { describe, it, expect } from 'vitest';
import { documentMeta } from '@capibr/core';
import { format, info, strip, validate } from '../src/functions.js';
import type { RgInfo, RgOptions } from '../src/types.js';

interface SpecCase {
    input: string;
    uf?: string;
    cin?: boolean;
    valid: boolean;
    reason?: string;
    normalized: string;
    formatted: string;
    info?: RgInfo;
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
const spec = JSON.parse(readFileSync(findSpec(here, 'rg.json'), 'utf-8')) as {
    document: string;
    cases: SpecCase[];
};

describe('Parity: spec/rg.json, same answers in PHP and TypeScript', () => {
    it('is the RG spec', () => {
        expect(spec.document).toBe('rg');
        expect(spec.cases.length).toBeGreaterThan(0);
    });

    for (const [i, c] of spec.cases.entries()) {
        const options: RgOptions = { uf: c.uf ?? null, cin: c.cin ?? false };
        const label = `${JSON.stringify(c.input)} (${JSON.stringify(options)})`;
        it(`case ${i} ${c.valid ? 'accepts' : 'rejects'} ${label}`, () => {
            const result = validate(c.input, options);
            expect(result.valid).toBe(c.valid);
            expect(result.reason).toBe(c.reason ?? null);
            expect(result.normalized).toBe(c.normalized);
            expect(strip(c.input, options)).toBe(c.normalized);
            expect(format(c.input, options)).toBe(c.formatted);
            expect(info(c.input, options)).toEqual(c.info ?? null);
            expect(result.meta).toEqual(
                c.info === undefined ? null : documentMeta({ uf: c.info.uf, type: c.info.type }),
            );
        });
    }
});
