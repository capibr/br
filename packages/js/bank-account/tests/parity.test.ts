import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { describe, it, expect } from 'vitest';
import { format, strip, supportedBanks, validate } from '../src/index.js';

interface SpecCase {
    bank: string | number;
    branch: string;
    account: string;
    valid: boolean;
    reason?: string;
    field?: string;
    normalized: { bank: string | null; branch: string; account: string };
    formatted: { branch: string; account: string };
}

/** Os nomes do spec (branch, account) para os da API (agencia, conta), até a API ser renomeada. */
const FIELDS: Readonly<Record<string, string>> = { agencia: 'branch', conta: 'account' };

function inSpecTerms<T extends { agencia: string; conta: string }>(value: T) {
    const { agencia, conta, ...rest } = value;
    const field =
        'field' in rest && typeof rest.field === 'string' ? FIELDS[rest.field] : undefined;
    return { ...rest, ...(field === undefined ? {} : { field }), branch: agencia, account: conta };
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
const spec = JSON.parse(readFileSync(findSpec(here, 'bank-account.json'), 'utf-8')) as {
    document: string;
    supportedBanks: string[];
    cases: SpecCase[];
};

describe('Parity: spec/bank-account.json, same answers in every language', () => {
    it('is the bank-account spec', () => {
        expect(spec.document).toBe('bank-account');
        expect(spec.cases.length).toBeGreaterThan(0);
    });

    it('lists the supported banks', () => {
        expect(supportedBanks()).toEqual(spec.supportedBanks);
    });

    for (const [i, c] of spec.cases.entries()) {
        const label = `${JSON.stringify(c.bank)} ${JSON.stringify(c.branch)} ${JSON.stringify(c.account)}`;
        it(`case ${i} ${c.valid ? 'accepts' : 'rejects'} ${label}`, () => {
            expect(inSpecTerms(validate(c.bank, c.branch, c.account))).toEqual({
                valid: c.valid,
                reason: c.reason ?? null,
                field: c.field ?? null,
                ...c.normalized,
            });
            expect(strip(c.branch)).toBe(c.normalized.branch);
            expect(strip(c.account)).toBe(c.normalized.account);
            expect(inSpecTerms(format(c.bank, c.branch, c.account))).toEqual(c.formatted);
        });
    }
});
