// Testes do scripts/ci-select.js, rodados pelo job `select` do ci.yml antes de escolher os jobs:
// node --test scripts/*.test.js
import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { mkdtempSync, readdirSync, readFileSync, rmSync, writeFileSync, mkdirSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { describe, it } from 'node:test';
import { fileURLToPath } from 'node:url';

import {
    LANGUAGES,
    VERSION_KEYS,
    affected,
    changedFiles,
    installOrder,
    loadRepo,
    parsePom,
    parsePyproject,
    parseRuntimes,
    specOf,
    plan,
    summary,
    withDependents,
} from './ci-select.js';

const root = join(dirname(fileURLToPath(import.meta.url)), '..');
const repo = loadRepo(root);

// Os runtimes que o ci.yml passa no CI_RUNTIMES, lidos do workflow para os dois nunca divergirem.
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
        assert.deepEqual(repo.languages.js.deps['business-days'], ['holidays']);
        assert.deepEqual(repo.languages.js.deps.holidays, []);
        assert.deepEqual(repo.languages.python.deps.pix, ['cnpj', 'core', 'cpf']);
        assert.deepEqual(repo.languages.python.deps.core, []);
        assert.deepEqual(repo.languages.java.deps.pix, ['cnpj', 'core', 'cpf']);
        assert.deepEqual(repo.languages.java.deps['business-days'], ['holidays']);
        assert.deepEqual(repo.languages.java.deps.core, []);
        assert.deepEqual(
            repo.languages.java.deps['fake-data'],
            repo.languages.js.deps['fake-data'],
        );
    });

    it('finds every package directory', () => {
        assert.ok(all('js').includes('fake-data'));
        // O cli só existe em JS, e o lado PHP do faker é o faker-provider.
        assert.deepEqual(allBut('js', 'cli', 'faker'), allBut('php', 'faker-provider'));
        assert.ok(all('js').includes('faker') && all('php').includes('faker-provider'));
        assert.ok(all('python').includes('cep'));
        assert.ok(!all('python').includes('scripts'), 'packages/python/scripts has no manifest');
        // Java e Python têm todos os pacotes de documento, e nem faker nem cli.
        assert.deepEqual(all('java'), all('python'));
        assert.ok(!all('java').includes('scripts'), 'packages/java/scripts has no pom.xml');
    });

    it('reads the schema each spec names', () => {
        assert.equal(repo.specSchemas.cpf, 'document.schema.json');
        assert.equal(repo.specSchemas.phone, 'phone.schema.json');
    });

    it('maps every spec file to a package of each language that has it', () => {
        const docs = readdirSync(join(root, 'spec'))
            .filter((file) => file.endsWith('.json'))
            .map((file) => file.slice(0, -'.json'.length));
        for (const doc of docs) {
            for (const language of ['js', 'php', ...(doc === 'faker' ? [] : ['python', 'java'])]) {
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

describe('parsePom', () => {
    it('reads the artifactId and every dependency, not the parent, plugins or profiles', () => {
        const parsed = parsePom(`<?xml version="1.0"?>
<!-- <artifactId>not-a-comment</artifactId> -->
<project>
    <parent>
        <groupId>io.github.capibr</groupId>
        <artifactId>capibr-java-parent</artifactId>
        <version>0</version>
    </parent>
    <artifactId>capibr-pix</artifactId>
    <dependencies>
        <dependency>
            <groupId>io.github.capibr</groupId>
            <artifactId>capibr-core</artifactId>
            <version>\${capibr.range}</version>
        </dependency>
        <dependency>
            <groupId>io.github.capibr</groupId>
            <artifactId>capibr-cpf</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
    <build>
        <plugins>
            <plugin>
                <artifactId>maven-surefire-plugin</artifactId>
                <dependencies>
                    <dependency><artifactId>plugin-only</artifactId></dependency>
                </dependencies>
            </plugin>
        </plugins>
    </build>
    <profiles>
        <profile>
            <dependencies>
                <dependency><artifactId>profile-only</artifactId></dependency>
            </dependencies>
        </profile>
    </profiles>
</project>
`);
        assert.equal(parsed.name, 'capibr-pix');
        assert.deepEqual(parsed.requirements, ['capibr-core', 'capibr-cpf']);
    });

    it('gives no name to a POM without an artifactId of its own', () => {
        assert.equal(
            parsePom('<project><parent><artifactId>p</artifactId></parent></project>').name,
            null,
        );
    });
});

describe('selection on a pull request', () => {
    it('a core change selects every package of that language built on core', () => {
        const { packages } = affected(['packages/js/core/src/support/random.ts'], repo);
        assert.deepEqual(
            sorted(packages.js),
            allBut('js', 'banks', 'business-days', 'cfop', 'holidays', 'ncm', 'number-to-words'),
        );
        assert.deepEqual(sorted(packages.php), []);
        assert.deepEqual(sorted(packages.python), []);
        assert.deepEqual(sorted(packages.java), []);
    });

    it('a Java core change selects every Java package built on core, in Java only', () => {
        const { packages } = affected(
            ['packages/java/core/src/main/java/io/github/capibr/core/RandomSource.java'],
            repo,
        );
        assert.deepEqual(
            sorted(packages.java),
            allBut('java', 'banks', 'business-days', 'cfop', 'holidays', 'ncm', 'number-to-words'),
        );
        assert.equal(packages.js.size + packages.php.size + packages.python.size, 0);
    });

    it('a cpf change selects cpf and everything built on it, in that language only', () => {
        const { packages } = affected(['packages/php/cpf/src/Cpf.php'], repo);
        assert.deepEqual(sorted(packages.php), [
            'chave-nfe',
            'cpf',
            'fake-data',
            'faker-provider',
            'pix',
            'pix-copia-e-cola',
            'rg',
        ]);
        assert.deepEqual(sorted(packages.js), []);
    });

    it('a spec file selects that document in every language, with its dependents', () => {
        const { packages } = affected(['spec/cpf.json'], repo);
        const expected = ['chave-nfe', 'cpf', 'fake-data', 'pix', 'pix-copia-e-cola', 'rg'];
        assert.deepEqual(sorted(packages.js), [...expected, 'cli', 'faker'].sort());
        assert.deepEqual(sorted(packages.php), [...expected, 'faker-provider'].sort());
        assert.deepEqual(sorted(packages.python), expected);
        assert.deepEqual(sorted(packages.java), expected);
    });

    it('spec/faker.json selects faker and faker-provider, nothing in Python', () => {
        const { packages } = affected(['spec/faker.json'], repo);
        assert.deepEqual(sorted(packages.js), ['faker']);
        assert.deepEqual(sorted(packages.php), ['faker-provider']);
        assert.equal(packages.python.size + packages.java.size, 0);
        const schema = affected(['spec/schema/faker.schema.json'], repo).packages;
        assert.deepEqual(sorted(schema.php), ['faker-provider']);
    });

    it('a schema selects the documents whose spec names it', () => {
        const { packages } = affected(['spec/schema/phone.schema.json'], repo);
        assert.deepEqual(sorted(packages.js), ['cli', 'fake-data', 'faker', 'phone']);
        const document = affected(['spec/schema/document.schema.json'], repo).packages;
        assert.ok(document.python.has('cep') && document.js.has('cpf'));
        assert.ok(!document.js.has('holidays'));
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
        for (const language of LANGUAGES) {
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

    it('the parent POM, the Maven config and the Java scripts select every Java package', () => {
        for (const file of [
            'packages/java/pom.xml',
            'packages/java/.mvn/jvm.config',
            'packages/java/scripts/GenerateTables.java',
        ]) {
            const { packages } = affected([file], repo);
            assert.deepEqual(sorted(packages.java), [...all('java')].sort(), file);
            assert.equal(packages.js.size + packages.php.size + packages.python.size, 0, file);
        }
    });

    it('the data tables of a JS package select that package in every language', () => {
        const { packages } = affected(['packages/js/ddd/scripts/national-codes.json'], repo);
        for (const language of ['python', 'java']) {
            assert.deepEqual(sorted(packages[language]), ['ddd', 'fake-data', 'phone'], language);
        }
        assert.ok(packages.php.has('ddd') && packages.js.has('cli'));
        // O script gerador em si só existe em JS.
        const script = affected(['packages/js/ddd/scripts/generate.mjs'], repo).packages;
        assert.equal(script.java.size + script.python.size + script.php.size, 0);
    });

    it('the generators and sources under scripts/data select that package in every language', () => {
        const sources = {
            'scripts/data/banks.mjs': 'banks',
            'scripts/data/banks/ParticipantesSTR.csv': 'banks',
            'scripts/data/ibge/generate.py': 'ibge',
            'scripts/data/ibge/RELATORIO_DTB_BRASIL_2025_MUNICIPIOS.csv': 'ibge',
            'scripts/data/ncm.mjs': 'ncm',
            'scripts/data/cfop.py': 'cfop',
        };
        for (const [file, pkg] of Object.entries(sources)) {
            const { packages, reasons } = affected([file], repo);
            for (const language of LANGUAGES) {
                assert.deepEqual(sorted(packages[language]), [pkg], `${file} ${language}`);
            }
            assert.deepEqual(reasons, [{ file, why: `${pkg} data (js, php, python, java)` }]);
        }
        // Um nome que não é pacote não sabe o que lê a tabela: na dúvida, tudo.
        const unknown = affected(['scripts/data/brand-new.mjs'], repo).packages;
        for (const language of LANGUAGES) {
            assert.equal(unknown[language].size, all(language).length, language);
        }
    });

    it('the shared Python scripts select every Python package', () => {
        const { packages } = affected(['packages/python/scripts/mutation.sh'], repo);
        assert.deepEqual(sorted(packages.python), [...all('python')].sort());
        assert.equal(packages.js.size + packages.php.size + packages.java.size, 0);
    });

    it('the CI itself, reasons.json and unknown files select everything', () => {
        for (const file of [
            '.github/workflows/ci.yml',
            'scripts/ci-select.js',
            'spec/schema/reasons.json',
            'some-new-root-file.txt',
        ]) {
            const { packages } = affected([file], repo);
            for (const language of LANGUAGES) {
                assert.equal(packages[language].size, all(language).length, `${file} ${language}`);
            }
        }
    });

    it('a directory with no manifest yet selects every package of its language', () => {
        const { packages } = affected(['packages/js/brand-new/src/index.ts'], repo);
        assert.equal(packages.js.size, all('js').length);
        assert.equal(packages.php.size, 0);
    });

    it('a new package with its manifest selects itself only', () => {
        const withNew = structuredClone(repo);
        withNew.languages.php.packages.push('brand-new');
        withNew.languages.php.deps['brand-new'] = ['core'];
        const { packages } = affected(
            [
                'packages/php/brand-new/composer.json',
                'packages/php/brand-new/src/BrandNew.php',
                'spec/brand-new.json',
            ],
            withNew,
        );
        assert.deepEqual(sorted(packages.php), ['brand-new']);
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
        assert.deepEqual(packagesOf(matrices.python), ['cep', 'fake-data']);
        assert.equal(matrices.java.include.length, 0);
        const cep = matrices.python.include.find((entry) => entry.package === 'cep');
        assert.equal(cep.deps, 'core');
    });
});

describe('the Java matrix', () => {
    it('runs 17, 21 and 25 on a pull request, the gates and PIT on 21 only', () => {
        const { matrices } = pr(['packages/java/cnh/src/main/java/io/github/capibr/cnh/Cnh.java']);
        assert.deepEqual(packagesOf(matrices.java), ['cnh', 'fake-data']);
        assert.deepEqual(runtimes.java.versions, ['17', '21', '25']);
        assert.equal(runtimes.java.primary, '21');
        assert.equal(matrices.java.include.length, 2 * 3);
        for (const entry of matrices.java.include) {
            assert.deepEqual(Object.keys(entry).sort(), ['checks', 'java', 'mutation', 'package']);
            assert.equal(entry.checks, entry.java === '21');
            assert.equal(entry.mutation, entry.java === '21');
        }
    });

    it('runs every Java package on 21 only on a push to main', () => {
        const { matrices } = plan({
            mode: 'push',
            files: [],
            mutationFiles: [
                'packages/java/holidays/src/main/java/io/github/capibr/holidays/Feriados.java',
            ],
            repo,
            runtimes,
        });
        assert.equal(matrices.java.include.length, all('java').length);
        assert.ok(matrices.java.include.every((entry) => entry.java === '21' && entry.checks));
        assert.deepEqual(
            matrices.java.include
                .filter((entry) => entry.mutation)
                .map((entry) => entry.package)
                .sort(),
            ['business-days', 'holidays'],
        );
        assert.equal(matrices.java.include[0].package, 'core');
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
        for (const language of LANGUAGES) {
            const key = VERSION_KEYS[language];
            assert.equal(matrices[language].include.length, all(language).length);
            for (const entry of matrices[language].include) {
                assert.equal(entry[key], runtimes[language].primary);
                assert.equal(entry.checks, true);
                assert.equal(
                    entry.mutation,
                    language === 'js' &&
                        ['cep', 'cli', 'faker', 'fake-data'].includes(entry.package),
                );
            }
        }
        // Com uma versão só, o php-cs-fixer roda nela.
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
        const order = installOrder('fake-data', repo.languages.js.deps);
        assert.equal(order[0], 'core');
        assert.ok(order.indexOf('cpf') < order.indexOf('pix'));
        assert.ok(order.indexOf('ddd') < order.indexOf('phone'));
        assert.ok(!order.includes('fake-data'));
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
            /\*\*js\*\*: 12 job\(s\), cep, fake-data, cli, faker; mutation: cep, fake-data, cli, faker/,
        );
        assert.match(text, /\*\*php\*\*: 0 job\(s\)/);
        assert.match(text, /`README.md` \| selects nothing/);
    });
});
