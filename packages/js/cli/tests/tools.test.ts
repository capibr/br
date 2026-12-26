import { describe, expect, it } from 'vitest';
import { all, byUf } from '@capibr/ddd';
import { addBusinessDays, businessDaysBetween } from '@capibr/business-days';
import { holidays } from '@capibr/holidays';
import { describeDdd } from '../src/commands/ddd.js';
import { cli, cliJson } from './helpers.js';

describe('feriados', () => {
    it('lists the national holidays and optional days off of the year', async () => {
        const result = await cli(['feriados', '2026']);
        expect(result.code).toBe(0);
        const lines = result.out.trimEnd().split('\n');
        expect(lines).toHaveLength(holidays(2026).length);
        expect(lines[0]).toBe('2026-01-01 qui  Confraternização Universal (nacional)');
        expect(lines[1]).toBe('2026-02-16 seg  Carnaval (segunda-feira) (ponto facultativo)');
        expect(lines).toContain('2026-04-21 ter  Tiradentes (nacional)');
        expect(lines).toContain('2026-12-25 sex  Natal (nacional)');
    });

    it('adds the state holidays with --uf, naming the state', async () => {
        const out = (await cli(['feriados', '2026', '--uf', ' sp '])).out;
        expect(out.trimEnd().split('\n')).toHaveLength(holidays(2026, { uf: 'SP' }).length);
        const state = holidays(2026, { uf: 'SP' }).find((h) => h.type === 'state');
        expect(state).toBeDefined();
        expect(out).toContain(
            `${state?.date as string} qui  ${state?.name as string} (estadual, SP)\n`,
        );
    });

    it('names every weekday', async () => {
        let out = '';
        for (const year of ['2026', '2027', '2028']) {
            out += (await cli(['feriados', year])).out;
        }
        for (const day of ['dom', 'seg', 'ter', 'qua', 'qui', 'sex', 'sáb']) {
            expect(out).toContain(` ${day}  `);
        }
        expect(out).toContain('2027-01-01 sex  ');
        expect(out).toContain('2028-01-01 sáb  ');
        expect(out).toContain('2028-12-25 seg  ');
        expect(out).toContain('2027-12-25 sáb  ');
        expect(out).toContain('2026-11-15 dom  ');
    });

    it('prints the list as JSON', async () => {
        expect(await cliJson(['feriados', '2026', '--uf', 'MT'])).toEqual(
            holidays(2026, { uf: 'MT' }),
        );
    });

    it('checks the year and the state', async () => {
        const usage = 'capibr feriados: use capibr feriados <ano> [--uf XX]\n';
        expect(await cli(['feriados'])).toEqual({ code: 2, out: '', err: usage });
        expect((await cli(['feriados', '2026', '2027'])).err).toBe(usage);
        expect((await cli(['feriados', '1949'])).err).toBe(
            'capibr feriados: o ano precisa ser um número inteiro de 1950 a 9999: 1949\n',
        );
        expect((await cli(['feriados', '1950'])).code).toBe(0);
        expect((await cli(['feriados', '9999'])).code).toBe(0);
        expect((await cli(['feriados', '10000'])).code).toBe(2);
        expect((await cli(['feriados', '2026', '--uf', 'XX'])).err).toBe(
            'capibr feriados: UF desconhecida: XX\n',
        );
    });

    it('prints the help', async () => {
        const out = (await cli(['feriados', '--help'])).out;
        expect(out).toContain('Uso: capibr feriados <ano> [opções]');
        expect(out).toContain('Lista os feriados nacionais');
    });
});

