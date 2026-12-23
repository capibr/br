#!/usr/bin/env node
/**
 * Picks the CI jobs a change needs: which packages to test, on which runtime versions, and
 * which of them run the mutation tests. Read by the `select` job of .github/workflows/ci.yml,
 * which feeds the JSON matrices it writes to the JS, PHP, Python and Java jobs.
 *
 * A package is affected when a file under its own directory changed, when its
 * spec/<name>.json or the schema that file names in `$schema` changed, or when a package it
 * depends on is affected (transitively). The dependency graph comes from each package's own
 * manifest (package.json, composer.json, pyproject.toml, pom.xml), so a new package needs no CI
 * edit. The JSON tables in packages/js/<name>/scripts/ are the data source that the other
 * languages' tests compare with too, so they select <name> in every language. Shared files
 * select every package of their language (the root lockfile, the root ESLint config, the Java
 * parent POM) or of every language (this script, ci.yml, spec/schema/reasons.json); Markdown,
 * .mnema/ and the files that no CI job reads select nothing; any other file selects
 * everything, so an unknown file can never skip a test.
 *
 * Modes:
 *   --mode pr --base <rev> --head <rev>    affected packages, every runtime version
 *   --mode push --base <rev> --head <rev>  every package on the primary version only; the
 *                                          mutation tests run for the packages the push
 *                                          affected (for every package when --base is empty
 *                                          or unknown)
 *   --mode full [--all-versions]           every package, mutation tests included
 *
 * The runtime versions come from the CI_RUNTIMES environment variable (JSON, see
 * parseRuntimes). Results go to $GITHUB_OUTPUT and $GITHUB_STEP_SUMMARY when they are set,
 * and to stdout otherwise.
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

/** The matrix key that holds the runtime version, as the job names in ci.yml use it. */
export const VERSION_KEYS = { js: 'node', php: 'php', python: 'python', java: 'java' };

/** Files that no CI job reads, or that only the always-on jobs (Prettier, em dash) read. */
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

/** Files that every package of every language reads, or that drive CI itself. */
const EVERYTHING = [
    /^\.github\/workflows\/ci\.yml$/,
    /^\.github\/actions\//,
    /^scripts\//,
    /^spec\/schema\/reasons\.json$/,
];

/** Files that every package of one language reads. */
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
    // The parent and aggregator POM (plugins, gates, modules), the Maven config of the build
    // and the table generator.
    java: [/^packages\/java\/pom\.xml$/, /^packages\/java\/\.mvn\//, /^packages\/java\/scripts\//],
};

/** The data tables of a JS package, which the tests of every language compare with. */
const SHARED_SOURCES = /^packages\/js\/([^/]+)\/scripts\/[^/]+\.json$/;

/**
 * Packages whose directory is not the name of the spec file they read: the PHP side of `faker`
 * is `packages/php/faker-provider` (AGENTS.md rule 8). Every other package reads
 * spec/<directory>.json, when that file exists.
 */
export const SPEC_ALIASES = { php: { 'faker-provider': 'faker' } };

/** The spec document a package reads: its alias, or its own directory name. */
export function specOf(language, pkg) {
    return SPEC_ALIASES[language]?.[pkg] ?? pkg;
}

/** The packages of one language that read spec/<doc>.json. */
function readersOf(repo, language, doc) {
    return repo.languages[language].packages.filter((pkg) => specOf(language, pkg) === doc);
}

/** PEP 503 name normalization, so `capibr_core` and `Capibr-Core` name the same project. */
export function normalizePythonName(name) {
    return name.toLowerCase().replace(/[-_.]+/g, '-');
}

/**
 * Collects the strings of a TOML array that starts at `text[start]` (the `[`), with nested
 * arrays and inline tables skipped over. Returns the strings and the index after the `]`.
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
 * Reads the project name and every requirement of a pyproject.toml: [project] dependencies,
 * [project.optional-dependencies] and [dependency-groups]. Only what the CI needs, not a
 * TOML parser.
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
        // Skip the lines the array spans.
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

/** The text of every `<tag>...</tag>` element of an XML fragment, in order (no nesting). */
function xmlElements(text, tag) {
    const pattern = new RegExp(`<${tag}(?:\\s[^>]*)?>([\\s\\S]*?)</${tag}>`, 'g');
    return [...text.matchAll(pattern)].map((match) => match[1]);
}

/**
 * Reads the artifactId of a module's pom.xml and the artifactId of every dependency it
 * declares, whatever the scope. The `<parent>` block, the plugins and the profiles are left
 * out, so the parent POM and the build tools never count as a dependency. Only what the CI
 * needs, not an XML parser.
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

/** Name and dependency names of one manifest, by language. */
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
 * Reads the packages of each language and the dependencies between them, plus the schema each
 * spec file names. Packages are directories under packages/<language>/ that hold the
 * language's manifest.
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
 * Maps changed paths to the packages they touch directly. Returns, per language, the set of
 * packages hit, plus the reason for each path, for the job summary.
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
                // A directory with no manifest (a package being added or removed): be safe.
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

/** Adds every package that depends, directly or not, on a package in `selected`. */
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

/** The siblings a package needs, transitively, in install order (dependencies first). */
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

/** Affected packages per language, dependents included. */
export function affected(files, repo) {
    const { hits, reasons } = classify(files, repo);
    const packages = {};
    for (const language of LANGUAGES) {
        packages[language] = withDependents(hits[language], repo.languages[language].deps);
    }
    return { packages, reasons };
}

/**
 * Validates CI_RUNTIMES: per language, the `versions` to test on a pull request and the
 * `primary` one (static checks, mutation tests and the push run); PHP also names the `style`
 * version that runs php-cs-fixer (the lowest supported).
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

/** Orders packages the way the dependency graph does, so `core` comes first in the UI. */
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
 * Builds the matrix of one language: one entry per package and version, with the flags the
 * steps read (`checks`: typecheck, lint, parity; `style`: php-cs-fixer; `mutation`).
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

/** Everything the workflow needs for one event. */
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

/** Paths that differ between two revisions, renames as a delete plus an add. */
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

/** Rows of the changed-file table in the job summary, so a huge diff stays readable. */
const SUMMARY_ROWS = 100;

/** The job summary: what runs, and why. */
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
