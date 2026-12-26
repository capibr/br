#!/usr/bin/env node
/**
 * Escolhe os jobs de CI de que uma mudança precisa: quais pacotes testar, em quais versões de
 * runtime e quais deles rodam os testes de mutação. Lido pelo job `select` do
 * .github/workflows/ci.yml, que passa as matrizes JSON escritas aqui aos jobs de JS, PHP, Python
 * e Java.
 *
 * Um pacote é afetado quando muda um arquivo do próprio diretório, quando muda o
 * spec/<nome>.json dele ou o schema que esse arquivo cita em `$schema`, ou quando um pacote de
 * que ele depende é afetado (transitivamente). O grafo de dependências vem do manifesto de cada
 * pacote (package.json, composer.json, pyproject.toml, pom.xml), então um pacote novo não pede
 * edição no CI. As tabelas JSON em packages/js/<nome>/scripts/ são a fonte de dados com que os
 * testes das outras linguagens também comparam, então elas selecionam <nome> em todas as
 * linguagens; o mesmo vale para os geradores e as fontes oficiais das tabelas embutidas, em
 * scripts/data/<nome>.* (banks.mjs, ncm.mjs, cfop.py) e scripts/data/<nome>/ (banks/, ibge/).
 * Arquivos compartilhados selecionam todos os pacotes da linguagem (o lockfile da raiz, a config
 * do ESLint da raiz, o POM pai do Java) ou de todas as linguagens (este script, o ci.yml, o
 * spec/schema/reasons.json); Markdown, .mnema/ e os arquivos que nenhum job de CI lê não
 * selecionam nada; qualquer outro arquivo seleciona tudo, para que um arquivo desconhecido nunca
 * pule um teste.
 *
 * Modos:
 *   --mode pr --base <rev> --head <rev>    pacotes afetados, em todas as versões de runtime
 *   --mode push --base <rev> --head <rev>  todos os pacotes, só na versão primária; os testes
 *                                          de mutação rodam nos pacotes que o push afetou (em
 *                                          todos quando --base está vazio ou é desconhecido)
 *   --mode full [--all-versions]           todos os pacotes, testes de mutação incluídos
 *
 * As versões de runtime vêm da variável de ambiente CI_RUNTIMES (JSON, veja parseRuntimes). Os
 * resultados vão para $GITHUB_OUTPUT e $GITHUB_STEP_SUMMARY quando estão definidas, e para a
 * saída padrão nos outros casos.
 */
