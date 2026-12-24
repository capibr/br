import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { describe, it, expect } from 'vitest';
import { all, findByCode, findByIspb, type Bank } from '../src/index.js';

interface SpecCase {
    input: string | number;
    bank: Bank | null;
}

interface SpecFile {
    document: string;
    count: number;
    withCode: number;
    first: Bank;
    last: Bank;
    codeCases: SpecCase[];
    ispbCases: SpecCase[];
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
const spec = JSON.parse(readFileSync(findSpec(here, 'banks.json'), 'utf-8')) as SpecFile;

describe('Parity: spec/banks.json, same answers in every language', () => {
    it('is the banks spec', () => {
        expect(spec.document).toBe('banks');
        expect(spec.codeCases.length).toBeGreaterThan(0);
        expect(spec.ispbCases.length).toBeGreaterThan(0);
    });

    it(`lists ${spec.count} participants, ${spec.withCode} of them with a code`, () => {
        const list = all();
        expect(list).toHaveLength(spec.count);
        expect(list.filter((bank) => bank.code !== null)).toHaveLength(spec.withCode);
        expect(list[0]).toEqual(spec.first);
        expect(list[list.length - 1]).toEqual(spec.last);
    });

    it('finds every participant by its ISPB, and those with a code by the code', () => {
        for (const bank of all()) {
            expect(findByIspb(bank.ispb)).toEqual(bank);
            if (bank.code !== null) {
                expect(findByCode(bank.code)).toEqual(bank);
            }
        }
    });

    for (const [i, c] of spec.codeCases.entries()) {
        it(`code case ${i} reads ${JSON.stringify(c.input)}`, () => {
            expect(findByCode(c.input)).toEqual(c.bank);
        });
    }

    for (const [i, c] of spec.ispbCases.entries()) {
        it(`ISPB case ${i} reads ${JSON.stringify(c.input)}`, () => {
            expect(findByIspb(c.input)).toEqual(c.bank);
        });
    }
});
