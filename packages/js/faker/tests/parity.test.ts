import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { Faker, base } from '@faker-js/faker';
import { describe, it, expect } from 'vitest';
import { capibr, type CapibrFaker } from '../src/index.js';
import { VALIDATORS, type Options } from './validators.js';

interface Spec {
    document: string;
    seeds: number;
    methods: { name: string; calls: Options[] }[];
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

const spec = JSON.parse(
    readFileSync(findSpec(dirname(fileURLToPath(import.meta.url)), 'faker.json'), 'utf8'),
) as Spec;

const faker = new Faker({ locale: base });
const br = capibr(faker);

type Method = (options: Options) => unknown;

describe('spec/faker.json', () => {
    it('is the faker spec', () => {
        expect(spec.document).toBe('faker');
        expect(spec.seeds).toBeGreaterThan(0);
    });

    it('lists exactly the methods of capibr()', () => {
        expect(spec.methods.map((m) => m.name).sort()).toEqual(Object.keys(br).sort());
        expect(Object.keys(VALIDATORS).sort()).toEqual(Object.keys(br).sort());
    });

    describe.each(spec.methods)('$name', ({ name, calls }) => {
        it.each(calls)('gives values its validator accepts, over every seed: %j', (options) => {
            const method = br[name as keyof CapibrFaker] as Method;
            const check = VALIDATORS[name] as (value: unknown, options: Options) => boolean;
            for (let seed = 0; seed < spec.seeds; seed++) {
                faker.seed(seed);
                const value = method(options);
                expect(check(value, options), `seed ${seed}: ${JSON.stringify(value)}`).toBe(true);
                // The same seed gives the same value.
                faker.seed(seed);
                expect(method(options)).toEqual(value);
            }
        });
    });
});
