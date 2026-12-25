// Testes do scripts/release-plan.js, rodados pelo job `select` do ci.yml com os do ci-select:
// node --test scripts/*.test.js
import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { describe, it } from 'node:test';
import { fileURLToPath } from 'node:url';

import {
    CONFIG,
    MANIFEST,
    main,
    parseCreated,
    parseTags,
    releasedPaths,
    tagName,
} from './release-plan.js';

const root = join(dirname(fileURLToPath(import.meta.url)), '..');
const realConfig = JSON.parse(readFileSync(join(root, CONFIG), 'utf8'));
const realManifest = JSON.parse(readFileSync(join(root, MANIFEST), 'utf8'));

const config = {
    packages: {
        'packages/js/core': { component: 'core' },
        'packages/js/cpf': { component: 'cpf' },
        'packages/php/core': { component: 'php-core' },
    },
};
const after = {
    'packages/js/core': '0.1.1',
    'packages/js/cpf': '0.1.1',
    'packages/php/core': '0.1.0',
};
const head = 'a'.repeat(40);
const older = 'b'.repeat(40);
const base = { config, manifest: after, created: [], tags: new Map(), head };

// Um repositório git temporário com o config e o manifesto dados num commit; devolve a pasta e o
// sha do commit.
function tempRepo(manifest) {
    const dir = mkdtempSync(join(tmpdir(), 'release-plan-'));
    const git = (...args) => execFileSync('git', args, { cwd: dir, encoding: 'utf8' }).trim();
    git('init', '-q');
    writeFileSync(join(dir, CONFIG), JSON.stringify(config));
    writeFileSync(join(dir, MANIFEST), JSON.stringify(manifest));
    git('add', '.');
    git('-c', 'user.name=t', '-c', 'user.email=t@example.invalid', 'commit', '-q', '-m', 'm');
    return { dir, sha: git('rev-parse', 'HEAD') };
}

describe('tagName', () => {
    it('joins the component and the version as Release Please tags them', () => {
        assert.equal(tagName('php-cpf', '0.1.1'), 'php-cpf-v0.1.1');
    });
});

describe('parseTags', () => {
    it('maps each tag name, without refs/tags/, to its commit and skips incomplete lines', () => {
        const tags = parseTags(
            `refs/tags/core-v0.1.1 ${head}\n\n  cpf-v0.1.1   ${older} \nlonely\n`,
        );
        assert.deepEqual(
            [...tags],
            [
                ['core-v0.1.1', head],
                ['cpf-v0.1.1', older],
            ],
        );
    });
});

describe('parseCreated', () => {
    it('reads an empty or missing output as no release', () => {
        assert.deepEqual(parseCreated(undefined), []);
        assert.deepEqual(parseCreated('  '), []);
        assert.deepEqual(parseCreated('[]'), []);
    });

    it('reads the JSON array of paths', () => {
        assert.deepEqual(parseCreated('["packages/js/core"]'), ['packages/js/core']);
    });

    it('refuses anything but an array of strings', () => {
        assert.throws(() => parseCreated('{"a":1}'), /JSON array of paths/);
        assert.throws(() => parseCreated('[1]'), /JSON array of paths/);
    });
});

describe('releasedPaths', () => {
    it('keeps what the action created, in config order, and drops unknown paths', () => {
        const paths = releasedPaths({
            ...base,
            created: ['packages/php/core', 'packages/js/core', 'packages/js/nope'],
        });
        assert.deepEqual(paths, ['packages/js/core', 'packages/php/core']);
    });

    it('adds a current version whose tag points at this commit', () => {
        const paths = releasedPaths({ ...base, tags: new Map([['core-v0.1.1', head]]) });
        assert.deepEqual(paths, ['packages/js/core']);
    });

    it('skips a current version without its tag', () => {
        assert.deepEqual(releasedPaths(base), []);
    });

    it('skips a tag that points at another commit, so no other code is ever published', () => {
        const tags = new Map([
            ['core-v0.1.1', older],
            ['php-core-v0.1.0', older],
        ]);
        assert.deepEqual(releasedPaths({ ...base, tags }), []);
    });

    it('skips a tag of another version of the package', () => {
        const tags = new Map([['php-core-v0.1.1', head]]);
        assert.deepEqual(releasedPaths({ ...base, tags }), []);
    });

    it('skips a path the manifest does not list', () => {
        const tags = new Map([['core-v0.1.1', head]]);
        assert.deepEqual(releasedPaths({ ...base, manifest: {}, tags }), []);
    });

    // A primeira tentativa criou 59 dos 119 releases e parou; a segunda criou o resto e a action
    // lista só esse resto. A lista final tem de ter todos os pacotes do pull request agrupado.
    it('recovers every package of a release run that stopped halfway', () => {
        const paths = Object.keys(realConfig.packages);
        const bumped = Object.fromEntries(paths.map((path) => [path, '0.1.1']));
        const tags = new Map(
            paths.map((path) => [tagName(realConfig.packages[path].component, '0.1.1'), head]),
        );
        const result = releasedPaths({
            config: realConfig,
            manifest: bumped,
            created: paths.slice(59),
            tags,
            head,
        });
        assert.equal(result.length, 119);
        assert.deepEqual(result, paths);
    });
});

describe('the real release-please files', () => {
    it('give every package a distinct component and a manifest version', () => {
        const entries = Object.entries(realConfig.packages);
        assert.equal(new Set(entries.map(([, entry]) => entry.component)).size, entries.length);
        assert.deepEqual(Object.keys(realManifest).sort(), entries.map(([path]) => path).sort());
    });
});

describe('main', () => {
    it('writes paths_released to GITHUB_OUTPUT', () => {
        const { dir, sha } = tempRepo(after);
        try {
            writeFileSync(
                join(dir, 'tags.txt'),
                `refs/tags/core-v0.1.1 ${sha}\nrefs/tags/cpf-v0.1.1 ${sha}\nrefs/tags/php-core-v0.1.0 ${older}\n`,
            );
            const output = join(dir, 'output.txt');
            writeFileSync(output, '');
            const paths = main(
                { CREATED: '', TAGS_FILE: join(dir, 'tags.txt'), GITHUB_OUTPUT: output },
                dir,
            );
            assert.deepEqual(paths, ['packages/js/core', 'packages/js/cpf']);
            assert.equal(
                readFileSync(output, 'utf8'),
                'paths_released=["packages/js/core","packages/js/cpf"]\n',
            );
        } finally {
            rmSync(dir, { recursive: true, force: true });
        }
    });

    it('works without a tags file or GITHUB_OUTPUT', () => {
        const { dir } = tempRepo(after);
        try {
            assert.deepEqual(main({ CREATED: '["packages/php/core"]' }, dir), [
                'packages/php/core',
            ]);
        } finally {
            rmSync(dir, { recursive: true, force: true });
        }
    });
});
