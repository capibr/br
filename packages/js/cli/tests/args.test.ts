import { describe, expect, it } from 'vitest';
import {
    choice,
    flag,
    integer,
    isoDate,
    OPTIONS,
    parse,
    text,
    uf,
    UsageError,
} from '../src/args.js';

describe('parse', () => {
    it('reads positionals, flags and options with values, short or long', () => {
        expect(
            parse(['cpf', '-f', '--uf', 'SP', '-n', '3', 'x'], ['formatado', 'uf', 'qtd']),
        ).toEqual({
            positionals: ['cpf', 'x'],
            values: { formatado: true, uf: 'SP', qtd: '3' },
        });
        expect(parse(['--uf=MT'], ['uf'])).toEqual({ positionals: [], values: { uf: 'MT' } });
    });

    it('reads arguments that look like negative numbers as values', () => {
        expect(parse(['somar', '-5', '-s', '-12'], ['semente'])).toEqual({
            positionals: ['somar', '-5'],
            values: { semente: '-12' },
        });
        expect(parse(['--', '-x'], [])).toEqual({ positionals: ['-x'], values: {} });
        expect(() => parse(['--a-1'], [])).toThrow(new UsageError('opção desconhecida: --a-1'));
    });

    it('turns the errors of parseArgs into usage errors in Portuguese', () => {
        expect(() => parse(['--nada'], ['json'])).toThrow(
            new UsageError('opção desconhecida: --nada'),
        );
        expect(() => parse(['-x'], ['json'])).toThrow(new UsageError('opção desconhecida: -x'));
        expect(() => parse(['--uf'], ['uf'])).toThrow(
            new UsageError('a opção --uf precisa de um valor'),
        );
        expect(() => parse(['-n'], ['qtd'])).toThrow(
            new UsageError('a opção -n, --qtd precisa de um valor'),
        );
        expect(() => parse(['--json=1'], ['json'])).toThrow(
            new UsageError('a opção -j, --json não leva valor'),
        );
        expect(() => parse(['--uf', '-x'], ['uf'])).toThrow(
            new UsageError('a opção --uf precisa de um valor'),
        );
    });

    it('declares every option with its type', () => {
        expect(Object.keys(OPTIONS)).toHaveLength(25);
        expect(OPTIONS.json).toEqual({ type: 'boolean', short: 'j' });
        expect(OPTIONS.qtd).toEqual({ type: 'string', short: 'n' });
    });
});

describe('the readers of values', () => {
    it('gives the text of an option and whether a flag was given', () => {
        expect(text({ uf: 'SP' }, 'uf')).toBe('SP');
        expect(text({}, 'uf')).toBeUndefined();
        expect(flag({ json: true }, 'json')).toBe(true);
        expect(flag({}, 'json')).toBe(false);
        expect(flag({ uf: 'true' }, 'uf')).toBe(false);
    });

    it('checks a UF', () => {
        expect(uf(' mt ')).toBe('MT');
        expect(() => uf('XX')).toThrow(new UsageError('UF desconhecida: XX'));
        // Só as letras ASCII mudam de caixa, como nas bibliotecas: 'ſ' não vira 'S'.
        expect(() => uf('\u017fp')).toThrow(new UsageError('UF desconhecida: \u017fp'));
        // Só os caracteres do trim() do PHP saem das pontas: o espaço sem quebra fica.
        expect(uf('\0sp\v')).toBe('SP');
        expect(() => uf('\u00a0sp')).toThrow(new UsageError('UF desconhecida: \u00a0sp'));
        expect(() => uf('s p')).toThrow(new UsageError('UF desconhecida: s p'));
    });

    it('checks a whole number in a range', () => {
        expect(integer('5', '--qtd', 1, 5)).toBe(5);
        expect(integer('1', '--qtd', 1, 5)).toBe(1);
        expect(integer('-3', '--n', -5, 5)).toBe(-3);
        const message = '--qtd precisa ser um número inteiro de 1 a 5: ';
        expect(() => integer('6', '--qtd', 1, 5)).toThrow(new UsageError(`${message}6`));
        expect(() => integer('0', '--qtd', 1, 5)).toThrow(new UsageError(`${message}0`));
        expect(() => integer('2.0', '--qtd', 1, 5)).toThrow(UsageError);
        expect(() => integer(' 2', '--qtd', 1, 5)).toThrow(UsageError);
        expect(() => integer('2 ', '--qtd', 1, 5)).toThrow(UsageError);
        expect(() => integer('', '--qtd', 0, 5)).toThrow(UsageError);
        expect(() => integer('0x2', '--qtd', 0, 5)).toThrow(UsageError);
    });

    it('checks a choice', () => {
        expect(choice('b', '--tipo', ['a', 'b'])).toBe('b');
        expect(() => choice('c', '--tipo', ['a', 'b'])).toThrow(
            new UsageError('valor inválido para --tipo: c (use a, b)'),
        );
    });

    it('reads a date in either form', () => {
        expect(isoDate('2026-12-23')).toBe('2026-12-23');
        expect(isoDate('23/12/2026')).toBe('2026-12-23');
        for (const bad of [
            '2026-1-1',
            '23/12/26',
            'x2026-12-23',
            '2026-12-23x',
            '123/12/2026',
            '23/12/20267',
        ]) {
            expect(() => isoDate(bad)).toThrow(
                new UsageError(`data inválida: ${bad} (use aaaa-mm-dd ou dd/mm/aaaa)`),
            );
        }
    });

    it('names its errors', () => {
        expect(new UsageError('x').name).toBe('UsageError');
    });
});
