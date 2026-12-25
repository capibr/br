#!/usr/bin/env node
/**
 * Decide quais pacotes o .github/workflows/release.yml publica numa execução. Lido pelo job
 * `release-please`, que passa a lista aos jobs de publicação (npm, PyPI, Maven Central e os
 * espelhos PHP).
 *
 * O pull request de release é um só para todos os pacotes (`separate-pull-requests: false` no
 * release-please-config.json), então o merge dele cria até 119 releases numa execução só. A
 * saída `paths_released` da release-please-action lista só os releases criados naquela
 * tentativa: se a criação para no meio (um limite de requisições do GitHub, por exemplo), a
 * nova tentativa pula como duplicados os releases já criados e eles sumiriam da lista. Por isso
 * a lista final junta duas fontes:
 *
 *   1. os caminhos que a action diz ter lançado nesta tentativa;
 *   2. os caminhos cuja versão atual no .release-please-manifest.json já tem a tag
 *      `<componente>-v<versão>` apontando para o commit desta execução (HEAD), isto é, os
 *      lançados pelo merge do pull request de release que é este commit.
 *
 * A fonte 2 cobre a nova tentativa de uma execução que parou no meio e uma execução manual a
 * partir de uma das tags do release; ela nunca pega uma versão cuja tag está noutro commit, então
 * nunca publica um pacote a partir de um código diferente do lançado. Os jobs de publicação pulam
 * a versão que o registro já tem, então repetir uma execução é seguro.
 *
 * Variáveis de ambiente:
 *   CREATED     JSON com os caminhos lançados pela action (`paths_released`); vazio vale [].
 *   TAGS_FILE   arquivo com uma tag por linha: `<ref> <sha do commit>`, com ou sem o prefixo
 *               `refs/tags/` no ref.
 *
 * O resultado (JSON, na ordem do release-please-config.json) vai para $GITHUB_OUTPUT como
 * `paths_released` quando ela está definida, e para a saída padrão sempre.
 */
import { execFileSync } from 'node:child_process';
import { appendFileSync, readFileSync } from 'node:fs';
import { join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

export const MANIFEST = '.release-please-manifest.json';
export const CONFIG = 'release-please-config.json';

/** O nome da tag de um componente, como o Release Please a cria (`include-component-in-tag`). */
export function tagName(component, version) {
    return `${component}-v${version}`;
}

/** Lê a lista de tags (`<ref> <sha>` por linha) como um mapa do nome da tag para o commit. */
export function parseTags(text) {
    const tags = new Map();
    for (const line of text.split('\n')) {
        const [ref, sha] = line.trim().split(/\s+/);
        if (ref && sha) {
            tags.set(ref.replace(/^refs\/tags\//, ''), sha);
        }
    }
    return tags;
}

/** Lê a saída `paths_released` da action; vazia quando ela não criou nenhum release. */
export function parseCreated(text) {
    if (!text || !text.trim()) {
        return [];
    }
    const created = JSON.parse(text);
    if (!Array.isArray(created) || created.some((path) => typeof path !== 'string')) {
        throw new Error(`CREATED must be a JSON array of paths, got: ${text}`);
    }
    return created;
}

/**
 * Os caminhos a publicar, na ordem do release-please-config.json.
 *
 * @param {object} options
 * @param {object} options.config o release-please-config.json
 * @param {Record<string, string>} options.manifest o manifesto deste commit
 * @param {string[]} options.created os caminhos lançados pela action nesta tentativa
 * @param {Map<string, string>} options.tags o commit de cada tag do repositório
 * @param {string} options.head o commit desta execução
 */
export function releasedPaths({ config, manifest, created, tags, head }) {
    const createdSet = new Set(created);
    return Object.entries(config.packages)
        .filter(([path, entry]) => {
            if (createdSet.has(path)) {
                return true;
            }
            const version = manifest[path];
            return Boolean(version) && tags.get(tagName(entry.component, version)) === head;
        })
        .map(([path]) => path);
}

export function main(
    env = process.env,
    root = resolve(fileURLToPath(new URL('..', import.meta.url))),
) {
    const paths = releasedPaths({
        config: JSON.parse(readFileSync(join(root, CONFIG), 'utf8')),
        manifest: JSON.parse(readFileSync(join(root, MANIFEST), 'utf8')),
        created: parseCreated(env.CREATED),
        tags: env.TAGS_FILE ? parseTags(readFileSync(env.TAGS_FILE, 'utf8')) : new Map(),
        head: execFileSync('git', ['rev-parse', 'HEAD'], { cwd: root, encoding: 'utf8' }).trim(),
    });
    const json = JSON.stringify(paths);
    if (env.GITHUB_OUTPUT) {
        appendFileSync(env.GITHUB_OUTPUT, `paths_released=${json}\n`);
    }
    console.log(`${paths.length} package(s) to publish: ${json}`);
    return paths;
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
    main();
}
