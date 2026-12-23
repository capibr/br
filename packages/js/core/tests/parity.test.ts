import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { describe, it, expect } from 'vitest';
import { ReasonCode } from '../src/contracts/reason-code.js';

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

interface ReasonEntry {
    code: string;
    order: number;
}

const here = dirname(fileURLToPath(import.meta.url));
const reasons = JSON.parse(
    readFileSync(findSpec(here, 'schema/reasons.json'), 'utf-8'),
) as ReasonEntry[];

describe('Parity: ReasonCode matches spec/schema/reasons.json', () => {
    it('has the same codes, in the same precedence order', () => {
        const ordered = [...reasons].sort((a, b) => a.order - b.order).map((r) => r.code);
        expect(Object.values(ReasonCode)).toEqual(ordered);
    });
});