describe('dias-uteis', () => {
    it('adds business days, forwards and backwards', async () => {
        expect(await cli(['dias-uteis', 'somar', '2026-12-23', '5'])).toEqual({
            code: 0,
            out: `${addBusinessDays('2026-12-23', 5)}\n`,
            err: '',
        });
        expect((await cli(['du', 'somar', '2026-01-12', '-5'])).out).toBe(
            `${addBusinessDays('2026-01-12', -5)}\n`,
        );
        expect((await cli(['du', 'somar', '23/12/2026', '0'])).out).toBe('2026-12-23\n');
    });

    it('closes on the state holidays and the optional days off when asked', async () => {
        // 2026-11-20 (sexta) é a Consciência Negra, nacional desde 2024; a segunda antes do
        // Carnaval (2026-02-16) é ponto facultativo.
        expect((await cli(['du', 'somar', '2026-02-13', '1'])).out).toBe('2026-02-16\n');
        expect((await cli(['du', 'somar', '2026-02-13', '1', '--facultativos'])).out).toBe(
            `${addBusinessDays('2026-02-13', 1, { optional: true })}\n`,
        );
        const mt = addBusinessDays('2026-04-01', 30, { uf: 'MT' });
        expect((await cli(['du', 'somar', '2026-04-01', '30', '--uf', 'sp'])).out).toBe(
            `${addBusinessDays('2026-04-01', 30, { uf: 'SP' })}\n`,
        );
        expect(mt).toBeDefined();
    });

    it('counts business days between two dates', async () => {
        expect((await cli(['du', 'contar', '2026-12-01', '31/12/2026'])).out).toBe(
            `${businessDaysBetween('2026-12-01', '2026-12-31')}\n`,
        );
        expect(
            (
                await cli([
                    'du',
                    'contar',
                    '2026-01-01',
                    '2026-12-31',
                    '--uf',
                    'SP',
                    '--facultativos',
                ])
            ).out,
        ).toBe(
            `${businessDaysBetween('2026-01-01', '2026-12-31', { uf: 'SP', optional: true })}\n`,
        );
    });

    it('prints JSON', async () => {
        expect(await cliJson(['du', 'somar', '2026-12-23', '5'])).toEqual({
            date: '2026-12-23',
            amount: 5,
            result: addBusinessDays('2026-12-23', 5),
        });
        expect(await cliJson(['du', 'contar', '01/12/2026', '2026-12-31'])).toEqual({
            start: '2026-12-01',
            end: '2026-12-31',
            businessDays: businessDaysBetween('2026-12-01', '2026-12-31'),
        });
    });

    it('checks the action, the dates and the number', async () => {
        const usage =
            'capibr dias-uteis: use capibr dias-uteis somar <data> <n> ou contar <de> <ate>\n';
        expect(await cli(['du'])).toEqual({ code: 2, out: '', err: usage });
        expect((await cli(['du', 'somar', '2026-01-01'])).err).toBe(usage);
        expect((await cli(['du', 'somar', '2026-01-01', '1', '2'])).err).toBe(usage);
        expect((await cli(['du', 'subtrair', '2026-01-01', '1'])).err).toBe(usage);
        expect((await cli(['du', 'somar', 'ontem', '1'])).err).toBe(
            'capibr dias-uteis: data inválida: ontem (use aaaa-mm-dd ou dd/mm/aaaa)\n',
        );
        expect((await cli(['du', 'contar', '2026-01-01', '1/1/2026'])).err).toBe(
            'capibr dias-uteis: data inválida: 1/1/2026 (use aaaa-mm-dd ou dd/mm/aaaa)\n',
        );
        expect((await cli(['du', 'somar', '2026-01-01', 'x'])).err).toBe(
            'capibr dias-uteis: o número de dias precisa ser um número inteiro de -100000 a 100000: x\n',
        );
        expect((await cli(['du', 'somar', '2026-01-01', '100001'])).code).toBe(2);
        expect((await cli(['du', 'somar', '2026-01-01', '-100001'])).code).toBe(2);
        expect((await cli(['du', 'somar', '2026-02-30', '1'])).err).toBe(
            'capibr dias-uteis: entrada inválida (2026-02-30 is not a calendar date.)\n',
        );
        expect((await cli(['du', 'somar', '2026-01-01', '1', '--uf', 'XX'])).err).toBe(
            'capibr dias-uteis: UF desconhecida: XX\n',
        );
    });

    it('prints the help', async () => {
        const out = (await cli(['dias-uteis', '--help'])).out;
        expect(out).toContain('Uso: capibr dias-uteis somar <data> <n> [opções]');
        expect(out).toContain('somar: a data n dias úteis depois');
    });
});

