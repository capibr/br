import { readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { describe, expect, it } from 'vitest';
import { RULES } from '../src/rules.js';
import { UFS } from '../src/types.js';

interface JsonRule {
    id: string;
    name: string;
    type: string;
    uf: string | null;
    month?: number;
    day?: number;
    easter?: number;
    since: number | null;
    inForce: string | null;
    law: string;
    url: string;
}

const here = dirname(fileURLToPath(import.meta.url));
const data = JSON.parse(readFileSync(join(here, '..', 'scripts', 'regras.json'), 'utf-8')) as {
    retrieved: string;
    rules: JsonRule[];
};

describe('src/rules.ts', () => {
    it('is scripts/regras.json, regenerated (npm run generate)', () => {
        expect(RULES).toEqual(
            data.rules.map((rule) => ({
                id: rule.id,
                name: rule.name,
                type: rule.type,
                uf: rule.uf,
                month: rule.month ?? 0,
                day: rule.day ?? 0,
                easter: rule.easter ?? null,
                since: rule.since ?? 0,
                law: rule.law,
            })),
        );
    });

    it('has a valid shape in every rule', () => {
        const ids = new Set<string>();
        for (const rule of data.rules) {
            expect(ids.has(rule.id)).toBe(false);
            ids.add(rule.id);
            expect(rule.url).toMatch(/^https:\/\//);
            expect(rule.law.length).toBeGreaterThan(0);
            if (rule.type === 'state') {
                expect(UFS).toContain(rule.uf);
            } else {
                expect(rule.uf).toBeNull();
            }
            expect((rule.easter === undefined) !== (rule.month === undefined)).toBe(true);
            if (rule.inForce !== null) {
                expect(rule.inForce).toMatch(/^\d{4}-\d{2}-\d{2}$/);
                expect(rule.since).not.toBeNull();
            }
        }
    });
});
