import { describe, expect, it } from 'vitest';
import * as boleto from '@capibr/boleto';
import * as paymentCardPkg from '@capibr/payment-card';
import * as cep from '@capibr/cep';
import * as certidao from '@capibr/certidao';
import * as chaveNfe from '@capibr/chave-nfe';
import * as cnh from '@capibr/cnh';
import * as cnpj from '@capibr/cnpj';
import * as cns from '@capibr/cns';
import * as bankAccount from '@capibr/bank-account';
import * as cpf from '@capibr/cpf';
import { company, paymentCard, person, vehicle, withSeed } from '@capibr/fake-data';
import * as ie from '@capibr/ie';
import * as pis from '@capibr/pis';
import * as pix from '@capibr/pix';
import * as pixCopiaECola from '@capibr/pix-copia-e-cola';
import * as licensePlate from '@capibr/license-plate';
import * as renavam from '@capibr/renavam';
import * as rg from '@capibr/rg';
import * as phone from '@capibr/phone';
import * as tituloEleitor from '@capibr/titulo-eleitor';
import { findGenerator, GENERATORS, MAX_COUNT } from '../src/generators.js';
import { cli, cliJson } from './helpers.js';

const REFERENCE = '2026-12-23';

/** A saída do `gerar` com `--semente 7`, como uma única string. */
async function seeded(args: string[]): Promise<string> {
    const result = await cli(['gerar', ...args, '--semente', '7']);
    expect(result.err).toBe('');
    expect(result.code).toBe(0);
    return result.out;
}

