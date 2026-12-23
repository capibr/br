import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { describe, it, expect } from 'vitest';
import { documentMeta } from '@capibr/core';
import { format, formatE164, info, strip, validate } from '../src/functions.js';
import type { TelefoneInfo } from '../src/types.js';

interface SpecCase {
    input: string;
    valid: boolean;
    reason?: string;
    normalized: string;
    formatted: string;
    e164: string;
    info?: TelefoneInfo;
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
const spec = JSON.parse(readFileSync(findSpec(here, 'telefone.json'), 'utf-8')) as {
    document: string;
    cases: SpecCase[];
};

describe('Parity: spec/telefone.json, same answers in PHP and TypeScript', () => {
    it('is the telefone spec', () => {
        expect(spec.document).toBe('telefone');
        expect(spec.cases.length).toBeGreaterThan(0);
    });

    for (const [i, c] of spec.cases.entries()) {
        it(`case ${i} ${c.valid ? 'accepts' : 'rejects'} ${JSON.stringify(c.input)}`, () => {
            const result = validate(c.input);
            expect(result.valid).toBe(c.valid);
            expect(result.reason).toBe(c.reason ?? null);
            expect(result.normalized).toBe(c.normalized);
            expect(strip(c.input)).toBe(c.normalized);
            expect(format(c.input)).toBe(c.formatted);
            expect(formatE164(c.input)).toBe(c.e164);
            expect(info(c.input)).toEqual(c.info ?? null);
            expect(result.meta).toEqual(
                c.info === undefined ? null : documentMeta({ type: c.info.type, uf: c.info.uf }),
            );
        });
    }
});
