import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { describe, it, expect } from 'vitest';
import { documentMeta, ValidationException, type DocumentMeta } from '@capibr/core';
import { format, strip, validate } from '../src/functions.js';
import { Ie } from '../src/ie.js';
import { InvalidStateRuleException } from '../src/invalid-state-rule-exception.js';

interface SpecCase {
    input: string;
    state: string;
    valid: boolean;
    reason?: string;
    normalized?: string;
    formatted?: string;
    meta?: Partial<DocumentMeta> | null;
}

interface StateCase {
    input: string;
    state: string | number;
    uf: string | null;
}

interface SpecFile {
    document: string;
    cases: SpecCase[];
    stateCases: StateCase[];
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

/**
 * validate() como o spec o lê: um estado desconhecido lança InvalidStateRuleException no
 * construtor, e o motivo e o valor normalizado dela fazem as vezes do resultado.
 */
function outcome(input: string, state: string) {
    try {
        return validate(input, state);
    } catch (e) {
        expect(e).toBeInstanceOf(InvalidStateRuleException);
        const error = e as ValidationException;
        return { valid: false, reason: error.reason, normalized: error.normalized, meta: null };
    }
}

const here = dirname(fileURLToPath(import.meta.url));
const spec = JSON.parse(readFileSync(findSpec(here, 'ie.json'), 'utf-8')) as SpecFile;

describe('Parity: spec/ie.json, same answers in PHP and TypeScript', () => {
    it('is the IE spec', () => {
        expect(spec.document).toBe('ie');
        expect(spec.cases.length).toBeGreaterThan(0);
        expect(spec.stateCases.length).toBeGreaterThan(0);
    });

    for (const [i, c] of spec.cases.entries()) {
        const verb = c.valid ? 'accepts' : 'rejects';
        it(`case ${i} ${verb} ${JSON.stringify(c.input)} for ${c.state}`, () => {
            const result = outcome(c.input, c.state);
            expect(result.valid).toBe(c.valid);
            expect(result.reason).toBe(c.reason ?? null);
            if (c.normalized !== undefined) {
                expect(result.normalized).toBe(c.normalized);
                expect(strip(c.input)).toBe(c.normalized);
            }
            if (c.formatted !== undefined) {
                expect(format(c.input, c.state)).toBe(c.formatted);
            }
            if (!c.valid) {
                expect(result.meta).toBeNull();
            } else if (c.meta !== undefined) {
                // Um campo que o spec omite deve valer null.
                expect(result.meta).toEqual(c.meta === null ? null : documentMeta(c.meta));
            }
        });
    }

    for (const [i, c] of spec.stateCases.entries()) {
        it(`state case ${i} reads ${JSON.stringify(c.state)} as ${String(c.uf)}`, () => {
            if (c.uf === null) {
                expect(() => new Ie(c.input, c.state)).toThrow(InvalidStateRuleException);
            } else {
                expect(new Ie(c.input, c.state).validate().meta?.uf).toBe(c.uf);
            }
        });
    }
});