describe('gerar, the documents', () => {
    it('gives the same document as the package with the same seed', async () => {
        const cases: [string[], () => string][] = [
            [['cpf'], () => cpf.generate()],
            [['cpf', '-f'], () => cpf.generate(true)],
            [['cnpj', '--formatado'], () => cnpj.generate(true)],
            [['cnpj', '--alfanumerico'], () => cnpj.generate(false, true)],
            [['pix'], () => pix.generate('evp')],
            [['pix', '--tipo', 'email'], () => pix.generate('email')],
            [['ie', '--uf', 'mt'], () => ie.generate('MT')],
            [['cnh'], () => cnh.generate()],
            [['renavam'], () => renavam.generate(false)],
            [['renavam', '-f'], () => renavam.generate(true)],
            [['placa', '--antiga', '-f'], () => licensePlate.generate(true, true)],
            [['placa'], () => licensePlate.generate(false, false)],
            [['pis', '-f'], () => pis.generate(true)],
            [['cns', '-f'], () => cns.generate(true)],
            [['titulo-eleitor', '-f'], () => tituloEleitor.generate(true)],
            [['titulo'], () => tituloEleitor.generate(false)],
            [['certidao'], () => certidao.generate()],
            [['cep', '-f'], () => cep.generate(true)],
            [['boleto'], () => boleto.generate('bank', false)],
            [['boleto', '--tipo', 'collection', '-f'], () => boleto.generate('collection', true)],
            [['pix-copia-e-cola'], () => pixCopiaECola.generate('evp')],
            [['brcode', '--tipo', 'cpf'], () => pixCopiaECola.generate('cpf')],
            [['chave-nfe'], () => chaveNfe.generate('55', false, false)],
            [
                ['nfe', '--modelo', '65', '-f', '--alfanumerico'],
                () => chaveNfe.generate('65', true, true),
            ],
            [['telefone'], () => phone.generate('mobile', null, false)],
            [
                ['tel', '--tipo', 'landline', '--ddd', '65', '-f'],
                () => phone.generate('landline', '65', true),
            ],
            [['rg'], () => rg.generate({ cin: false, formatted: false })],
            [['rg', '--cin', '-f'], () => rg.generate({ cin: true, formatted: true })],
        ];
        for (const [args, make] of cases) {
            expect(await seeded(args), args.join(' ')).toBe(`${withSeed(7, make)}\n`);
        }
    });

    it('makes --qtd items, one per line, from one seeded sequence', async () => {
        const expected = withSeed(7, () => [cpf.generate(), cpf.generate(), cpf.generate()]);
        expect(await seeded(['cpf', '--qtd', '3'])).toBe(`${expected.join('\n')}\n`);
        expect(await seeded(['cpf', '-n', '2'])).toBe(`${expected.slice(0, 2).join('\n')}\n`);
    });

    it('draws new data without a seed, every one valid', async () => {
        const { out, code } = await cli(['gerar', 'cpf', '-n', '20']);
        expect(code).toBe(0);
        const values = out.trimEnd().split('\n');
        expect(values).toHaveLength(20);
        expect(values.every((value) => cpf.isValid(value))).toBe(true);
        expect(new Set(values).size).toBeGreaterThan(1);
        expect((await cli(['gerar', 'cpf', '--semente', '-3'])).out).toBe(
            `${withSeed(-3, () => cpf.generate())}\n`,
        );
    });

    it('prints a JSON list, even of one item', async () => {
        expect(await cliJson(['gerar', 'cpf', '-s', '7'])).toEqual([
            withSeed(7, () => cpf.generate()),
        ]);
    });

    it('generates an agency and an account of a supported bank', async () => {
        const made = withSeed(7, () => bankAccount.generate('341', true));
        expect(await seeded(['conta-bancaria', '--banco', '341', '-f'])).toBe(
            `${made.branch} ${made.account}\n`,
        );
        const plain = withSeed(7, () => bankAccount.generate('341', false));
        expect(await seeded(['conta', '--banco', '341'])).toBe(
            `${plain.branch} ${plain.account}\n`,
        );
        expect(await cliJson(['gerar', 'conta', '--banco', '341', '-s', '7'])).toEqual([plain]);
        expect(await cli(['gerar', 'conta', '--banco', '999'])).toEqual({
            code: 2,
            out: '',
            err: `capibr gerar: banco não suportado: 999 (use ${bankAccount.supportedBanks().join(', ')})\n`,
        });
        expect((await cli(['gerar', 'conta'])).err).toBe(
            'capibr gerar: conta-bancaria precisa de --banco (o código COMPE, como 001)\n',
        );
    });

    it('asks for the state of an IE and checks it', async () => {
        expect((await cli(['gerar', 'ie'])).err).toBe(
            'capibr gerar: ie precisa de --uf (a UF do estado)\n',
        );
        expect((await cli(['gerar', 'ie', '--uf', 'ZZ'])).err).toBe(
            'capibr gerar: UF desconhecida: ZZ\n',
        );
    });

    it('checks the choices', async () => {
        expect(await cli(['gerar', 'pix', '--tipo', 'x'])).toEqual({
            code: 2,
            out: '',
            err: 'capibr gerar: valor inválido para --tipo: x (use cpf, cnpj, email, phone, evp)\n',
        });
        expect((await cli(['gerar', 'boleto', '--tipo', 'x'])).err).toBe(
            'capibr gerar: valor inválido para --tipo: x (use bank, collection)\n',
        );
        expect((await cli(['gerar', 'brcode', '--tipo', 'x'])).err).toBe(
            'capibr gerar: valor inválido para --tipo: x (use cpf, cnpj, email, phone, evp)\n',
        );
        expect((await cli(['gerar', 'tel', '--tipo', 'x'])).err).toBe(
            'capibr gerar: valor inválido para --tipo: x (use mobile, landline, satellite, ' +
                'shared_cost, donation, toll_free, premium_rate, emergency, public_utility)\n',
        );
        expect((await cli(['gerar', 'cartao', '--bandeira', 'x'])).err).toBe(
            'capibr gerar: valor inválido para --bandeira: x (use visa, mastercard, amex, elo, hipercard)\n',
        );
    });

    it('generates every kind of phone', async () => {
        for (const type of ['satellite', 'toll_free', 'emergency', 'public_utility']) {
            const out = await seeded(['tel', '--tipo', type]);
            expect(out).toBe(`${withSeed(7, () => phone.generate(type as 'mobile'))}\n`);
        }
    });

    it('reports what the package refuses as an invalid input', async () => {
        expect(await cli(['gerar', 'nfe', '--modelo', '00'])).toEqual({
            code: 2,
            out: '',
            err: 'capibr gerar: entrada inválida (Unknown model: 00)\n',
        });
    });
});

