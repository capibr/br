#!/usr/bin/env node
/**
 * Gera as tabelas embutidas do pacote ncm (TypeScript, PHP, Python e Java) a partir dos
 * arquivos oficiais da Tabela NCM, exportados do Portal Único Siscomex:
 *
 *     https://portalunico.siscomex.gov.br/classif/#/nomenclatura/tabela
 *
 * Os arquivos (Tabela_NCM_Vigente_<data>.json e Tabela_NCM_Historica_<data>.json) não ficam no
 * repositório: baixe-os da página acima e passe a pasta deles, com a data da exportação:
 *
 *     node scripts/data/ncm.mjs <pasta> 20261224
 *
 * O script limpa as descrições (tira os travessões do começo, que só marcam o recuo da tabela, as
 * marcas <i>, <sub> e <sup> e os espaços sem quebra) e escreve o mesmo texto em cada linguagem:
 *
 * - tabela: uma linha por item da nomenclatura, em ordem de código, com o código só em dígitos,
 *   a descrição e, quando a vigência começa depois de 2022-04-01, a data de início;
 * - histórico: uma linha por período encerrado de um código de oito dígitos, com início e fim.
 *
 * Usa só a biblioteca padrão do Node, sem dependências.
 */
import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const URL = 'https://portalunico.siscomex.gov.br/classif/#/nomenclatura/tabela';
const DEFAULT_START = '2022-04-01';
const OPEN_END = '9999-12-31';

const [sourceDir, stamp] = process.argv.slice(2);
if (sourceDir === undefined || !/^\d{8}$/.test(stamp ?? '')) {
    console.error('usage: node scripts/data/ncm.mjs <source-dir> <yyyymmdd>');
    process.exit(2);
}

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..', '..');
const read = (name) => JSON.parse(readFileSync(join(sourceDir, `${name}_${stamp}.json`), 'utf-8'));
const current = read('Tabela_NCM_Vigente');
const history = read('Tabela_NCM_Historica');
const future = read('Tabela_NCM_Futura');

/** dd/mm/aaaa para aaaa-mm-dd. */
function isoDate(value) {
    const match = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(value);
    if (match === null) {
        throw new Error(`unexpected date ${JSON.stringify(value)}`);
    }
    return `${match[3]}-${match[2]}-${match[1]}`;
}

/** O código só em dígitos, depois de conferir que ele tem uma das formas da tabela. */
function digits(code) {
    if (!/^(\d{2}|\d{2}\.\d{2}|\d{4}\.\d{1,2}|\d{4}\.\d{2}\.\d{1,2})$/.test(code)) {
        throw new Error(`unexpected code ${JSON.stringify(code)}`);
    }
    return code.replaceAll('.', '');
}

