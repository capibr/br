#!/usr/bin/env node
/**
 * Gera a tabela embutida do pacote `banks` nas quatro linguagens a partir da Lista de
 * Participantes do STR do Banco Central (ParticipantesSTR.csv).
 *
 * Lê o CSV oficial (por padrão a cópia em scripts/data/banks/ParticipantesSTR.csv), confere cada
 * linha (cabeçalho, ISPB de 8 dígitos, código de 3 dígitos, `n/a` ou `0`, `Sim`/`Não`, data
 * dd/mm/aaaa, ISPB e código sem repetição) e escreve:
 *
 *   packages/js/banks/src/table.ts                               (formatado pelo Prettier)
 *   packages/php/banks/src/Table.php
 *   packages/python/banks/src/capibr/banks/_table.py
 *   packages/java/banks/src/main/java/io/github/capibr/banks/Table.java
 *
 * Um participante sem código de três dígitos (`n/a`, ou `0` nas câmaras da B3) fica com o código
 * nulo: entra em all() e é achado pelo ISPB, nunca pelo código. Os nomes ficam como a lista os
 * traz, espaços repetidos incluídos.
 *
 * Rode da raiz do repositório, depois formate o Java:
 *
 *     node scripts/data/banks.mjs [--source=<csv>] [--date=AAAA-MM-DD]
 *     (cd packages/java && mvn -q spotless:apply -pl banks)
 *
 * `--date` é a data de referência (o dia em que o CSV foi baixado); troque-a junto com o CSV.
 * Sem dependências além do Node; o Prettier vem das devDependencies da raiz.
 */
import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, join, relative } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = join(dirname(fileURLToPath(import.meta.url)), '..', '..');

/** A fonte: nome, URL oficial (só texto, o script não acessa a rede) e a data de referência. */
export const SOURCE = {
    name: 'Banco Central do Brasil, Lista de Participantes do STR (ParticipantesSTR.csv)',
    url: 'https://dadosabertos.bcb.gov.br/dataset/lista-de-participantes-do-str',
    file: join(root, 'scripts', 'data', 'banks', 'ParticipantesSTR.csv'),
    referenceDate: '2026-12-24',
};

/** O cabeçalho que o CSV oficial traz, na ordem. */
export const HEADER = [
    'ISPB',
    'Nome_Reduzido',
    'Número_Código',
    'Participa_da_Compe',
    'Acesso_Principal',
    'Nome_Extenso',
    'Início_da_Operação',
];

/**
 * Lê um CSV no formato da RFC 4180: campos separados por vírgula, aspas duplas em volta de um
 * campo com vírgula ou aspas (e `""` para uma aspa dentro dele), linhas terminadas em LF ou CRLF.
 */
export function parseCsv(text) {
    const rows = [];
    let row = [];
    let field = '';
    let quoted = false;
    for (let i = 0; i < text.length; i++) {
        const c = text[i];
        if (quoted) {
            if (c === '"' && text[i + 1] === '"') {
                field += '"';
                i++;
            } else if (c === '"') {
                quoted = false;
            } else {
                field += c;
            }
        } else if (c === '"') {
            quoted = true;
        } else if (c === ',') {
            row.push(field);
            field = '';
        } else if (c === '\n' || c === '\r') {
            if (c === '\r' && text[i + 1] === '\n') i++;
            row.push(field);
            rows.push(row);
            row = [];
            field = '';
        } else {
            field += c;
        }
    }
    if (quoted) throw new Error('CSV: aspas sem fechamento');
    if (field !== '' || row.length > 0) {
        row.push(field);
        rows.push(row);
    }
    return rows;
}