describe('gerar, the records', () => {
    it('generates a person, the same as @capibr/fake-data with the same seed', async () => {
        const options = {
            uf: 'MT',
            pix: 'email',
            formatted: true,
            referenceDate: REFERENCE,
        } as const;
        const p = person({ ...options, seed: 42 });
        const out = (
            await cli([
                'gerar',
                'pessoa',
                '--uf',
                'mt',
                '--pix',
                'email',
                '-f',
                '--referencia',
                REFERENCE,
                '-s',
                '42',
            ])
        ).out;
        expect(out).toBe(
            [
                `nome:              ${p.name}`,
                `sexo:              ${p.sex}`,
                `nascimento:        ${p.birthDate}`,
                `idade:             ${p.age}`,
                `CPF:               ${p.cpf}`,
                `RG:                ${p.rg}`,
                `CNH:               ${p.cnh}`,
                `título de eleitor: ${p.tituloEleitor}`,
                `PIS:               ${p.pis}`,
                `CNS:               ${p.cns}`,
                `UF:                MT`,
                `CEP:               ${p.cep}`,
                `telefone:          ${p.phone}`,
                `celular:           ${p.mobile}`,
                `e-mail:            ${p.email}`,
                `chave PIX:         ${p.email} (email)`,
                '',
            ].join('\n'),
        );
    });

    it('leaves the PIX key out when not asked, and takes the other options', async () => {
        const out = (await cli(['gerar', 'pessoa', '-s', '1', '--referencia', '23/12/2026'])).out;
        expect(out).not.toContain('chave PIX');
        expect(out).toBe(
            (await cli(['gerar', 'pessoa', '-s', '1', '--referencia', REFERENCE])).out,
        );
        const json = (await cliJson([
            'gerar',
            'pessoa',
            '-s',
            '1',
            '--sexo',
            'f',
            '--idade-min',
            '30',
            '--idade-max',
            '30',
            '--referencia',
            REFERENCE,
        ])) as unknown[];
        expect(json).toEqual([
            person({
                seed: 1,
                sex: 'F',
                minAge: 30,
                maxAge: 30,
                referenceDate: REFERENCE,
                formatted: false,
            }),
        ]);
    });

    it('checks the options of a person', async () => {
        expect((await cli(['gerar', 'pessoa', '--sexo', 'x'])).err).toBe(
            'capibr gerar: valor inválido para --sexo: X (use F, M)\n',
        );
        expect((await cli(['gerar', 'pessoa', '--idade-min', '17'])).err).toBe(
            'capibr gerar: --idade-min precisa ser um número inteiro de 18 a 100: 17\n',
        );
        expect((await cli(['gerar', 'pessoa', '--idade-max', '101'])).err).toBe(
            'capibr gerar: --idade-max precisa ser um número inteiro de 18 a 100: 101\n',
        );
        expect((await cli(['gerar', 'pessoa', '--pix', 'cnpj'])).err).toBe(
            'capibr gerar: valor inválido para --pix: cnpj (use cpf, email, phone, evp)\n',
        );
        expect((await cli(['gerar', 'pessoa', '--referencia', '2026'])).err).toBe(
            'capibr gerar: data inválida: 2026 (use aaaa-mm-dd ou dd/mm/aaaa)\n',
        );
        expect(
            (await cli(['gerar', 'pessoa', '--idade-min', '40', '--idade-max', '30'])).code,
        ).toBe(2);
    });

    it('generates several records separated by a blank line', async () => {
        const out = (
            await cli(['gerar', 'veiculo', '-n', '2', '-s', '5', '--referencia', REFERENCE])
        ).out;
        const [a, b] = withSeed(5, () => [
            vehicle({ referenceDate: REFERENCE }),
            vehicle({ referenceDate: REFERENCE }),
        ]);
        const block = (v: typeof a) =>
            `placa:         ${v.licensePlate}\nRENAVAM:       ${v.renavam}\nano do modelo: ${v.modelYear}`;
        expect(out).toBe(`${block(a)}\n\n${block(b)}\n`);
    });

    it('generates a company', async () => {
        const e = company({
            seed: 3,
            uf: 'SP',
            alphanumeric: true,
            formatted: true,
            referenceDate: REFERENCE,
        });
        const out = (
            await cli([
                'g',
                'empresa',
                '-s',
                '3',
                '--uf',
                'SP',
                '--alfanumerico',
                '-f',
                '--referencia',
                REFERENCE,
            ])
        ).out;
        expect(out).toBe(
            [
                `razão social:  ${e.legalName}`,
                `nome fantasia: ${e.tradeName}`,
                `CNPJ:          ${e.cnpj}`,
                `IE:            ${e.ie}`,
                `UF:            SP`,
                `abertura:      ${e.openingDate}`,
                `CEP:           ${e.cep}`,
                `telefone:      ${e.phone}`,
                `e-mail:        ${e.email}`,
                '',
            ].join('\n'),
        );
        expect(await cliJson(['g', 'empresa', '-s', '3', '--referencia', REFERENCE])).toEqual([
            company({ seed: 3, referenceDate: REFERENCE, formatted: false, alphanumeric: false }),
        ]);
    });

    it('generates a vehicle with the old plate', async () => {
        expect(
            await cliJson(['g', 'veiculo', '--antiga', '-f', '-s', '2', '--referencia', REFERENCE]),
        ).toEqual([
            vehicle({ seed: 2, oldPlate: true, formatted: true, referenceDate: REFERENCE }),
        ]);
    });

    it('masks the documents of a record with -f, with or without a reference date', async () => {
        const masked = (await cliJson(['g', 'cartao', '-f', '-s', '9'])) as { number: string }[];
        expect(masked[0]?.number).toBe(paymentCard({ seed: 9, formatted: true }).number);
        expect(masked[0]?.number).toContain(' ');
    });

    it('generates a test card', async () => {
        const c = paymentCard({
            seed: 9,
            brand: 'amex',
            formatted: true,
            referenceDate: REFERENCE,
        });
        expect(
            (
                await cli([
                    'g',
                    'cartao',
                    '--bandeira',
                    'amex',
                    '-f',
                    '-s',
                    '9',
                    '--referencia',
                    REFERENCE,
                ])
            ).out,
        ).toBe(`número:   ${c.number}\nbandeira: amex\nvalidade: ${c.expiry}\n`);
        const visa = paymentCard({ seed: 9, referenceDate: REFERENCE, formatted: false });
        expect(await cliJson(['g', 'cartao', '-s', '9', '--referencia', REFERENCE])).toEqual([
            visa,
        ]);
        expect(paymentCardPkg.isValid(visa.number)).toBe(true);
    });
});

