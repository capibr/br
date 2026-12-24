import { PassThrough, Readable } from 'node:stream';
import { describe, expect, it } from 'vitest';
import { UsageError } from '../src/args.js';
import { inputs, nodeIo } from '../src/io.js';
import { fakeIo } from './helpers.js';

function streams(stdin: Readable & { isTTY?: boolean }) {
    const stdout = new PassThrough();
    const stderr = new PassThrough();
    const read = (stream: PassThrough) => () => (stream.read() as Buffer | null)?.toString() ?? '';
    return { io: nodeIo({ stdin, stdout, stderr }), stdout, out: read(stdout), err: read(stderr) };
}

describe('nodeIo', () => {
    it('writes to the streams and reads the whole input as text', async () => {
        const accent = Buffer.from('ã');
        const { io, out, err } = streams(
            Readable.from([Buffer.from('a\n'), accent.subarray(0, 1), accent.subarray(1)]),
        );
        io.stdout('saída');
        io.stderr('erro');
        expect(out()).toBe('saída');
        expect(err()).toBe('erro');
        expect(io.stdinIsTTY).toBe(false);
        expect(await io.readStdin()).toBe('a\nã');
    });

    it('knows a terminal', () => {
        const stdin = Object.assign(Readable.from([]), { isTTY: true });
        expect(streams(stdin).io.stdinIsTTY).toBe(true);
    });

    it('ignores a closed pipe on the output, and nothing else', () => {
        const { stdout } = streams(Readable.from([]));
        const pipe = Object.assign(new Error('write EPIPE'), { code: 'EPIPE' });
        expect(() => stdout.emit('error', pipe)).not.toThrow();
        const other = Object.assign(new Error('boom'), { code: 'EIO' });
        expect(() => stdout.emit('error', other)).toThrow(other);
    });

    it('takes any streams of the same shape, not only the ones from Node', async () => {
        const written: string[] = [];
        const output = { write: (text: string) => written.push(text), on: () => undefined };
        const stdin = {
            isTTY: false,
            async *[Symbol.asyncIterator]() {
                yield new TextEncoder().encode('x\n');
            },
        };
        const io = nodeIo({ stdin, stdout: output, stderr: output });
        io.stdout('a');
        io.stderr('b');
        expect(written).toEqual(['a', 'b']);
        expect(await io.readStdin()).toBe('x\n');
    });

    it('uses the process streams by default', () => {
        const io = nodeIo();
        expect(io.stdinIsTTY).toBe(process.stdin.isTTY === true);
    });
});

describe('inputs', () => {
    it('takes the arguments as they are', async () => {
        expect(await inputs([' a ', 'b'], fakeIo('ignored'))).toEqual({
            values: [' a ', 'b'],
            fromStdin: false,
        });
    });

    it('keeps a carriage return inside a line', async () => {
        expect(await inputs([], fakeIo('a\rb\r\n'))).toEqual({ values: ['a\rb'], fromStdin: true });
    });

    it('reads the input when piped or asked with -', async () => {
        expect(await inputs([], fakeIo('a\r\n\nb\n'))).toEqual({
            values: ['a', 'b'],
            fromStdin: true,
        });
        expect(await inputs(['-'], fakeIo(' c \r'))).toEqual({ values: [' c '], fromStdin: true });
        const terminal = { ...fakeIo(), readStdin: () => Promise.resolve('d\n') };
        expect(await inputs(['-'], terminal)).toEqual({ values: ['d'], fromStdin: true });
    });

    it('reads - as a value when there are other arguments', async () => {
        expect(await inputs(['-', 'x'], fakeIo())).toEqual({
            values: ['-', 'x'],
            fromStdin: false,
        });
    });

    it('fails without a value or with an empty input', async () => {
        await expect(inputs([], fakeIo())).rejects.toThrow(
            new UsageError('falta o valor (passe como argumento, ou - para ler da entrada)'),
        );
        await expect(inputs([], fakeIo(' \n\r\n'))).rejects.toThrow(
            new UsageError('a entrada padrão não trouxe nenhum valor'),
        );
    });
});