/** A descrição sem os travessões do recuo, sem as marcas de HTML e com espaços simples. */
function clean(text) {
    const value = text
        .replace(/^-+[\s\u00a0]*/, '')
        .replace(/<\/?(i|sub|sup)>/g, '')
        .replaceAll('\u00a0', ' ')
        .replace(/ {2,}/g, ' ')
        .trim();
    if (/[<>\t\n\r\\`\u2014]|\$\{|&\w+;|"""/.test(value) || value === '') {
        throw new Error(`unexpected description ${JSON.stringify(text)}`);
    }
    return value;
}

if (future.Nomenclaturas.length !== 0) {
    throw new Error('the future table is not empty: this script does not read it yet');
}

const rows = current.Nomenclaturas.map((entry) => {
    if (entry.Data_Fim !== '31/12/9999') {
        throw new Error(`current entry ${entry.Codigo} has an end date`);
    }
    const start = isoDate(entry.Data_Inicio);
    const code = digits(entry.Codigo);
    const description = clean(entry.Descricao);
    return start === DEFAULT_START
        ? `${code}\t${description}`
        : `${code}\t${description}\t${start}`;
});
const codes = current.Nomenclaturas.map((entry) => digits(entry.Codigo));
if (codes.some((code, i) => i > 0 && code <= codes[i - 1])) {
    throw new Error('the current table is not in strictly ascending code order');
}

const periods = history.Nomenclaturas.filter((entry) => {
    const end = isoDate(entry.Data_Fim);
    return end !== OPEN_END && digits(entry.Codigo).length === 8;
})
    .map((entry) => [digits(entry.Codigo), isoDate(entry.Data_Inicio), isoDate(entry.Data_Fim)])
    .sort((a, b) => (a[0] + a[1] < b[0] + b[1] ? -1 : 1))
    .map((period) => period.join('\t'));

const leaves = codes.filter((code) => code.length === 8).length;
const reference = `${stamp.slice(0, 4)}-${stamp.slice(4, 6)}-${stamp.slice(6)}`;
const header = [
    'Fonte: Nomenclatura Comum do Mercosul (NCM), Tabela NCM do Portal Único Siscomex,',
    `"${current.Data_Ultima_Atualizacao_NCM}" (${current.Ato}), exportada em ${reference}:`,
    URL,
    `Tabela: ${rows.length} itens, ${leaves} códigos de oito dígitos. Histórico: ${periods.length}`,
    `períodos encerrados (${history.Data_Ultima_Atualizacao_NCM}).`,
];

const table = rows.join('\n');
// A string crua do Python fecha com aspas triplas: o texto não pode terminar em aspas.
if (table.endsWith('"')) {
    throw new Error('the table ends with a quote');
}
const ended = periods.join('\n');

function write(path, text) {
    writeFileSync(join(root, path), text);
    console.log(`wrote ${path}`);
}

// TypeScript: dois template literals; o texto não tem crase, barra invertida nem ${.
write(
    'packages/js/ncm/src/table.ts',
    [
        '// Gerado por scripts/data/ncm.mjs. Não edite.',
        '//',
        ...header.map((line) => `// ${line}`),
        '',
        '/** A tabela: código, descrição e início da vigência (quando não é 2022-04-01). @internal */',
        `export const TABLE: string = \`${table}\`;`,
        '',
        '/** Os períodos encerrados dos códigos de oito dígitos: código, início e fim. @internal */',
        `export const HISTORY: string = \`${ended}\`;`,
        '',
    ].join('\n'),
);

// PHP: nowdocs, que não interpretam nada; nenhuma linha começa com o marcador TSV.
write(
    'packages/php/ncm/src/Table.php',
    [
        '<?php',
        '',
        'declare(strict_types=1);',
        '',
        '// Gerado por scripts/data/ncm.mjs. Não edite.',
        '//',
        ...header.map((line) => `// ${line}`),
        '',
        'namespace Capibr\\Ncm;',
        '',
        '/**',
        ' * A Tabela NCM embutida, como texto separado por tabulações.',
        ' *',
        ' * @internal',
        ' */',
        'final class Table',
        '{',
        '    /** Código, descrição e início da vigência (quando não é 2022-04-01). */',
        "    public const TABLE = <<<'TSV'",
        table,
        'TSV;',
        '',
        '    /** Os períodos encerrados dos códigos de oito dígitos: código, início e fim. */',
        "    public const HISTORY = <<<'TSV'",
        ended,
        'TSV;',
        '}',
        '',
    ].join('\n'),
);

// Python: strings cruas; o texto não tem aspas triplas nem barra invertida.
write(
    'packages/python/ncm/src/capibr/ncm/_table.py',
    [
        '# Gerado por scripts/data/ncm.mjs. Não edite.',
        '#',
        ...header.map((line) => `# ${line}`),
        '"""A Tabela NCM embutida, como texto separado por tabulações (interno)."""',
        '',
        `TABLE = r"""${table}"""`,
        '"""Código, descrição e início da vigência (quando não é 2022-04-01)."""',
        '',
        `HISTORY = r"""${ended}"""`,
        '"""Os períodos encerrados dos códigos de oito dígitos: código, início e fim."""',
        '',
    ].join('\n'),
);

// Java: recursos de texto, lidos pelo Table.java; as linhas com # são o cabeçalho.
const javaHeader = [
    '# Gerado por scripts/data/ncm.mjs. Não edite.',
    '#',
    ...header.map((l) => `# ${l}`),
];
const resources = 'packages/java/ncm/src/main/resources/io/github/capibr/ncm';
write(`${resources}/table.tsv`, [...javaHeader, table, ''].join('\n'));
write(`${resources}/history.tsv`, [...javaHeader, ended, ''].join('\n'));

console.log(`${rows.length} rows, ${leaves} codes, ${periods.length} ended periods`);