/** Converte as linhas do CSV nas entradas da tabela, conferindo cada campo. */
export function toBanks(rows) {
    const [header, ...body] = rows;
    if (JSON.stringify(header) !== JSON.stringify(HEADER)) {
        throw new Error(`cabeçalho inesperado: ${JSON.stringify(header)}`);
    }
    const banks = body.map((cells, index) => {
        const line = index + 2;
        if (cells.length !== HEADER.length) {
            throw new Error(`linha ${line}: ${cells.length} campos`);
        }
        const [ispb, shortName, code, compe, mainAccess, fullName, start] = cells;
        if (!/^[0-9]{8}$/.test(ispb)) throw new Error(`linha ${line}: ISPB ${ispb}`);
        if (!/^([0-9]{3}|n\/a|0)$/.test(code)) throw new Error(`linha ${line}: código ${code}`);
        if (compe !== 'Sim' && compe !== 'Não') throw new Error(`linha ${line}: Compe ${compe}`);
        if (mainAccess === '' || shortName === '' || fullName === '') {
            throw new Error(`linha ${line}: campo vazio`);
        }
        const date = /^([0-9]{2})\/([0-9]{2})\/([0-9]{4})$/.exec(start);
        if (date === null) throw new Error(`linha ${line}: data ${start}`);
        const [, day, month, year] = date;
        const iso = `${year}-${month}-${day}`;
        if (new Date(`${iso}T00:00:00Z`).toISOString().slice(0, 10) !== iso) {
            throw new Error(`linha ${line}: data ${start}`);
        }
        return {
            ispb,
            shortName,
            code: /^[0-9]{3}$/.test(code) ? code : null,
            compe: compe === 'Sim',
            mainAccess,
            fullName,
            startDate: iso,
        };
    });
    banks.sort((a, b) => (a.ispb < b.ispb ? -1 : 1));
    for (const key of ['ispb', 'code']) {
        const seen = new Set();
        for (const bank of banks) {
            if (bank[key] !== null && seen.has(bank[key])) {
                throw new Error(`${key} repetido: ${bank[key]}`);
            }
            seen.add(bank[key]);
        }
    }
    return banks;
}

/** As linhas de comentário do cabeçalho de cada arquivo gerado, sem o marcador de comentário. */
function headerLines(banks, sourceFile, referenceDate) {
    const withCode = banks.filter((b) => b.code !== null).length;
    const newest = banks.map((b) => b.startDate).reduce((a, b) => (a > b ? a : b));
    return [
        `Gerado por scripts/data/banks.mjs a partir de ${sourceFile}. Não edite.`,
        '',
        `Fonte: ${SOURCE.name},`,
        `  ${SOURCE.url}`,
        `Data de referência: ${referenceDate} (o dia em que o arquivo foi baixado; a lista não traz`,
        `versão nem ato). A entrada mais recente começou a operar em ${newest}.`,
        `${banks.length} participantes, ${withCode} com código de três dígitos.`,
    ];
}

const comment = (prefix, lines) => lines.map((l) => (l === '' ? prefix : `${prefix} ${l}`));

/** packages/js/banks/src/table.ts, antes do Prettier. */
export function typescript(banks, header) {
    const quote = (v) => `'${v.replace(/\\/g, '\\\\').replace(/'/g, "\\'")}'`;
    const entries = banks.map(
        (b) =>
            `    { ispb: ${quote(b.ispb)}, shortName: ${quote(b.shortName)}, code: ${
                b.code === null ? 'null' : quote(b.code)
            }, compe: ${b.compe}, mainAccess: ${quote(b.mainAccess)}, fullName: ${quote(
                b.fullName,
            )}, startDate: ${quote(b.startDate)} },`,
    );
    return [
        ...comment('//', header),
        '',
        "import type { Bank } from './types.js';",
        '',
        '/** Todos os participantes do STR, em ordem crescente de ISPB. @internal */',
        'export const BANKS: readonly Bank[] = [',
        ...entries,
        '];',
        '',
    ].join('\n');
}

/** packages/php/banks/src/Table.php, já no estilo PSR-12 do php-cs-fixer. */
export function php(banks, header) {
    const quote = (v) => `'${v.replace(/\\/g, '\\\\').replace(/'/g, "\\'")}'`;
    const lines = [
        '<?php',
        '',
        'declare(strict_types=1);',
        '',
        ...comment('//', header),
        '',
        'namespace Capibr\\Banks;',
        '',
        '/**',
        ' * Todos os participantes do STR, em ordem crescente de ISPB.',
        ' *',
        ' * @internal',
        ' */',
        'final class Table',
        '{',
        '    /** @var list<array{ispb: string, shortName: string, code: string|null, compe: bool, mainAccess: string, fullName: string, startDate: string}> */',
        '    public const ALL = [',
    ];
    for (const b of banks) {
        lines.push(
            '        [',
            `            'ispb' => ${quote(b.ispb)},`,
            `            'shortName' => ${quote(b.shortName)},`,
            `            'code' => ${b.code === null ? 'null' : quote(b.code)},`,
            `            'compe' => ${b.compe},`,
            `            'mainAccess' => ${quote(b.mainAccess)},`,
            `            'fullName' => ${quote(b.fullName)},`,
            `            'startDate' => ${quote(b.startDate)},`,
            '        ],',
        );
    }
    lines.push('    ];', '}', '');
    return lines.join('\n');
}