describe('extenso', () => {
    it('writes numbers in words', async () => {
        expect(await cli(['extenso', '1234'])).toEqual({
            code: 0,
            out: 'mil duzentos e trinta e quatro\n',
            err: '',
        });
        expect((await cli(['extenso', '-14'])).out).toBe('menos catorze\n');
        expect((await cli(['extenso', '14', '--quatorze'])).out).toBe('quatorze\n');
        expect((await cli(['extenso', '2', '--feminino'])).out).toBe('duas\n');
    });

    it('writes amounts in reais and ordinals', async () => {
        expect((await cli(['extenso', '1234,56', '--reais'])).out).toBe(
            'mil duzentos e trinta e quatro reais e cinquenta e seis centavos\n',
        );
        expect((await cli(['extenso', '14', '--reais', '--quatorze'])).out).toBe(
            'quatorze reais\n',
        );
        expect((await cli(['extenso', '23', '--ordinal'])).out).toBe('vigésimo terceiro\n');
        expect((await cli(['extenso', '23', '--ordinal', '--feminino'])).out).toBe(
            'vigésima terceira\n',
        );
    });

    it('reads values from the input and gives JSON', async () => {
        expect((await cli(['extenso'], '1\n 2 \n')).out).toBe('um\ndois\n');
        expect(await cliJson(['extenso', '3'])).toEqual({ input: '3', text: 'três' });
        expect(await cliJson(['extenso', '3', '4'])).toEqual([
            { input: '3', text: 'três' },
            { input: '4', text: 'quatro' },
        ]);
        expect(await cliJson(['extenso'], '5\n')).toEqual([{ input: '5', text: 'cinco' }]);
    });

    it('refuses options that do not go together and values it cannot write', async () => {
        const currencyConflict =
            'capibr extenso: --reais não combina com --ordinal nem com --feminino\n';
        expect(await cli(['extenso', '1', '--reais', '--ordinal'])).toEqual({
            code: 2,
            out: '',
            err: currencyConflict,
        });
        expect((await cli(['extenso', '1', '--reais', '--feminino'])).err).toBe(currencyConflict);
        expect((await cli(['extenso', '1', '--ordinal', '--quatorze'])).err).toBe(
            'capibr extenso: --ordinal não combina com --quatorze\n',
        );
        expect((await cli(['extenso', '1.5'])).code).toBe(2);
    });

    it('prints the help', async () => {
        const out = (await cli(['extenso', '--help'])).out;
        expect(out).toContain('Uso: capibr extenso <numero> [opções]');
        expect(out).toContain('Escreve um número inteiro por extenso');
    });
});

describe('ddd', () => {
    it('shows the state and the cities of a code', async () => {
        expect(await cli(['ddd', '65'])).toEqual({
            code: 0,
            out: 'DDD:     65\nUF:      MT\ncidades: Cuiabá, Várzea Grande\n',
            err: '',
        });
        const df = all().find((entry) => entry.ddd === '61');
        expect((await cli(['ddd', '(61)'])).out).toBe(
            `DDD:           61\nUF:            DF\ntambém atende: GO\ncidades:       ${df?.cities.join(', ') as string}\n`,
        );
    });

    it('reports a code not in force, and exits with 1', async () => {
        expect(await cli(['ddd', '20'])).toEqual({ code: 1, out: '20: DDD inválido\n', err: '' });
        expect(await cli(['ddd'], '65\n20\n')).toEqual({
            code: 1,
            out: expect.stringContaining('\n\n20: DDD inválido\n') as string,
            err: '',
        });
        expect((await cli(['ddd'], '65\n66\n')).code).toBe(0);
        expect(await cliJson(['ddd', '20'])).toEqual({ input: '20', info: null });
        expect(await cliJson(['ddd'], '65\n')).toEqual([
            { input: '65', info: all().find((entry) => entry.ddd === '65') },
        ]);
        expect(await cliJson(['ddd', '65', '66'])).toHaveLength(2);
    });

    it('names every other state a code reaches', () => {
        expect(
            describeDdd({ ddd: '99', uf: 'AA', ufs: ['AA', 'BB', 'CC'], cities: ['X', 'Y'] }),
        ).toBe('DDD:           99\nUF:            AA\ntambém atende: BB, CC\ncidades:       X, Y');
    });

    it('lists the codes of a state', async () => {
        expect(await cli(['ddd', '--uf', 'go'])).toEqual({
            code: 0,
            out: `${byUf('GO').join('\n')}\n`,
            err: '',
        });
        expect(await cliJson(['ddd', '--uf', 'MT'])).toEqual(['65', '66']);
        expect((await cli(['ddd', '--uf', 'XX'])).err).toBe('capibr ddd: UF desconhecida: XX\n');
        expect((await cli(['ddd', '65', '--uf', 'MT'])).err).toBe(
            'capibr ddd: use capibr ddd <codigo> ou capibr ddd --uf XX, não os dois\n',
        );
    });

    it('prints the help', async () => {
        const out = (await cli(['ddd', '--help'])).out;
        expect(out).toContain('Uso: capibr ddd <codigo> [opções]');
        expect(out).toContain('Mostra a UF e as principais cidades');
    });
});