describe('gerar, the usage', () => {
    it('checks --qtd and --semente', async () => {
        expect((await cli(['gerar', 'cpf', '--qtd', '0'])).err).toBe(
            `capibr gerar: --qtd precisa ser um número inteiro de 1 a ${MAX_COUNT}: 0\n`,
        );
        expect((await cli(['gerar', 'cpf', '-n', String(MAX_COUNT + 1)])).code).toBe(2);
        expect((await cli(['gerar', 'cpf', '-n', '1.5'])).code).toBe(2);
        expect((await cli(['gerar', 'cpf', '-n', 'abc'])).code).toBe(2);
        expect((await cli(['gerar', 'cnh', '-n', String(MAX_COUNT)])).out.split('\n')).toHaveLength(
            MAX_COUNT + 1,
        );
        expect((await cli(['gerar', 'cpf', '-s', 'x'])).err).toBe(
            `capibr gerar: --semente precisa ser um número inteiro de -${Number.MAX_SAFE_INTEGER} a ${Number.MAX_SAFE_INTEGER}: x\n`,
        );
        expect((await cli(['gerar', 'cpf', '-s', '9007199254740992'])).code).toBe(2);
        expect((await cli(['gerar', 'cpf', '-s', '-9007199254740992'])).code).toBe(2);
        expect((await cli(['gerar', 'cpf', '-s', String(Number.MAX_SAFE_INTEGER)])).code).toBe(0);
    });

    it('refuses a missing or unknown type, extra words and options of other types', async () => {
        expect(await cli(['gerar'])).toEqual({
            code: 2,
            out: '',
            err: 'capibr gerar: falta o tipo (veja capibr gerar --help)\n',
        });
        expect((await cli(['gerar', 'xyz'])).err).toBe(
            'capibr gerar: tipo desconhecido: xyz (veja capibr gerar --help)\n',
        );
        expect((await cli(['gerar', 'cpf', 'a', 'b'])).err).toBe(
            'capibr gerar: argumento a mais: a b\n',
        );
        expect((await cli(['gerar', 'cpf', '--uf', 'SP'])).err).toBe(
            'capibr gerar: a opção --uf não se aplica a cpf\n',
        );
        expect((await cli(['gerar', 'cpf', '--json', '-n', '1', '-s', '1'])).code).toBe(0);
    });

    it('prints the help', async () => {
        const result = await cli(['gerar', '--help']);
        expect(result.code).toBe(0);
        expect(result.out).toContain('Uso: capibr gerar <tipo> [opções]');
        expect(result.out).toContain(`quantos gerar (1 por padrão, até ${MAX_COUNT})`);
        expect(result.out).toContain(
            '  pessoa            pessoa com documentos coerentes (atalho: person)\n',
        );
        expect(result.out).toContain('  titulo-eleitor    título de eleitor (atalho: titulo)\n');
        expect(result.out).toContain(
            '  pix-copia-e-cola  Pix copia e cola, com --tipo da chave (atalhos: copia-e-cola, brcode)\n',
        );
        expect(result.out).toContain('Saída: 0, ou 2 em erro de uso.');
    });

    it('lists every generator once, findable by name and alias', () => {
        expect(GENERATORS.map((kind) => kind.name)).toEqual([
            'cpf',
            'cnpj',
            'pix',
            'ie',
            'cnh',
            'renavam',
            'placa',
            'pis',
            'cns',
            'titulo-eleitor',
            'certidao',
            'cep',
            'boleto',
            'pix-copia-e-cola',
            'chave-nfe',
            'telefone',
            'rg',
            'conta-bancaria',
            'pessoa',
            'empresa',
            'veiculo',
            'cartao',
        ]);
        for (const kind of GENERATORS) {
            for (const name of [kind.name, ...kind.aliases]) {
                expect(findGenerator(name)).toBe(kind);
            }
        }
    });
});
