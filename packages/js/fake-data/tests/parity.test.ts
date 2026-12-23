import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { describe, it, expect } from 'vitest';
import { ValidationException } from '@capibr/core';
import { cartao, empresa, pessoa, veiculo, withSeed } from '../src/index.js';
import { sequence } from '../src/seed.js';
import {
    ACTIVITIES,
    CEP_RANGES,
    COMPANY_SUFFIXES,
    EMAIL_DOMAINS,
    FIRST_NAMES,
    FOLD,
    SURNAMES,
    TITULO_UF_CODES,
    UFS,
} from '../src/tables.js';

type Options = Record<string, unknown>;
type Fn = 'person' | 'company' | 'vehicle' | 'paymentCard';

interface Call {
    function: Fn;
    options: Options;
}

interface Spec {
    document: string;
    tables: Record<string, unknown>;
    random: { seed: number; values: number[] }[];
    cases: (Call & { output: unknown })[];
    sequences: { seed: number; calls: Call[]; outputs: unknown[] }[];
    errors: (Call & { error: string })[];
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
const spec = JSON.parse(readFileSync(findSpec(here, 'fake-data.json'), 'utf-8')) as Spec;

const generators: Record<Fn, (options: Options) => unknown> = {
    person: (options) => pessoa(options),
    company: (options) => empresa(options),
    vehicle: (options) => veiculo(options),
    paymentCard: (options) => cartao(options),
};

/**
 * O tipo de erro que o spec indica: um código de motivo, ou invalid_argument para um RangeError.
 */
function errorOf(call: Call): string {
    try {
        generators[call.function](call.options);
    } catch (e) {
        if (e instanceof ValidationException) {
            return e.reason;
        }
        if (e instanceof RangeError) {
            return 'invalid_argument';
        }
        throw e;
    }
    return 'no error';
}

describe('Parity: spec/fake-data.json, same answers in every language', () => {
    it('is the fake-data spec', () => {
        expect(spec.document).toBe('fake-data');
        expect(spec.cases.length).toBeGreaterThan(0);
    });

    it('draws from the tables of the spec', () => {
        expect(spec.tables).toEqual({
            ufs: UFS,
            firstNames: FIRST_NAMES,
            surnames: SURNAMES,
            activities: ACTIVITIES,
            companySuffixes: COMPANY_SUFFIXES,
            cepRanges: CEP_RANGES,
            tituloUfCodes: TITULO_UF_CODES,
            emailDomains: EMAIL_DOMAINS,
            fold: FOLD,
        });
    });

    for (const r of spec.random) {
        it(`gives the sequence of seed ${r.seed}`, () => {
            const next = sequence(r.seed);
            expect(r.values.map(() => next())).toEqual(r.values);
        });
    }

    for (const [i, c] of spec.cases.entries()) {
        it(`case ${i}: ${c.function}(${JSON.stringify(c.options)})`, () => {
            expect(generators[c.function](c.options)).toEqual(c.output);
        });
    }

    for (const [i, s] of spec.sequences.entries()) {
        it(`sequence ${i}: withSeed(${s.seed}, ...)`, () => {
            const outputs = withSeed(s.seed, () =>
                s.calls.map((c) => generators[c.function](c.options)),
            );
            expect(outputs).toEqual(s.outputs);
        });
    }

    for (const [i, c] of spec.errors.entries()) {
        it(`error ${i}: ${c.function}(${JSON.stringify(c.options)}) is ${c.error}`, () => {
            expect(errorOf(c)).toBe(c.error);
        });
    }
});
