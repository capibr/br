import { createHash } from 'node:crypto';
import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { describe, it, expect } from 'vitest';
import {
    findMunicipality,
    findState,
    isValidMunicipalityCode,
    municipalities,
    searchMunicipalities,
    states,
    type Municipality,
    type StateInfo,
} from '../src/index.js';

type UfInput = string | number | null;

interface SpecFile {
    document: string;
    stateCount: number;
    municipalityCount: number;
    statesSha256: string;
    municipalitiesSha256: string;
    checkDigitExceptions: number[];
    states: StateInfo[];
    findState: { input: string | number; state: StateInfo | null }[];
    findMunicipality: { input: string | number; municipality: Municipality | null }[];
    isValidMunicipalityCode: { input: string | number; valid: boolean }[];
    municipalities: { uf?: UfInput; count: number; first?: number; last?: number }[];
    searchMunicipalities: { name: string; uf?: UfInput; codes: number[] }[];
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

/** O SHA-256 das linhas, cada uma terminada por quebra de linha, como o spec o descreve. */
function digest(lines: string[]): string {
    return createHash('sha256')
        .update(lines.map((line) => `${line}\n`).join(''), 'utf-8')
        .digest('hex');
}

const here = dirname(fileURLToPath(import.meta.url));
const spec = JSON.parse(readFileSync(findSpec(here, 'ibge.json'), 'utf-8')) as SpecFile;

describe('Parity: spec/ibge.json, same answers in every language', () => {
    it('is the IBGE spec', () => {
        expect(spec.document).toBe('ibge');
        expect(spec.findState.length).toBeGreaterThan(0);
    });

    it(`lists ${spec.stateCount} states, the same in every language`, () => {
        const all = states();
        expect(all).toHaveLength(spec.stateCount);
        expect(all).toEqual(spec.states);
        expect(digest(all.map((s) => [s.code, s.uf, s.name, s.region].join('|')))).toBe(
            spec.statesSha256,
        );
    });

    it(`lists ${spec.municipalityCount} municipalities, the same in every language`, () => {
        const all = municipalities();
        expect(all).toHaveLength(spec.municipalityCount);
        const lines = all.map((m) =>
            [
                m.code,
                m.name,
                m.uf,
                m.intermediateRegionCode,
                m.intermediateRegionName,
                m.immediateRegionCode,
                m.immediateRegionName,
            ].join('|'),
        );
        expect(digest(lines)).toBe(spec.municipalitiesSha256);
    });

    it('accepts the codes the IBGE published with a check digit outside the rule', () => {
        for (const code of spec.checkDigitExceptions) {
            expect(isValidMunicipalityCode(code), String(code)).toBe(true);
            expect(findMunicipality(code)?.code).toBe(code);
        }
    });

    for (const [i, c] of spec.findState.entries()) {
        it(`findState case ${i} reads ${JSON.stringify(c.input)}`, () => {
            expect(findState(c.input)).toEqual(c.state);
        });
    }

    for (const [i, c] of spec.findMunicipality.entries()) {
        it(`findMunicipality case ${i} reads ${JSON.stringify(c.input)}`, () => {
            expect(findMunicipality(c.input)).toEqual(c.municipality);
        });
    }

    for (const [i, c] of spec.isValidMunicipalityCode.entries()) {
        it(`isValidMunicipalityCode case ${i} reads ${JSON.stringify(c.input)}`, () => {
            expect(isValidMunicipalityCode(c.input)).toBe(c.valid);
        });
    }

    for (const [i, c] of spec.municipalities.entries()) {
        it(`municipalities case ${i} reads ${JSON.stringify(c.uf)}`, () => {
            const list = 'uf' in c ? municipalities(c.uf) : municipalities();
            expect(list).toHaveLength(c.count);
            expect(list[0]?.code).toBe(c.first);
            expect(list.at(-1)?.code).toBe(c.last);
        });
    }

    for (const [i, c] of spec.searchMunicipalities.entries()) {
        it(`searchMunicipalities case ${i} reads ${JSON.stringify(c.name)}`, () => {
            const list =
                'uf' in c ? searchMunicipalities(c.name, c.uf) : searchMunicipalities(c.name);
            expect(list.map((m) => m.code)).toEqual(c.codes);
        });
    }
});
