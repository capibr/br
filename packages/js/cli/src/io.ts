import { UsageError } from './args.js';

/** Where a run reads and writes: the process streams in the binary, fakes in the tests. */
export interface Io {
    /** Writes to standard output. */
    readonly stdout: (text: string) => void;
    /** Writes to standard error. */
    readonly stderr: (text: string) => void;
    /** True when standard input is a terminal (nothing piped in). */
    readonly stdinIsTTY: boolean;
    /** Reads the whole of standard input. */
    readonly readStdin: () => Promise<string>;
}

interface Streams {
    readonly stdin: NodeJS.ReadableStream & { readonly isTTY?: boolean };
    readonly stdout: NodeJS.WritableStream;
    readonly stderr: NodeJS.WritableStream;
}

/** The {@link Io} of a process: its standard streams by default. */
export function nodeIo(streams: Streams = process): Io {
    // A reader that stops early (`capibr gerar cpf -n 1000 | head -1`) closes the pipe: the
    // rest of the output has nowhere to go, which is not an error of the command.
    streams.stdout.on('error', (error: NodeJS.ErrnoException) => {
        if (error.code !== 'EPIPE') {
            throw error;
        }
    });
    return {
        stdout: (text) => void streams.stdout.write(text),
        stderr: (text) => void streams.stderr.write(text),
        stdinIsTTY: streams.stdin.isTTY === true,
        readStdin: async () => {
            const chunks: Uint8Array[] = [];
            for await (const chunk of streams.stdin) {
                chunks.push(chunk as Uint8Array);
            }
            return new TextDecoder().decode(Buffer.concat(chunks));
        },
    };
}

/**
 * The values a command works on: the arguments, or the lines of standard input when the only
 * argument is `-` or when there is none and something is piped in. Blank lines are skipped and
 * a trailing carriage return is dropped. `fromStdin` tells whether they came from the input.
 */
export async function inputs(
    args: readonly string[],
    io: Io,
): Promise<{ readonly values: string[]; readonly fromStdin: boolean }> {
    const piped = args.length === 0 && !io.stdinIsTTY;
    if (!piped && !(args.length === 1 && args[0] === '-')) {
        if (args.length === 0) {
            throw new UsageError('falta o valor (passe como argumento, ou - para ler da entrada)');
        }
        return { values: [...args], fromStdin: false };
    }
    const values = (await io.readStdin())
        .split('\n')
        .map((line) => line.replace(/\r$/, ''))
        .filter((line) => line.trim() !== '');
    if (values.length === 0) {
        throw new UsageError('a entrada padrão não trouxe nenhum valor');
    }
    return { values, fromStdin: true };
}
