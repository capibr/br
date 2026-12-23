/**
 * Escreve src/codes.ts a partir de scripts/codigos-nacionais.json.
 *
 * O JSON traz os Códigos Nacionais (DDD) transcritos das tabelas da Anatel, com as URLs das
 * fontes e a data da consulta; este script os transforma na tabela embutida e a formata com a
 * configuração de Prettier do repositório. Rode de qualquer lugar:
 *
 *     node packages/js/ddd/scripts/generate.mjs
 */
import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import * as prettier from 'prettier';

const here = dirname(fileURLToPath(import.meta.url));
const source = JSON.parse(readFileSync(join(here, 'codigos-nacionais.json'), 'utf-8'));
const target = join(here, '..', 'src', 'codes.ts');

const quote = (value) => `'${value.replace(/\\/g, '\\\\').replace(/'/g, "\\'")}'`;
const list = (values) => `[${values.map(quote).join(', ')}]`;

const header = [
    '// Gerado por scripts/generate.mjs a partir de scripts/codigos-nacionais.json. Não edite.',
    '//',
    '// Fonte: Anatel, Plano Geral de Códigos Nacionais (PGCN) e Áreas Locais, lido em',
    `// ${source.retrieved} em:`,
    ...source.sources.map((url) => `//   ${url}`),
    '',
];

const entries = source.codes.map(
    (c) =>
        `    {\n        ddd: ${quote(c.ddd)},\n        uf: ${quote(c.uf)},\n        ufs: ${list(c.ufs)},\n        cities: ${list(c.cities)},\n    },`,
);

const code = [
    ...header,
    "import type { DddInfo } from './types.js';",
    '',
    '/** Todos os Códigos Nacionais em vigor, em ordem crescente. @internal */',
    'export const CODES: readonly DddInfo[] = [',
    ...entries,
    '];',
    '',
].join('\n');

const config = (await prettier.resolveConfig(target)) ?? {};
writeFileSync(target, await prettier.format(code, { ...config, filepath: target }));
console.log(`wrote ${target} (${source.codes.length} codes)`);
