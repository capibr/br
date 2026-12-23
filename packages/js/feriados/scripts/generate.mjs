// Generates src/rules.ts from scripts/regras.json, the single list of holiday rules shared
// with the PHP package (packages/php/feriados/scripts/generate.php reads the same file).
// Run with `npm run generate`, then review the diff: every rule names its legal basis and
// the official page it was read from.
import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import * as prettier from 'prettier';

const here = dirname(fileURLToPath(import.meta.url));
const data = JSON.parse(readFileSync(join(here, 'regras.json'), 'utf-8'));
const target = join(here, '..', 'src', 'rules.ts');

const urls = [...new Set(data.rules.map((rule) => rule.url))];
const rows = data.rules.map((rule) => {
    const fields = [
        `id: ${JSON.stringify(rule.id)}`,
        `name: ${JSON.stringify(rule.name)}`,
        `type: ${JSON.stringify(rule.type)}`,
        `uf: ${JSON.stringify(rule.uf)}`,
        `month: ${rule.month ?? 0}`,
        `day: ${rule.day ?? 0}`,
        `easter: ${rule.easter ?? 'null'}`,
        `since: ${rule.since ?? 0}`,
        `law: ${JSON.stringify(rule.law)}`,
    ];
    return `    { ${fields.join(', ')} },`;
});

const source = `// GENERATED FILE, do not edit: run \`npm run generate\` (scripts/generate.mjs) instead.
// Source: scripts/regras.json, read from these official pages on ${data.retrieved}:
${urls.map((url) => `// - ${url}`).join('\n')}

import type { HolidayType, Uf } from './types.js';

/** One holiday rule: a fixed day of the year, or a day counted from Easter Sunday. */
export interface Rule {
    readonly id: string;
    readonly name: string;
    readonly type: HolidayType;
    /** The state of a state holiday; \`null\` for the national ones. */
    readonly uf: Uf | null;
    /** Month and day of a fixed holiday; both 0 when \`easter\` is set. */
    readonly month: number;
    readonly day: number;
    /** Days after (or, negative, before) Easter Sunday; \`null\` for a fixed holiday. */
    readonly easter: number | null;
    /** First year the rule applies to; 0 when it applies to every year. */
    readonly since: number;
    /** The legal basis, as the source names it. */
    readonly law: string;
}

export const RULES: readonly Rule[] = [
${rows.join('\n')}
];
`;

const options = (await prettier.resolveConfig(target)) ?? {};
writeFileSync(target, await prettier.format(source, { ...options, filepath: target }));
console.log(`wrote ${target} (${data.rules.length} rules)`);