import { execFileSync } from 'node:child_process';
import { appendFileSync, existsSync, readdirSync, readFileSync } from 'node:fs';
import { join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

export const LANGUAGES = ['js', 'php', 'python', 'java'];

const MANIFESTS = {
    js: 'package.json',
    php: 'composer.json',
    python: 'pyproject.toml',
    java: 'pom.xml',
};

/** A chave da matriz que guarda a versão de runtime, como os nomes de job do ci.yml a usam. */
export const VERSION_KEYS = { js: 'node', php: 'php', python: 'python', java: 'java' };

/** Arquivos que nenhum job de CI lê, ou que só os jobs fixos (Prettier, travessão) leem. */
const IGNORED = [
    /\.md$/i,
    /(^|\/)LICENSE(\.[a-z]+)?$/i,
    /^\.mnema\//,
    /^\.claude\//,
    /^(site|docs)\//,
    /^\.github\/(ISSUE_TEMPLATE\/|CODEOWNERS$|FUNDING\.yml$|dependabot\.yml$)/,
    /^\.github\/workflows\/(release|commitlint|codeql|scorecard)\.yml$/,
    /^(release-please-config|\.release-please-manifest)\.json$/,
    /^commitlint\.config\.js$/,
    /^\.(prettierrc\.json|prettierignore|editorconfig|lintstagedrc\.json|gitignore|gitattributes)$/,
];

/** Arquivos que todo pacote de toda linguagem lê, ou que comandam o próprio CI. */
const EVERYTHING = [
    /^\.github\/workflows\/ci\.yml$/,
    /^\.github\/actions\//,
    /^scripts\//,
    /^spec\/schema\/reasons\.json$/,
];

/** Arquivos que todo pacote de uma linguagem lê. */
const LANGUAGE_WIDE = {
    js: [
        /^package(-lock)?\.json$/,
        /^\.npmrc$/,
        /^\.nvmrc$/,
        /^eslint\.config\.[cm]?js$/,
        /^(tsconfig|vitest|vite|stryker)[^/]*$/,
    ],
    php: [/^composer\.(json|lock)$/, /^\.php-cs-fixer[^/]*$/, /^(phpstan|phpunit|infection)[^/]*$/],
    python: [
        /^packages\/python\/scripts\//,
        /^pyproject\.toml$/,
        /^ruff\.toml$/,
        /^\.python-version$/,
        /^requirements[^/]*$/,
    ],
    // O POM pai e agregador (plugins, gates, módulos), a config do Maven do build e o gerador
    // de tabelas.
    java: [/^packages\/java\/pom\.xml$/, /^packages\/java\/\.mvn\//, /^packages\/java\/scripts\//],
};

/** As tabelas de dados de um pacote JS, com as quais os testes de toda linguagem comparam. */
const SHARED_SOURCES = /^packages\/js\/([^/]+)\/scripts\/[^/]+\.json$/;

/**
 * Os geradores (scripts/data/<nome>.mjs, scripts/data/<nome>.py) e as fontes oficiais
 * (scripts/data/<nome>/) das tabelas embutidas de um pacote em toda linguagem. Um nome que não é
 * pacote seleciona tudo.
 */
const DATA_SOURCES = /^scripts\/data\/([^/.]+)(?:\.[^/]+|\/.+)$/;

/**
 * Pacotes cujo diretório não é o nome do arquivo de spec que leem: o lado PHP do `faker` é o
 * `packages/php/faker-provider` (regra 8 do AGENTS.md). Todo outro pacote lê o
 * spec/<diretório>.json, quando esse arquivo existe.
 */
export const SPEC_ALIASES = { php: { 'faker-provider': 'faker' } };

/** O documento de spec que um pacote lê: o apelido dele, ou o nome do próprio diretório. */
export function specOf(language, pkg) {
    return SPEC_ALIASES[language]?.[pkg] ?? pkg;
}

/** Os pacotes de uma linguagem que leem o spec/<doc>.json. */
function readersOf(repo, language, doc) {
    return repo.languages[language].packages.filter((pkg) => specOf(language, pkg) === doc);
}

/** Normalização de nome da PEP 503: `capibr_core` e `Capibr-Core` são o mesmo projeto. */
export function normalizePythonName(name) {
    return name.toLowerCase().replace(/[-_.]+/g, '-');
}

/**
 * Junta as strings de um array TOML que começa em `text[start]` (o `[`), passando por cima de
 * arrays aninhados e tabelas inline. Devolve as strings e o índice depois do `]`.
 */
function readTomlArray(text, start) {
    const strings = [];
    let depth = 0;
    let i = start;
    while (i < text.length) {
        const ch = text[i];
        if (ch === '#') {
            while (i < text.length && text[i] !== '\n') i++;
            continue;
        }
        if (ch === '"' || ch === "'") {
            let value = '';
            i++;
            while (i < text.length && text[i] !== ch) {
                if (ch === '"' && text[i] === '\\') i++;
                value += text[i];
                i++;
            }
            strings.push(value);
        } else if (ch === '[' || ch === '{') {
            depth++;
        } else if (ch === ']' || ch === '}') {
            depth--;
            if (depth === 0) return { strings, end: i + 1 };
        }
        i++;
    }
    throw new Error('Unterminated TOML array');
}

/**
 * Lê o nome do projeto e todos os requisitos de um pyproject.toml: dependencies de [project],
 * [project.optional-dependencies] e [dependency-groups]. Só o que o CI precisa, não é um parser
 * de TOML.
 */
export function parsePyproject(text) {
    let table = '';
    let name = null;
    const requirements = [];
    const lines = text.split('\n');
    let offset = 0;
    for (let index = 0; index < lines.length; index++) {
        const line = lines[index];
        const lineStart = offset;
        offset += line.length + 1;
        const header = /^\s*\[([^\]]+)\]\s*(#.*)?$/.exec(line);
        if (header) {
            table = header[1].trim();
            continue;
        }
        const pair = /^\s*([A-Za-z0-9_.-]+|"[^"]+")\s*=\s*/.exec(line);
        if (!pair) continue;
        const key = pair[1].replace(/"/g, '');
        const valueStart = lineStart + pair[0].length;
        if (table === 'project' && key === 'name') {
            const value = /^["']([^"']+)["']/.exec(text.slice(valueStart));
            if (value) name = normalizePythonName(value[1]);
            continue;
        }
        const wanted =
            (table === 'project' && key === 'dependencies') ||
            table === 'project.optional-dependencies' ||
            table === 'dependency-groups';
        if (!wanted || text[valueStart] !== '[') continue;
        const { strings, end } = readTomlArray(text, valueStart);
        requirements.push(...strings);
        // Pula as linhas que o array ocupa.
        while (offset < end && index + 1 < lines.length) {
            index++;
            offset += lines[index].length + 1;
        }
    }
    const names = requirements
        .map((requirement) => /^\s*([A-Za-z0-9][A-Za-z0-9._-]*)/.exec(requirement))
        .filter((match) => match !== null)
        .map((match) => normalizePythonName(match[1]));
    return { name, requirements: names };
}

/** O texto de cada elemento `<tag>...</tag>` de um trecho de XML, em ordem (sem aninhamento). */
function xmlElements(text, tag) {
    const pattern = new RegExp(`<${tag}(?:\\s[^>]*)?>([\\s\\S]*?)</${tag}>`, 'g');
    return [...text.matchAll(pattern)].map((match) => match[1]);
}

/**
 * Lê o artifactId do pom.xml de um módulo e o artifactId de cada dependência que ele declara,
 * qualquer que seja o escopo. O bloco `<parent>`, os plugins e os perfis ficam de fora, então o
 * POM pai e as ferramentas de build nunca contam como dependência. Só o que o CI precisa, não é
 * um parser de XML.
 */
export function parsePom(text) {
    const body = text
        .replace(/<!--[\s\S]*?-->/g, '')
        .replace(/<parent>[\s\S]*?<\/parent>/g, '')
        .replace(/<build>[\s\S]*?<\/build>/g, '')
        .replace(/<profiles>[\s\S]*?<\/profiles>/g, '')
        .replace(/<reporting>[\s\S]*?<\/reporting>/g, '');
    const requirements = xmlElements(body, 'dependency')
        .map((dependency) => /<artifactId>\s*([^<\s]+)\s*<\/artifactId>/.exec(dependency))
        .filter((match) => match !== null)
        .map((match) => match[1]);
    const own = body
        .replace(/<dependencyManagement>[\s\S]*?<\/dependencyManagement>/g, '')
        .replace(/<dependencies>[\s\S]*?<\/dependencies>/g, '');
    const name = /<artifactId>\s*([^<\s]+)\s*<\/artifactId>/.exec(own);
    return { name: name ? name[1] : null, requirements };
}

/** Nome e nomes das dependências de um manifesto, por linguagem. */
export function parseManifest(language, text) {
    if (language === 'python') return parsePyproject(text);
    if (language === 'java') return parsePom(text);
    const manifest = JSON.parse(text);
    const fields =
        language === 'js'
            ? ['dependencies', 'devDependencies', 'peerDependencies', 'optionalDependencies']
            : ['require', 'require-dev'];
    const requirements = fields.flatMap((field) => Object.keys(manifest[field] ?? {}));
    return { name: manifest.name ?? null, requirements };
}

/**
 * Lê os pacotes de cada linguagem e as dependências entre eles, mais o schema que cada arquivo
 * de spec cita. Pacotes são os diretórios em packages/<linguagem>/ que têm o manifesto da
 * linguagem.
 */
export function loadRepo(root) {
    const repo = { languages: {}, specSchemas: {} };
    for (const language of LANGUAGES) {
        const base = join(root, 'packages', language);
        const dirs = existsSync(base)
            ? readdirSync(base, { withFileTypes: true })
                  .filter((entry) => entry.isDirectory())
                  .map((entry) => entry.name)
                  .filter((dir) => existsSync(join(base, dir, MANIFESTS[language])))
                  .sort()
            : [];
        const manifests = new Map(
            dirs.map((dir) => [
                dir,
                parseManifest(language, readFileSync(join(base, dir, MANIFESTS[language]), 'utf8')),
            ]),
        );
        const byName = new Map([...manifests].map(([dir, manifest]) => [manifest.name, dir]));
        const deps = {};
        for (const [dir, manifest] of manifests) {
            deps[dir] = [
                ...new Set(
                    manifest.requirements
                        .map((requirement) => byName.get(requirement))
                        .filter((sibling) => sibling !== undefined && sibling !== dir),
                ),
            ].sort();
        }
        repo.languages[language] = { packages: dirs, deps };
    }
    const specDir = join(root, 'spec');
    if (existsSync(specDir)) {
        for (const file of readdirSync(specDir)) {
            if (!file.endsWith('.json')) continue;
            const schema = JSON.parse(readFileSync(join(specDir, file), 'utf8')).$schema;
            if (typeof schema === 'string') {
                repo.specSchemas[file.slice(0, -'.json'.length)] = schema.split('/').pop();
            }
        }
    }
    return repo;
}

/**
 * Relaciona os caminhos alterados aos pacotes que eles tocam diretamente. Devolve, por
 * linguagem, o conjunto de pacotes atingidos, mais o motivo de cada caminho, para o resumo do
 * job.
 */
export function classify(files, repo) {
    const hits = Object.fromEntries(LANGUAGES.map((language) => [language, new Set()]));
    const reasons = [];
    const selectAll = (languages, file, why) => {
        for (const language of languages) {
            for (const pkg of repo.languages[language].packages) hits[language].add(pkg);
        }
        reasons.push({ file, why });
    };
    for (const file of files) {
        if (IGNORED.some((pattern) => pattern.test(file))) {
            reasons.push({ file, why: 'selects nothing' });
            continue;
        }
        const data = DATA_SOURCES.exec(file);
        if (data) {
            const touched = [];
            for (const language of LANGUAGES) {
                const readers = readersOf(repo, language, data[1]);
                for (const reader of readers) hits[language].add(reader);
                if (readers.length) touched.push(language);
            }
            if (touched.length) {
                reasons.push({ file, why: `${data[1]} data (${touched.join(', ')})` });
                continue;
            }
        }
        if (EVERYTHING.some((pattern) => pattern.test(file))) {
            selectAll(LANGUAGES, file, 'every package');
            continue;
        }
        const wide = LANGUAGES.find((language) =>
            LANGUAGE_WIDE[language].some((pattern) => pattern.test(file)),
        );
        if (wide) {
            selectAll([wide], file, `every ${wide} package`);
            continue;
        }
        const source = SHARED_SOURCES.exec(file);
        if (source) {
            const touched = [];
            for (const language of LANGUAGES) {
                const readers = readersOf(repo, language, source[1]);
                for (const reader of readers) hits[language].add(reader);
                if (readers.length) touched.push(language);
            }
            reasons.push({ file, why: `${source[1]} data (${touched.join(', ')})` });
            continue;
        }
        const pkg = /^packages\/(js|php|python|java)\/([^/]+)\//.exec(file);
        if (pkg) {
            const [, language, dir] = pkg;
            if (repo.languages[language].packages.includes(dir)) {
                hits[language].add(dir);
                reasons.push({ file, why: `${language} ${dir}` });
            } else {
                // Um diretório sem manifesto (um pacote sendo criado ou removido): na dúvida, tudo.
                selectAll([language], file, `every ${language} package (unknown package ${dir})`);
            }
            continue;
        }
        const spec = /^spec\/([^/]+)\.json$/.exec(file);
        if (spec) {
            const touched = [];
            for (const language of LANGUAGES) {
                const readers = readersOf(repo, language, spec[1]);
                for (const reader of readers) hits[language].add(reader);
                if (readers.length) touched.push(language);
            }
            reasons.push({
                file,
                why: touched.length ? `${spec[1]} (${touched.join(', ')})` : 'no package yet',
            });
            continue;
        }
        const schema = /^spec\/schema\/([^/]+)$/.exec(file);
        if (schema) {
            const docs = Object.entries(repo.specSchemas)
                .filter(([, name]) => name === schema[1])
                .map(([doc]) => doc);
            for (const doc of docs) {
                for (const language of LANGUAGES) {
                    for (const reader of readersOf(repo, language, doc)) hits[language].add(reader);
                }
            }
            reasons.push({
                file,
                why: docs.length ? `specs on it: ${docs.join(', ')}` : 'no spec names it',
            });
            continue;
        }
        selectAll(LANGUAGES, file, 'every package (not a known file)');
    }
    return { hits, reasons };
}

/** Acrescenta todo pacote que depende, direta ou indiretamente, de um pacote de `selected`. */
export function withDependents(selected, deps) {
    const result = new Set(selected);
    let grew = true;
    while (grew) {
        grew = false;
        for (const [pkg, requirements] of Object.entries(deps)) {
            if (!result.has(pkg) && requirements.some((dep) => result.has(dep))) {
                result.add(pkg);
                grew = true;
            }
        }
    }
    return result;
}

/** Os irmãos de que um pacote precisa, transitivamente, na ordem de instalação. */
export function installOrder(pkg, deps) {
    const order = [];
    const visit = (name, trail) => {
        if (trail.includes(name)) {
            throw new Error(`Dependency cycle: ${[...trail, name].join(' -> ')}`);
        }
        for (const dep of deps[name] ?? []) visit(dep, [...trail, name]);
        if (!order.includes(name)) order.push(name);
    };
    visit(pkg, []);
    return order.filter((name) => name !== pkg);
}

/** Pacotes afetados por linguagem, dependentes incluídos. */
export function affected(files, repo) {
    const { hits, reasons } = classify(files, repo);
    const packages = {};
    for (const language of LANGUAGES) {
        packages[language] = withDependents(hits[language], repo.languages[language].deps);
    }
    return { packages, reasons };
}

/**
 * Valida o CI_RUNTIMES: por linguagem, as `versions` a testar num pull request e a `primary`
 * (checagens estáticas, testes de mutação e a execução do push); o PHP também diz a versão
 * `style`, que roda o php-cs-fixer (a menor suportada).
 */
export function parseRuntimes(json) {
    const runtimes = JSON.parse(json);
    for (const language of LANGUAGES) {
        const runtime = runtimes[language];
        if (
            !runtime ||
            !Array.isArray(runtime.versions) ||
            runtime.versions.length === 0 ||
            !runtime.versions.includes(runtime.primary)
        ) {
            throw new Error(`CI_RUNTIMES.${language} needs versions and a primary among them`);
        }
    }
    return runtimes;
}

/** Ordena os pacotes como o grafo de dependências, para o `core` vir primeiro na interface. */
function ordered(set, deps) {
    const all = Object.keys(deps).sort();
    const order = [];
    for (const pkg of all) {
        for (const name of [...installOrder(pkg, deps), pkg]) {
            if (!order.includes(name)) order.push(name);
        }
    }
    return order.filter((pkg) => set.has(pkg));
}

/**
 * Monta a matriz de uma linguagem: uma entrada por pacote e versão, com as flags que os passos
 * leem (`checks`: typecheck, lint, paridade; `style`: php-cs-fixer; `mutation`).
 */
export function buildMatrix(language, packages, mutation, allVersions, repo, runtimes) {
    const runtime = runtimes[language];
    const versions = allVersions ? runtime.versions : [runtime.primary];
    const style =
        runtime.style && versions.includes(runtime.style) ? runtime.style : runtime.primary;
    const deps = repo.languages[language].deps;
    const include = [];
    for (const pkg of ordered(packages, deps)) {
        for (const version of versions) {
            const entry = {
                package: pkg,
                [VERSION_KEYS[language]]: version,
                checks: version === runtime.primary,
                mutation: version === runtime.primary && mutation.has(pkg),
            };
            if (language === 'php') entry.style = version === style;
            if (language === 'python') entry.deps = installOrder(pkg, deps).join(' ');
            include.push(entry);
        }
    }
    return { include };
}

/** Tudo de que o workflow precisa para um evento. */
export function plan({ mode, files, mutationFiles, allVersions, repo, runtimes }) {
    const everything = Object.fromEntries(
        LANGUAGES.map((language) => [language, new Set(repo.languages[language].packages)]),
    );
    let packages;
    let mutation;
    let reasons = [];
    let versions;
    if (mode === 'pr') {
        ({ packages, reasons } = affected(files, repo));
        mutation = packages;
        versions = true;
    } else if (mode === 'push') {
        packages = everything;
        if (mutationFiles === null) {
            mutation = everything;
        } else {
            ({ packages: mutation, reasons } = affected(mutationFiles, repo));
        }
        versions = false;
    } else if (mode === 'full') {
        packages = everything;
        mutation = everything;
        versions = allVersions;
    } else {
        throw new Error(`Unknown mode: ${mode}`);
    }
    const matrices = {};
    for (const language of LANGUAGES) {
        matrices[language] = buildMatrix(
            language,
            packages[language],
            mutation[language],
            versions,
            repo,
            runtimes,
        );
    }
    return { matrices, reasons };
}

/** Caminhos que diferem entre duas revisões, com renomeações como uma remoção mais um acréscimo. */
export function changedFiles(root, base, head) {
    const output = execFileSync(
        'git',
        ['diff', '--name-only', '--no-renames', '-z', base, head, '--'],
        { cwd: root, encoding: 'utf8' },
    );
    return output.split('\0').filter(Boolean);
}

function parseArgs(argv) {
    const args = { mode: null, base: '', head: 'HEAD', allVersions: false };
    for (let i = 0; i < argv.length; i++) {
        const arg = argv[i];
        if (arg === '--mode') args.mode = argv[++i];
        else if (arg === '--base') args.base = argv[++i] ?? '';
        else if (arg === '--head') args.head = argv[++i] ?? 'HEAD';
        else if (arg === '--all-versions') args.allVersions = true;
        else throw new Error(`Unknown argument: ${arg}`);
    }
    return args;
}

/** Linhas da tabela de arquivos alterados no resumo do job, para um diff enorme seguir legível. */
const SUMMARY_ROWS = 100;

/** O resumo do job: o que roda, e por quê. */
export function summary(result) {
    const lines = ['## Packages selected for this run', ''];
    for (const language of LANGUAGES) {
        const include = result.matrices[language].include;
        const pkgs = [...new Set(include.map((entry) => entry.package))];
        const mutated = [
            ...new Set(include.filter((entry) => entry.mutation).map((entry) => entry.package)),
        ];
        lines.push(
            `- **${language}**: ${include.length} job(s)` +
                (pkgs.length ? `, ${pkgs.join(', ')}` : '') +
                (mutated.length ? `; mutation: ${mutated.join(', ')}` : ''),
        );
    }
    if (result.reasons.length) {
        const shown = result.reasons.slice(0, SUMMARY_ROWS);
        lines.push('', '| Changed file | Selects |', '| --- | --- |');
        for (const { file, why } of shown) lines.push(`| \`${file}\` | ${why} |`);
        if (result.reasons.length > shown.length) {
            lines.push('', `And ${result.reasons.length - shown.length} more changed file(s).`);
        }
    }
    return lines.join('\n') + '\n';
}

function main() {
    const root = resolve(fileURLToPath(new URL('..', import.meta.url)));
    const args = parseArgs(process.argv.slice(2));
    const runtimes = parseRuntimes(process.env.CI_RUNTIMES ?? '');
    const repo = loadRepo(root);
    let files = [];
    let mutationFiles = null;
    let mode = args.mode;
    try {
        if (mode === 'pr') files = changedFiles(root, args.base, args.head);
        if (mode === 'push' && args.base && !/^0+$/.test(args.base)) {
            mutationFiles = changedFiles(root, args.base, args.head);
        }
    } catch (error) {
        const fallback =
            mode === 'pr' ? 'running every package' : 'every package runs its mutation tests';
        console.log(`::warning::Could not diff ${args.base}..${args.head}: ${fallback}`);
        console.error(error.message);
        if (mode === 'pr') mode = 'full';
        mutationFiles = null;
    }
    const result = plan({
        mode,
        files,
        mutationFiles,
        allVersions: args.allVersions || args.mode === 'pr',
        repo,
        runtimes,
    });
    const outputs = {};
    for (const language of LANGUAGES) {
        outputs[language] = JSON.stringify(result.matrices[language]);
        outputs[`${language}-count`] = String(result.matrices[language].include.length);
    }
    const text = summary(result);
    if (process.env.GITHUB_OUTPUT) {
        appendFileSync(
            process.env.GITHUB_OUTPUT,
            Object.entries(outputs)
                .map(([key, value]) => `${key}=${value}\n`)
                .join(''),
        );
    } else {
        console.log(JSON.stringify(outputs, null, 4));
    }
    if (process.env.GITHUB_STEP_SUMMARY) appendFileSync(process.env.GITHUB_STEP_SUMMARY, text);
    console.log(text);
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
    main();
}
