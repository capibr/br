import { spawnSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import { describe, expect, it } from 'vitest';

// O binário compilado, como o npm o liga; `npm run build` roda antes dos testes (no CI também).
const BIN = fileURLToPath(new URL('../dist/bin.js', import.meta.url));

function capibr(args: string[], input?: string) {
    const result = spawnSync(process.execPath, [BIN, ...args], {
        encoding: 'utf8',
        ...(input === undefined ? { stdio: ['inherit', 'pipe', 'pipe'] } : { input }),
    });
    return { code: result.status, out: result.stdout, err: result.stderr };
}

describe('the capibr binary, in a process of its own', () => {
    it('validates a value and exits with 0', () => {
        expect(capibr(['validar', 'cpf', '529.982.247-25'])).toEqual({
            code: 0,
            out: '529.982.247-25: válido (UF ES-RJ)\n',
            err: '',
        });
    });

    it('exits with 1 when a piped value is invalid', () => {
        expect(
            capibr(['validar', 'cnpj', '--json'], '11.222.333/0001-81\n11.222.333/0001-80\n'),
        ).toEqual({
            code: 1,
            out: expect.stringContaining('"reason": "bad_check_digit"') as string,
            err: '',
        });
    });

    it('exits with 2 on a usage error', () => {
        expect(capibr(['gerar', 'cpf', '--qtd', '0'])).toEqual({
            code: 2,
            out: '',
            err: 'capibr gerar: --qtd precisa ser um número inteiro de 1 a 10000: 0\n',
        });
    });

    it('prints its version and help', () => {
        expect(capibr(['--version']).out).toMatch(/^\d+\.\d+\.\d+\n$/);
        expect(capibr(['--help']).out).toContain('Uso: capibr <comando>');
    });

    it('stops quietly when the reader closes the pipe early', () => {
        const result = spawnSync(
            '/bin/sh',
            ['-c', `"${process.execPath}" "${BIN}" gerar cnh -n 10000 | head -n 1`],
            { encoding: 'utf8' },
        );
        expect(result.stdout).toMatch(/^\d{11}\n$/);
        expect(result.stderr).toBe('');
    });
});
