// Tests for scripts/ci-select.js, run by the `select` job of ci.yml before it picks the jobs:
// node --test scripts/*.test.js
import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { mkdtempSync, readdirSync, readFileSync, rmSync, writeFileSync, mkdirSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { describe, it } from 'node:test';
import { fileURLToPath } from 'node:url';

import {
    affected,
    changedFiles,
    installOrder,
    loadRepo,
    parsePyproject,
    parseRuntimes,
    specOf,
    plan,
    summary,
    withDependents,
} from './ci-select.js';

const root = join(dirname(fileURLToPath(import.meta.url)), '..');
const repo = loadRepo(root);

// The runtimes ci.yml passes in CI_RUNTIMES, read from the workflow so the two never drift.
const workflow = readFileSync(join(root, '.github/workflows/ci.yml'), 'utf8');
const runtimesJson = /CI_RUNTIMES: >-\n((?:\s+.*\n)+?)\s*\n/.exec(workflow);
assert.ok(runtimesJson, 'ci.yml sets CI_RUNTIMES as a folded block');
const runtimes = parseRuntimes(runtimesJson[1]);

const sorted = (set) => [...set].sort();
const all = (language) => repo.languages[language].packages;
const allBut = (language, ...left) => all(language).filter((pkg) => !left.includes(pkg));
const pr = (files) => plan({ mode: 'pr', files, mutationFiles: null, repo, runtimes });
const packagesOf = (matrix) => [...new Set(matrix.include.map((entry) => entry.package))].sort();

describe('the repository model', () => {
    it('reads the dependencies from each manifest', () => {
        assert.deepEqual(repo.languages.js.deps.pix, ['cnpj', 'core', 'cpf']);
        assert.deepEqual(repo.languages.php.deps['pix-copia-e-cola'], ['core', 'pix']);
        assert.deepEqual(repo.languages.js.deps['dias-uteis'], ['feriados']);
        assert.deepEqual(repo.languages.js.deps.feriados, []);
        assert.deepEqual(repo.languages.python.deps.pix, ['cnpj', 'core', 'cpf']);
        assert.deepEqual(repo.languages.python.deps.core, []);
    });

    it('finds every package directory', () => {
        assert.ok(all('js').includes('gerador'));
        // The cli is JS only, and the PHP side of faker is faker-provider.
        assert.deepEqual(allBut('js', 'cli', 'faker'), allBut('php', 'faker-provider'));
        assert.ok(all('js').includes('faker') && all('php').includes('faker-provider'));
        assert.ok(all('python').includes('cep'));
        assert.ok(!all('python').includes('scripts'), 'packages/python/scripts has no manifest');
    });

    it('reads the schema each spec names', () => {
        assert.equal(repo.specSchemas.cpf, 'document.schema.json');
        assert.equal(repo.specSchemas.telefone, 'telefone.schema.json');
    });

    it('maps every spec file to a package of each language that has it', () => {
        const docs = readdirSync(join(root, 'spec'))
            .filter((file) => file.endsWith('.json'))
            .map((file) => file.slice(0, -'.json'.length));
        for (const doc of docs) {
            for (const language of ['js', 'php']) {
                const readers = all(language).filter((pkg) => specOf(language, pkg) === doc);
                assert.equal(readers.length, 1, `${language} reads spec/${doc}.json`);
            }
        }
        assert.equal(specOf('php', 'faker-provider'), 'faker');
        assert.equal(specOf('js', 'faker'), 'faker');
    });

    it('agrees with the JS workspaces of the root package.json', () => {
        const workspaces = JSON.parse(readFileSync(join(root, 'package.json'), 'utf8')).workspaces;
        assert.deepEqual(
            workspaces.map((path) => path.replace('packages/js/', '')).sort(),
            [...all('js')].sort(),
        );
    });
});

describe('parsePyproject', () => {
    it('reads the name, the dependencies and the dependency groups', () => {
        const parsed = parsePyproject(`
[project]
name = "Capibr_Pix"  # a comment
dependencies = [
    "capibr-core>=0.1.0,<0.2",  # core
    'capibr-cpf[extra]>=0.1; python_version >= "3.10"',
]

[project.optional-dependencies]
cli = ["capibr-cnpj"]

[dependency-groups]
dev = ["pytest>=8.3", { include-group = "lint" }]
lint = [
    "ruff>=0.11",
]

[tool.other]
dependencies = ["not-this-one"]
`);
        assert.equal(parsed.name, 'capibr-pix');
        assert.deepEqual(parsed.requirements, [
            'capibr-core',
            'capibr-cpf',
            'capibr-cnpj',
            'pytest',
            'lint',
            'ruff',
        ]);
    });
});

describe('selection on a pull request', () => {
    it('a core change selects every package of that language built on core', () => {
        const { packages } = affected(['packages/js/core/src/support/random.ts'], repo);
        assert.deepEqual(sorted(packages.js), allBut('js', 'dias-uteis', 'extenso', 'feriados'));
        assert.deepEqual(sorted(packages.php), []);
        assert.deepEqual(sorted(packages.python), []);
    });

    it('a cpf change selects cpf and everything built on it, in that language only', () => {
        const { packages } = affected(['packages/php/cpf/src/Cpf.php'], repo);
        assert.deepEqual(sorted(packages.php), [
            'chave-nfe',
            'cpf',
            'faker-provider',
            'gerador',
            'pix',
            'pix-copia-e-cola',
            'rg',
        ]);
        assert.deepEqual(sorted(packages.js), []);
    });

    it('a spec file selects that document in every language, with its dependents', () => {
        const { packages } = affected(['spec/cpf.json'], repo);
        const expected = ['chave-nfe', 'cpf', 'gerador', 'pix', 'pix-copia-e-cola', 'rg'];
        assert.deepEqual(sorted(packages.js), [...expected, 'cli', 'faker'].sort());
        assert.deepEqual(sorted(packages.php), [...expected, 'faker-provider'].sort());
        assert.deepEqual(sorted(packages.python), expected);
    });

    it('spec/faker.json selects faker and faker-provider, nothing in Python', () => {
        const { packages } = affected(['spec/faker.json'], repo);
        assert.deepEqual(sorted(packages.js), ['faker']);
        assert.deepEqual(sorted(packages.php), ['faker-provider']);
        assert.equal(packages.python.size, 0);
        const schema = affected(['spec/schema/faker.schema.json'], repo).packages;
        assert.deepEqual(sorted(schema.php), ['faker-provider']);
    });

    it('a schema selects the documents whose spec names it', () => {
        const { packages } = affected(['spec/schema/telefone.schema.json'], repo);
        assert.deepEqual(sorted(packages.js), ['cli', 'faker', 'gerador', 'telefone']);
        const document = affected(['spec/schema/document.schema.json'], repo).packages;
        assert.ok(document.python.has('cep') && document.js.has('cpf'));
        assert.ok(!document.js.has('feriados'));
    });

    it('docs, .mnema and the release files select nothing', () => {
        const result = pr([
            'README.md',
            'CONTRIBUTING.md',
            'packages/js/cpf/README.md',
            'packages/php/cnpj/CHANGELOG.md',
            'packages/python/cep/LICENSE',
            '.mnema/tails/abc.jsonl',
            '.github/ISSUE_TEMPLATE/bug.yml',
            '.github/workflows/release.yml',
            'release-please-config.json',
            '.release-please-manifest.json',
            'commitlint.config.js',
            '.prettierrc.json',
        ]);
        for (const language of ['js', 'php', 'python']) {
            assert.deepEqual(result.matrices[language].include, [], language);
        }
    });

    it('the lockfile and the root JS configs select every JS package only', () => {
        for (const file of ['package-lock.json', 'package.json', 'eslint.config.js', '.nvmrc']) {
            const { packages } = affected([file], repo);
            assert.deepEqual(sorted(packages.js), [...all('js')].sort(), file);
            assert.equal(packages.php.size + packages.python.size, 0, file);
        }
    });

    it('the shared Python scripts select every Python package', () => {
        const { packages } = affected(['packages/python/scripts/mutation.sh'], repo);
        assert.deepEqual(sorted(packages.python), [...all('python')].sort());
        assert.equal(packages.js.size + packages.php.size, 0);
    });

    it('the CI itself, reasons.json and unknown files select everything', () => {
        for (const file of [
            '.github/workflows/ci.yml',
            'scripts/ci-select.js',
            'spec/schema/reasons.json',
            'some-new-root-file.txt',
        ]) {
            const { packages } = affected([file], repo);
            for (const language of ['js', 'php', 'python']) {
                assert.equal(packages[language].size, all(language).length, `${file} ${language}`);
            }
        }
    });

    it('a directory with no manifest yet selects every package of its language', () => {
        const { packages } = affected(['packages/js/novo/src/index.ts'], repo);
        assert.equal(packages.js.size, all('js').length);
        assert.equal(packages.php.size, 0);
    });

    it('a new package with its manifest selects itself only', () => {
        const withNew = structuredClone(repo);
        withNew.languages.php.packages.push('novo');
        withNew.languages.php.deps.novo = ['core'];
        const { packages } = affected(
            ['packages/php/novo/composer.json', 'packages/php/novo/src/Novo.php', 'spec/novo.json'],
            withNew,
        );
        assert.deepEqual(sorted(packages.php), ['novo']);
        assert.equal(packages.js.size, 0);
    });

    it('runs every version, with checks and mutation on the primary one only', () => {
        const { matrices } = pr(['packages/php/cpf/src/Cpf.php', 'packages/python/cep/src/x.py']);
        assert.equal(matrices.php.include.length, 7 * runtimes.php.versions.length);
        assert.equal(matrices.js.include.length, 0);
        for (const entry of matrices.php.include) {
            assert.equal(entry.checks, entry.php === runtimes.php.primary);
            assert.equal(entry.mutation, entry.php === runtimes.php.primary);
            assert.equal(entry.style, entry.php === runtimes.php.style);
        }
        assert.deepEqual(packagesOf(matrices.python), ['cep', 'gerador']);
        const cep = matrices.python.include.find((entry) => entry.package === 'cep');
        assert.equal(cep.deps, 'core');
    });
});

describe('selection on a push to main', () => {
    it('tests every package on the primary version, mutating only what the push changed', () => {
        const { matrices } = plan({
            mode: 'push',
            files: [],
            mutationFiles: ['packages/js/cep/src/cep.ts'],
            repo,
            runtimes,
        });
        for (const language of ['js', 'php', 'python']) {
            const key = { js: 'node', php: 'php', python: 'python' }[language];
            assert.equal(matrices[language].include.length, all(language).length);
            for (const entry of matrices[language].include) {
                assert.equal(entry[key], runtimes[language].primary);
                assert.equal(entry.checks, true);
                assert.equal(
                    entry.mutation,
                    language === 'js' && ['cep', 'cli', 'faker', 'gerador'].includes(entry.package),
                );
            }
        }
        // With one version, php-cs-fixer runs on it.
        assert.ok(matrices.php.include.every((entry) => entry.style));
    });

    it('mutates everything when the pushed range is unknown', () => {
        const { matrices } = plan({ mode: 'push', files: [], mutationFiles: null, repo, runtimes });
        assert.ok(matrices.python.include.every((entry) => entry.mutation));
    });

    it('a manual full run can ask for every version', () => {
        const one = plan({ mode: 'full', allVersions: false, repo, runtimes });
        const every = plan({ mode: 'full', allVersions: true, repo, runtimes });
        assert.equal(one.matrices.js.include.length, all('js').length);
        assert.equal(
            every.matrices.js.include.length,
            all('js').length * runtimes.js.versions.length,
        );
    });
});

describe('dependency helpers', () => {
    it('puts the dependencies first, core before the documents', () => {
        const order = installOrder('gerador', repo.languages.js.deps);
        assert.equal(order[0], 'core');
        assert.ok(order.indexOf('cpf') < order.indexOf('pix'));
        assert.ok(order.indexOf('ddd') < order.indexOf('telefone'));
        assert.ok(!order.includes('gerador'));
        assert.deepEqual(installOrder('pix', repo.languages.python.deps), ['core', 'cnpj', 'cpf']);
    });

    it('rejects a cycle', () => {
        assert.throws(() => installOrder('a', { a: ['b'], b: ['a'] }), /cycle/);
    });

    it('follows dependents transitively', () => {
        const deps = { core: [], a: ['core'], b: ['a'], c: [] };
        assert.deepEqual(sorted(withDependents(new Set(['core']), deps)), ['a', 'b', 'core']);
    });

    it('orders the matrix with core first', () => {
        const { matrices } = pr(['packages/js/core/src/index.ts']);
        assert.equal(matrices.js.include[0].package, 'core');
    });
});

describe('parseRuntimes', () => {
    it('needs a primary version among the versions of each language', () => {
        assert.throws(() => parseRuntimes('{}'), /CI_RUNTIMES.js/);
        assert.throws(
            () =>
                parseRuntimes(
                    JSON.stringify({ ...runtimes, php: { versions: ['8.3'], primary: '8.4' } }),
                ),
            /CI_RUNTIMES.php/,
        );
    });
});

describe('changedFiles and summary', () => {
    it('lists added, changed, deleted and both sides of a renamed file', () => {
        const dir = mkdtempSync(join(tmpdir(), 'ci-select-'));
        try {
            const git = (...args) =>
                execFileSync('git', args, { cwd: dir, encoding: 'utf8' }).trim();
            git('init', '-q');
            git('config', 'user.email', 'ci@example.invalid');
            git('config', 'user.name', 'CI');
            mkdirSync(join(dir, 'spec'));
            writeFileSync(join(dir, 'spec/old.json'), '{}');
            writeFileSync(join(dir, 'gone.txt'), 'x');
            writeFileSync(join(dir, 'kept.txt'), 'a');
            git('add', '.');
            git('commit', '-q', '-m', 'one');
            git('mv', 'spec/old.json', 'spec/new.json');
            git('rm', '-q', 'gone.txt');
            writeFileSync(join(dir, 'kept.txt'), 'b');
            writeFileSync(join(dir, 'added file.txt'), 'c');
            git('add', '.');
            git('commit', '-q', '-m', 'two');
            assert.deepEqual(changedFiles(dir, 'HEAD^', 'HEAD').sort(), [
                'added file.txt',
                'gone.txt',
                'kept.txt',
                'spec/new.json',
                'spec/old.json',
            ]);
        } finally {
            rmSync(dir, { recursive: true, force: true });
        }
    });

    it('explains the selection', () => {
        const text = summary(pr(['packages/js/cep/src/cep.ts', 'README.md']));
        assert.match(
            text,
            /\*\*js\*\*: 12 job\(s\), cep, gerador, cli, faker; mutation: cep, gerador, cli, faker/,
        );
        assert.match(text, /\*\*php\*\*: 0 job\(s\)/);
        assert.match(text, /`README.md` \| selects nothing/);
    });
});
