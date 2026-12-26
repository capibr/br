import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { run } from '../src/cli.js';
import type { Io } from '../src/io.js';

export interface Outcome {
    readonly code: number;
    readonly out: string;
    readonly err: string;
}

/** Um {@link Io} que guarda o que é escrito e serve `stdin` (por pipe, quando dado). */
export function fakeIo(stdin?: string): Io & { out: string[]; err: string[] } {
    const out: string[] = [];
    const err: string[] = [];
    return {
        out,
        err,
        stdout: (text) => void out.push(text),
        stderr: (text) => void err.push(text),
        stdinIsTTY: stdin === undefined,
        readStdin: () => Promise.resolve(stdin ?? ''),
    };
}

/** Roda a CLI no mesmo processo com `args` e, quando dado, `stdin` por pipe. */
export async function cli(args: readonly string[], stdin?: string): Promise<Outcome> {
    const io = fakeIo(stdin);
    const code = await run(args, io);
    return { code, out: io.out.join(''), err: io.err.join('') };
}

/** Roda a CLI e lê a saída padrão como JSON. */
export async function cliJson(args: readonly string[], stdin?: string): Promise<unknown> {
    const { out } = await cli([...args, '--json'], stdin);
    return JSON.parse(out) as unknown;
}

/**
 * Lê `spec/<file>` do diretório mais próximo acima que o tenha, para que os testes rodem também
 * de uma cópia do pacote (a sandbox do Stryker em `.stryker-tmp/`).
 */
export function readSpec<T>(file: string): T {
    let dir = dirname(fileURLToPath(import.meta.url));
    for (;;) {
        const candidate = join(dir, 'spec', file);
        if (existsSync(candidate)) {
            return JSON.parse(readFileSync(candidate, 'utf8')) as T;
        }
        const parent = dirname(dir);
        if (parent === dir) {
            throw new Error(`spec/${file} not found`);
        }
        dir = parent;
    }
}

/** Os casos de um arquivo do spec. */
export interface SpecCase {
    readonly input: string;
    readonly valid: boolean;
    readonly details?: Record<string, unknown>;
    readonly meta?: Record<string, unknown>;
}
