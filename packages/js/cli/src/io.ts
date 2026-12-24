import { UsageError } from './args.js';

/** Onde uma execução lê e escreve: os fluxos do processo no binário, substitutos nos testes. */
export interface Io {
    /** Escreve na saída padrão. */
    readonly stdout: (text: string) => void;
    /** Escreve na saída de erro. */
    readonly stderr: (text: string) => void;
    /** `true` quando a entrada padrão é um terminal (nada chega por pipe). */
    readonly stdinIsTTY: boolean;
    /** Lê a entrada padrão inteira. */
    readonly readStdin: () => Promise<string>;
}

/**
 * O que o {@link nodeIo} usa de um fluxo de saída. Os tipos são só estruturais, sem os do Node,
 * para que a API pública não dependa de `@types/node` em quem a consome.
 */
export interface OutputStream {
    /** Escreve um texto no fluxo. */
    write(text: string): unknown;
    /** Recebe os erros do fluxo, como o EPIPE de um pipe fechado. */
    on(event: 'error', listener: (error: Error & { readonly code?: string }) => void): unknown;
}

/** O que o {@link nodeIo} usa da entrada: os pedaços dela, e se ela é um terminal. */
export interface InputStream extends AsyncIterable<unknown> {
    /** `true` quando a entrada é um terminal. */
    readonly isTTY?: boolean;
}

/** Os fluxos padrão de um processo, como o {@link nodeIo} os recebe. */
export interface Streams {
    readonly stdin: InputStream;
    readonly stdout: OutputStream;
    readonly stderr: OutputStream;
}

/** O {@link Io} de um processo: os fluxos padrão dele, por padrão. */
export function nodeIo(streams: Streams = process): Io {
    // Quem lê e para antes do fim (`capibr gerar cpf -n 1000 | head -1`) fecha o pipe: o resto da
    // saída não tem para onde ir, o que não é erro do comando.
    streams.stdout.on('error', (error) => {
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
 * Os valores com que um comando trabalha: os argumentos, ou as linhas da entrada padrão quando
 * o único argumento é `-` ou quando não há argumento e algo chega por pipe. Linhas em branco
 * são puladas e um retorno de carro no fim é descartado. `fromStdin` diz se vieram da entrada.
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