/** packages/python/banks/src/capibr/banks/_table.py, já no formato do `ruff format`. */
export function python(banks, header) {
    // Um texto que passaria das 100 colunas do ruff vira uma concatenação implícita entre
    // parênteses, quebrada nos espaços.
    const quote = (v) => {
        if (8 + JSON.stringify(v).length + 1 <= 100) return JSON.stringify(v);
        const parts = [''];
        for (const word of v.split(/(?<= )/)) {
            const last = parts.length - 1;
            if (parts[last] !== '' && 12 + JSON.stringify(parts[last] + word).length > 100) {
                parts.push(word);
            } else {
                parts[last] += word;
            }
        }
        return `(\n${parts.map((part) => `            ${JSON.stringify(part)}`).join('\n')}\n        )`;
    };
    const lines = [
        ...comment('#', header),
        '"""Todos os participantes do STR, em ordem crescente de ISPB (interno)."""',
        '',
        'from __future__ import annotations',
        '',
        'from datetime import date',
        '',
        'from capibr.banks._bank import Bank',
        '',
        'BANKS: tuple[Bank, ...] = (',
    ];
    for (const b of banks) {
        const [year, month, day] = b.startDate.split('-').map(Number);
        lines.push(
            '    Bank(',
            `        ${quote(b.ispb)},`,
            `        ${quote(b.shortName)},`,
            `        ${b.code === null ? 'None' : quote(b.code)},`,
            `        ${b.compe ? 'True' : 'False'},`,
            `        ${quote(b.mainAccess)},`,
            `        ${quote(b.fullName)},`,
            `        date(${year}, ${month}, ${day}),`,
            '    ),',
        );
    }
    lines.push(')', '');
    return lines.join('\n');
}

/** packages/java/.../Table.java; o `mvn spotless:apply` acerta a quebra das linhas. */
export function java(banks, header) {
    const quote = (v) => JSON.stringify(v);
    const entries = banks.map((b) => {
        const [year, month, day] = b.startDate.split('-').map(Number);
        return `new Bank(${quote(b.ispb)}, ${quote(b.shortName)}, ${
            b.code === null ? 'null' : quote(b.code)
        }, ${b.compe}, ${quote(b.mainAccess)}, ${quote(b.fullName)}, LocalDate.of(${year}, ${month}, ${day}))`;
    });
    return [
        ...comment('//', header),
        '',
        'package io.github.capibr.banks;',
        '',
        'import java.time.LocalDate;',
        'import java.util.List;',
        '',
        '/** Todos os participantes do STR, em ordem crescente de ISPB (interno). */',
        'final class Table {',
        '    private Table() {}',
        '',
        '    static final List<Bank> BANKS = List.of(',
        entries.join(',\n'),
        ');',
        '}',
        '',
    ].join('\n');
}

function option(name, fallback) {
    const prefix = `--${name}=`;
    const arg = process.argv.slice(2).find((a) => a.startsWith(prefix));
    return arg === undefined ? fallback : arg.slice(prefix.length);
}

async function main() {
    const source = option('source', SOURCE.file);
    const referenceDate = option('date', SOURCE.referenceDate);
    if (!/^[0-9]{4}-[0-9]{2}-[0-9]{2}$/.test(referenceDate)) {
        throw new Error(`--date: ${referenceDate}`);
    }
    const text = readFileSync(source, 'utf-8').replace(/^\uFEFF/, '');
    const banks = toBanks(parseCsv(text));
    const header = headerLines(banks, relative(root, source), referenceDate);

    const prettier = await import('prettier');
    const tsTarget = join(root, 'packages', 'js', 'banks', 'src', 'table.ts');
    const config = (await prettier.resolveConfig(tsTarget)) ?? {};
    const targets = [
        [
            tsTarget,
            await prettier.format(typescript(banks, header), { ...config, filepath: tsTarget }),
        ],
        [join(root, 'packages', 'php', 'banks', 'src', 'Table.php'), php(banks, header)],
        [
            join(root, 'packages', 'python', 'banks', 'src', 'capibr', 'banks', '_table.py'),
            python(banks, header),
        ],
        [
            join(
                root,
                'packages',
                'java',
                'banks',
                'src',
                'main',
                'java',
                'io',
                'github',
                'capibr',
                'banks',
                'Table.java',
            ),
            java(banks, header),
        ],
    ];
    for (const [target, content] of targets) {
        writeFileSync(target, content);
        console.log(`wrote ${relative(root, target)}`);
    }
    const withCode = banks.filter((b) => b.code !== null).length;
    console.log(`${banks.length} participants, ${withCode} with a three-digit code`);
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
    await main();
}
