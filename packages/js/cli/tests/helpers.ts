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

/** An {@link Io} that keeps what is written and serves `stdin` (piped when given). */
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

/** Runs the CLI in-process with `args` and, when given, `stdin` piped in. */
export async function cli(args: readonly string[], stdin?: string): Promise<Outcome> {
    const io = fakeIo(stdin);
    const code = await run(args, io);
    return { code, out: io.out.join(''), err: io.err.join('') };
}

/** Runs the CLI and parses its standard output as JSON. */
export async function cliJson(args: readonly string[], stdin?: string): Promise<unknown> {
    const { out } = await cli([...args, '--json'], stdin);
    return JSON.parse(out) as unknown;
}

/**
 * Reads `spec/<file>` from the nearest directory up that has it, so that the tests also run
 * from a copy of the package (the Stryker sandbox under `.stryker-tmp/`).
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

/** The cases of a spec file. */
export interface SpecCase {
    readonly input: string;
    readonly valid: boolean;
    readonly details?: Record<string, unknown>;
    readonly meta?: Record<string, unknown>;
}
