// Gera src/rules.ts a partir de scripts/regras.json, a lista única de regras de feriado que
// as outras linguagens também leem (packages/php/feriados/scripts/generate.php, o
// scripts/generate.py do Python e o GenerateTables.java do Java).
// Rode com `npm run generate` e revise o diff: cada regra cita a base legal e a página
// oficial de onde foi lida.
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

const source = `// ARQUIVO GERADO, não edite: rode \`npm run generate\` (scripts/generate.mjs).
// Fonte: scripts/regras.json, lido destas páginas oficiais em ${data.retrieved}:
${urls.map((url) => `// - ${url}`).join('\n')}

import type { HolidayType, Uf } from './types.js';

/** Uma regra de feriado: um dia fixo do ano ou um dia contado a partir do domingo de Páscoa. */
export interface Rule {
    readonly id: string;
    readonly name: string;
    readonly type: HolidayType;
    /** O estado de um feriado estadual; \`null\` nos nacionais. */
    readonly uf: Uf | null;
    /** Mês e dia de um feriado fixo; os dois valem 0 quando \`easter\` está definido. */
    readonly month: number;
    readonly day: number;
    /** Dias depois (ou, se negativo, antes) do domingo de Páscoa; \`null\` num feriado fixo. */
    readonly easter: number | null;
    /** Primeiro ano em que a regra vale; 0 quando vale em todos os anos. */
    readonly since: number;
    /** A base legal, como a fonte a nomeia. */
    readonly law: string;
}

export const RULES: readonly Rule[] = [
${rows.join('\n')}
];
`;

const options = (await prettier.resolveConfig(target)) ?? {};
writeFileSync(target, await prettier.format(source, { ...options, filepath: target }));
console.log(`wrote ${target} (${data.rules.length} rules)`);
