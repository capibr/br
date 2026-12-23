import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { describe, it, expect } from 'vitest';
import { format, strip, supportedBanks, validate } from '../src/index.js';

interface SpecCase {
    bank: string | number;
    agencia: string;
    conta: string;
    valid: boolean;
    reason?: string;
    field?: string;
    normalized: { bank: string | null; agencia: string; conta: string };
    formatted: { agencia: string; conta: string };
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
const spec = JSON.parse(readFileSync(findSpec(here, 'conta-bancaria.json'), 'utf-8')) as {
    document: string;
    supportedBanks: string[];
    cases: SpecCase[];
};

describe('Parity: spec/conta-bancaria.json, same answers in PHP and TypeScript', () => {
    it('is the conta-bancaria spec', () => {
        expect(spec.document).toBe('conta-bancaria');
        expect(spec.cases.length).toBeGreaterThan(0);
    });

    it('lists the supported banks', () => {
        expect(supportedBanks()).toEqual(spec.supportedBanks);
    });

    for (const [i, c] of spec.cases.entries()) {
        const label = `${JSON.stringify(c.bank)} ${JSON.stringify(c.agencia)} ${JSON.stringify(c.conta)}`;
        it(`case ${i} ${c.valid ? 'accepts' : 'rejects'} ${label}`, () => {
            expect(validate(c.bank, c.agencia, c.conta)).toEqual({
                valid: c.valid,
                reason: c.reason ?? null,
                field: c.field ?? null,
                ...c.normalized,
            });
            expect(strip(c.agencia)).toBe(c.normalized.agencia);
            expect(strip(c.conta)).toBe(c.normalized.conta);
            expect(format(c.bank, c.agencia, c.conta)).toEqual(c.formatted);
        });
    }
});
