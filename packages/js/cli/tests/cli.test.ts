import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';
import { run, version } from '../src/cli.js';
import { cli, fakeIo } from './helpers.js';

const pkg = JSON.parse(readFileSync(new URL('../package.json', import.meta.url), 'utf8')) as {
    version: string;
};

describe('run', () => {
    it('prints the help on stderr and exits with 2 when called with nothing', async () => {
        const result = await cli([]);
        expect(result.code).toBe(2);
        expect(result.out).toBe('');
        expect(result.err).toContain('Uso: capibr <comando> [argumentos] [opções]');
    });

    it('prints the help with -h and --help', async () => {
        for (const option of ['-h', '--help']) {
            const result = await cli([option]);
            expect(result.code).toBe(0);
            expect(result.err).toBe('');
            expect(result.out).toContain('Uso: capibr <comando> [argumentos] [opções]');
            expect(result.out).toContain('Documentos brasileiros na linha de comando');
            expect(result.out).toContain('  validar, v      valida um documento');
            expect(result.out).toContain('  -v, --version   mostra a versão');
            expect(result.out).toContain('Saída: 0 quando tudo é válido');
        }
    });

    it('prints the version of the package', async () => {
        expect(version()).toBe(pkg.version);
        for (const option of ['-v', '--version']) {
            expect(await cli([option])).toEqual({ code: 0, out: `${pkg.version}\n`, err: '' });
        }
    });

    it('runs each command by its name and its alias', async () => {
        const commands: [string[], string][] = [
            [['validar', 'cpf', '52998224725'], '52998224725: válido (UF ES-RJ)\n'],
            [['v', 'cpf', '52998224725'], '52998224725: válido (UF ES-RJ)\n'],
            [['formatar', 'cpf', '52998224725'], '529.982.247-25\n'],
            [['f', 'cpf', '52998224725'], '529.982.247-25\n'],
            [['limpar', 'cpf', '529.982.247-25'], '52998224725\n'],
            [['l', 'cpf', '529.982.247-25'], '52998224725\n'],
            [['gerar', 'cep', '-s', '1'], ''],
            [['g', 'cep', '-s', '1'], ''],
            [['dias-uteis', 'somar', '2026-12-21', '1'], '2026-12-22\n'],
            [['du', 'somar', '2026-12-21', '1'], '2026-12-22\n'],
            [['extenso', '1'], 'um\n'],
            [['ddd', '66'], 'DDD:     66\nUF:      MT\n'],
            [['telefone', '190'], 'tipo:     emergência\n'],
            [['tel', '190'], 'tipo:     emergência\n'],
            [['feriados', '2026'], '2026-01-01 qui  Confraternização Universal (nacional)\n'],
            [['boleto', '1'], '1: inválido (tamanho errado)\n'],
            [['pix', 'x'], 'x: inválido (formato inválido)\n'],
            [['nfe', '1'], '1: inválido (tamanho errado)\n'],
        ];
        for (const [args, start] of commands) {
            const result = await cli(args);
            expect(result.err, args.join(' ')).toBe('');
            expect(result.out.startsWith(start), args.join(' ')).toBe(true);
        }
        expect((await cli(['gerar', 'cep', '-s', '1'])).out).toBe(
            (await cli(['g', 'cep', '-s', '1'])).out,
        );
    });

    it('rejects an unknown command, even one named like an object property', async () => {
        for (const name of ['xyz', 'toString', 'constructor', '__proto__', '-x']) {
            expect(await cli([name])).toEqual({
                code: 2,
                out: '',
                err: `capibr: comando desconhecido: ${name}\nUse capibr --help para ver os comandos.\n`,
            });
        }
    });

    it('names the command in a usage error, with the alias resolved', async () => {
        expect((await cli(['v'])).err).toBe(
            'capibr validar: falta o tipo (veja capibr validar --help)\n',
        );
        expect((await cli(['validar', '--nada'])).err).toBe(
            'capibr validar: opção desconhecida: --nada\n',
        );
    });

    it('reports what a package refuses as an invalid input, with exit 2', async () => {
        expect(await cli(['extenso', 'abc'])).toEqual({
            code: 2,
            out: '',
            err: expect.stringMatching(/^capibr extenso: entrada inválida \(.+\)\n$/) as string,
        });
    });

    it('takes an io of its own', async () => {
        const io = fakeIo();
        expect(await run(['extenso', '2'], io)).toBe(0);
        expect(io.out).toEqual(['dois\n']);
        expect(io.err).toEqual([]);
    });
});
