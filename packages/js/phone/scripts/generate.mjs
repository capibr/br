/**
 * Escreve src/short-codes.ts a partir de scripts/codigos-utilidade-publica.json.
 *
 * O JSON traz os códigos de acesso a Serviços de Utilidade Pública transcritos da página da
 * Anatel, com a URL e a data da consulta; este script os transforma na tabela embutida e a
 * formata com a configuração de Prettier do repositório. Rode de qualquer lugar:
 *
 *     node packages/js/telefone/scripts/generate.mjs
 */
import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import * as prettier from 'prettier';

const here = dirname(fileURLToPath(import.meta.url));
const source = JSON.parse(readFileSync(join(here, 'codigos-utilidade-publica.json'), 'utf-8'));
const target = join(here, '..', 'src', 'short-codes.ts');

const code = [
    '// Gerado por scripts/generate.mjs de scripts/codigos-utilidade-publica.json. Não edite.',
    '//',
    '// Fonte: Anatel, Serviços de Utilidade Pública e de Emergência, lido em',
    `// ${source.retrieved} em:`,
    `//   ${source.source}`,
    '',
    "import type { ShortCodeType } from './types.js';",
    '',
    '/** Todos os códigos curtos designados e o tipo de cada um, em ordem crescente. @internal */',
    'export const SHORT_CODES: ReadonlyMap<string, ShortCodeType> = new Map<string, ShortCodeType>([',
    ...source.codes.map((c) => `    ['${c.code}', '${c.type}'],`),
    ']);',
    '',
].join('\n');

const config = (await prettier.resolveConfig(target)) ?? {};
writeFileSync(target, await prettier.format(code, { ...config, filepath: target }));
console.log(`wrote ${target} (${source.codes.length} codes)`);
