import { afterEach, describe, expect, it, vi } from 'vitest';

describe('bin', () => {
    const argv = process.argv;

    afterEach(() => {
        process.argv = argv;
        process.exitCode = undefined;
        vi.restoreAllMocks();
        vi.resetModules();
    });

    it('runs the CLI with the arguments of the process and sets the exit code', async () => {
        const write = vi.spyOn(process.stdout, 'write').mockImplementation(() => true);
        process.argv = ['node', 'capibr', 'extenso', '21'];
        await import('../src/bin.js');
        expect(write).toHaveBeenCalledWith('vinte e um\n');
        expect(process.exitCode).toBe(0);
    });

    it('exits with 2 on a usage error', async () => {
        const write = vi.spyOn(process.stderr, 'write').mockImplementation(() => true);
        process.argv = ['node', 'capibr', 'nada'];
        await import('../src/bin.js');
        expect(write).toHaveBeenCalledWith(
            'capibr: comando desconhecido: nada\nUse capibr --help para ver os comandos.\n',
        );
        expect(process.exitCode).toBe(2);
    });
});
