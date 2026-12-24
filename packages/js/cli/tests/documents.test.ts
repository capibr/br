import { describe, expect, it } from 'vitest';
import * as paymentCard from '@capibr/payment-card';
import * as cns from '@capibr/cns';
import * as bankAccount from '@capibr/bank-account';
import * as licensePlate from '@capibr/license-plate';
import { DOCUMENTS, findDocument } from '../src/documents.js';
import { cli, cliJson } from './helpers.js';

describe('validar', () => {
    it('says a value is valid, with what its metadata tells', async () => {
        expect(await cli(['validar', 'cpf', '529.982.247-25'])).toEqual({
            code: 0,
            out: '529.982.247-25: válido (UF ES-RJ)\n',
            err: '',
        });
    });

    it('says why a value is invalid and exits with 1', async () => {
        expect(await cli(['validar', 'cpf', '529.982.247-24'])).toEqual({
            code: 1,
            out: '529.982.247-24: inválido (dígito verificador não confere)\n',
            err: '',
        });
    });

    it('prints "válido" alone when there is no metadata', async () => {
        expect((await cli(['validar', 'cep', '01310-100'])).out).toBe('01310-100: válido\n');
    });

    it('describes every kind of metadata', async () => {
        expect((await cli(['v', 'cnpj', '11.222.333/0001-81'])).out).toBe(
            '11.222.333/0001-81: válido (matriz, numérico)\n',
        );
        expect((await cli(['v', 'cnpj', '11.222.333/0002-62'])).out).toBe(
            '11.222.333/0002-62: válido (filial, numérico)\n',
        );
        expect((await cli(['v', 'pix', 'fulano@example.com'])).out).toBe(
            'fulano@example.com: válido (chave email)\n',
        );
        const plate = licensePlate.generate();
        expect((await cli(['v', 'placa', plate])).out).toBe(`${plate}: válido (padrão mercosul)\n`);
        const card = paymentCard.generate('elo');
        expect((await cli(['v', 'cartao', card])).out).toBe(`${card}: válido (bandeira elo)\n`);
        const health = cns.generate();
        const type = cns.validate(health).meta?.type as string;
        expect((await cli(['v', 'cns', health])).out).toBe(`${health}: válido (tipo ${type})\n`);
    });

    it('tells an alphanumeric CNPJ apart', async () => {
        const out = (await cli(['v', 'cnpj', '12.ABC.345/01DE-35'])).out;
        expect(out).toBe('12.ABC.345/01DE-35: válido (filial, alfanumérico)\n');
    });

    it('validates several values given as arguments, exit 1 when any is invalid', async () => {
        expect(await cli(['validar', 'cpf', '52998224725', '111'])).toEqual({
            code: 1,
            out: '52998224725: válido (UF ES-RJ)\n111: inválido (tamanho errado)\n',
            err: '',
        });
        expect((await cli(['validar', 'cpf', '52998224725', '52998224725'])).code).toBe(0);
    });

    it('reads one value per line from a pipe, skipping blank lines and carriage returns', async () => {
        const result = await cli(['validar', 'cpf'], '52998224725\r\n\n  \n11111111111\n');
        expect(result).toEqual({
            code: 1,
            out: '52998224725: válido (UF ES-RJ)\n11111111111: inválido (sequência que nunca é emitida)\n',
            err: '',
        });
    });

    it('reads the input when the value is -', async () => {
        expect((await cli(['validar', 'cpf', '-'], '52998224725\n')).out).toBe(
            '52998224725: válido (UF ES-RJ)\n',
        );
    });

    it('prints the result as JSON: one object, or a list for several values', async () => {
        expect(await cliJson(['validar', 'cpf', '529.982.247-24'])).toEqual({
            input: '529.982.247-24',
            valid: false,
            reason: 'bad_check_digit',
            normalized: '52998224724',
            meta: null,
        });
        const list = (await cliJson(['validar', 'cep'], '01310100\n')) as unknown[];
        expect(list).toEqual([
            { input: '01310100', valid: true, reason: null, normalized: '01310100', meta: null },
        ]);
        const two = (await cliJson(['validar', 'cep', '01310100', '1'])) as unknown[];
        expect(two).toHaveLength(2);
    });

    it('validates an IE with --uf and asks for it when missing', async () => {
        expect((await cli(['validar', 'ie', '343173196450', '--uf', 'SP'])).out).toBe(
            '343173196450: válido (UF SP)\n',
        );
        expect((await cli(['validar', 'ie', '343173196450', '--uf', ' sp '])).code).toBe(0);
        expect((await cli(['validar', 'ie', '343173196450', '--uf', '35'])).code).toBe(0);
        // O estado é lido como o @capibr/ie o lê: código IBGE com zero à esquerda, só letras ASCII.
        expect((await cli(['validar', 'ie', '7908930932562', '--uf', '031'])).code).toBe(0);
        expect((await cli(['validar', 'ie', '343173196450', '--uf', '\u017fp'])).err).toBe(
            'capibr validar: UF desconhecida: \u017fp\n',
        );
        expect((await cli(['validar', 'ie', '343173196450', '--uf', '33'])).code).toBe(1);
        expect(await cli(['validar', 'ie', '343173196450', '--uf', 'XX'])).toEqual({
            code: 2,
            out: '',
            err: 'capibr validar: UF desconhecida: XX\n',
        });
        expect((await cli(['validar', 'ie', '1', '--uf', '99'])).code).toBe(2);
        expect(await cli(['validar', 'ie', '343173196450'])).toEqual({
            code: 2,
            out: '',
            err: 'capibr validar: ie precisa de --uf (a UF ou o código IBGE do estado)\n',
        });
    });

    it('validates an RG with --uf and a CIN with --cin', async () => {
        expect((await cli(['validar', 'rg', '12.345.678-9', '--uf', 'SP'])).out).toBe(
            '12.345.678-9: válido (UF SP, tipo rg)\n',
        );
        expect((await cli(['validar', 'rg', '12.345.678-9'])).out).toBe(
            '12.345.678-9: válido (tipo rg)\n',
        );
        expect((await cli(['validar', 'rg', '529.982.247-25', '--cin'])).out).toBe(
            '529.982.247-25: válido (tipo cin)\n',
        );
        expect((await cli(['validar', 'rg', '529.982.247-24', '--cin'])).code).toBe(1);
    });

    it('validates an agency and an account with --banco, naming the field at fault', async () => {
        expect(
            await cli(['validar', 'conta-bancaria', '1234-3', '12345678-9', '--banco', '001']),
        ).toEqual({
            code: 0,
            out: '1234-3 12345678-9: válido\n',
            err: '',
        });
        expect((await cli(['v', 'conta', '1234-4', '12345678-9', '--banco', '001'])).out).toBe(
            '1234-4 12345678-9: inválido (agência: dígito verificador não confere)\n',
        );
        expect((await cli(['v', 'conta', '1234-3', '12345678-8', '--banco', '001'])).out).toBe(
            '1234-3 12345678-8: inválido (conta: dígito verificador não confere)\n',
        );
        expect((await cli(['v', 'conta', '1234-3', '12345678-9', '--banco', '999'])).out).toBe(
            '1234-3 12345678-9: inválido (banco: banco não suportado)\n',
        );
    });

    it('reads agency and account pairs from the input', async () => {
        const result = await cli(
            ['v', 'conta', '--banco', '1'],
            '  1234-3 \t 12345678-9 \n1234-3 1\n',
        );
        expect(result.out).toBe(
            '  1234-3 \t 12345678-9 : válido\n1234-3 1: inválido (conta: tamanho errado)\n',
        );
        for (const line of ['1234-3', '1234-3 1234 5678-9']) {
            expect(await cli(['v', 'conta', '--banco', '1'], `${line}\n`)).toEqual({
                code: 2,
                out: '',
                err: `capibr validar: conta-bancaria leva a agência e a conta, separadas por espaço: ${line}\n`,
            });
        }
        expect((await cli(['f', 'conta', '--banco', '1'], '1\n')).code).toBe(2);
        expect((await cli(['l', 'conta'], '1\n')).code).toBe(2);
        expect((await cli(['v', 'conta', '-', '--banco', '1'], '1234-3 12345678-9\n')).code).toBe(
            0,
        );
    });

    it('gives the JSON of conta-bancaria with the field', async () => {
        expect(await cliJson(['v', 'conta', '1234-3', '12345678-9', '--banco', '001'])).toEqual({
            input: '1234-3 12345678-9',
            ...bankAccount.validate('001', '1234-3', '12345678-9'),
        });
    });

    it('rejects a lone agency or extra words', async () => {
        const message =
            'capibr validar: conta-bancaria leva a agência e a conta: <agencia> <conta>\n';
        expect(await cli(['v', 'conta', '1234-3', '--banco', '001'])).toEqual({
            code: 2,
            out: '',
            err: message,
        });
        expect((await cli(['v', 'conta', '1', '2', '3', '--banco', '001'])).err).toBe(message);
    });

    it('asks for --banco', async () => {
        expect((await cli(['v', 'conta', '1234-3', '12345678-9'])).err).toBe(
            'capibr validar: conta-bancaria precisa de --banco (o código COMPE, como 001)\n',
        );
    });

    it('takes the aliases of the types', async () => {
        expect((await cli(['v', 'titulo', '0'])).out).toBe('0: inválido (tamanho errado)\n');
        expect((await cli(['v', 'nfe', '0'])).out).toBe('0: inválido (tamanho errado)\n');
        expect((await cli(['v', 'brcode', 'x'])).code).toBe(1);
        expect((await cli(['v', 'copia-e-cola', 'x'])).code).toBe(1);
        expect((await cli(['v', 'tel', '11987654321'])).out).toBe(
            '11987654321: válido (UF SP, tipo mobile)\n',
        );
    });

    it('fails on an unknown type, a missing type or a missing value', async () => {
        expect(await cli(['validar', 'xyz', '1'])).toEqual({
            code: 2,
            out: '',
            err: 'capibr validar: tipo desconhecido: xyz (veja capibr validar --help)\n',
        });
        expect((await cli(['validar'])).err).toBe(
            'capibr validar: falta o tipo (veja capibr validar --help)\n',
        );
        expect((await cli(['validar', 'cpf'])).err).toBe(
            'capibr validar: falta o valor (passe como argumento, ou - para ler da entrada)\n',
        );
        expect((await cli(['validar', 'cpf'], '\n\n')).err).toBe(
            'capibr validar: a entrada padrão não trouxe nenhum valor\n',
        );
    });

    it('refuses an option the type does not take', async () => {
        expect(await cli(['validar', 'cpf', '1', '--uf', 'SP'])).toEqual({
            code: 2,
            out: '',
            err: 'capibr validar: a opção --uf não se aplica a cpf\n',
        });
        expect((await cli(['validar', 'cpf', '1', '--json', '-h'])).code).toBe(0);
    });

    it('prints the help', async () => {
        const result = await cli(['validar', '--help']);
        expect(result.code).toBe(0);
        expect(result.out).toContain('Uso: capibr validar <tipo> <valor> [opções]');
        expect(result.out).toContain('Valida documentos e diz o motivo');
        expect(result.out).toContain('Saída: 0 quando tudo é válido, 1 quando algum valor');
    });
});

describe('formatar', () => {
    it('applies the mask, one value per line', async () => {
        expect(await cli(['formatar', 'cpf', '52998224725', '11'])).toEqual({
            code: 0,
            out: '529.982.247-25\n11\n',
            err: '',
        });
    });

    it('formats an IE of a state, a phone in E.164 and an RG', async () => {
        expect((await cli(['f', 'ie', '062.307.904/0081', '--uf', 'MG'])).out).toBe(
            '0623079040081\n',
        );
        expect((await cli(['f', 'tel', '11987654321'])).out).toBe('(11) 98765-4321\n');
        expect((await cli(['f', 'tel', '11987654321', '--e164'])).out).toBe('+5511987654321\n');
        expect((await cli(['f', 'rg', '52998224725', '--cin'])).out).toBe('529.982.247-25\n');
        expect((await cli(['f', 'ie', '1'])).code).toBe(2);
    });

    it('formats an agency and an account', async () => {
        expect((await cli(['f', 'conta', '12343', '123456789', '--banco', '001'])).out).toBe(
            '1234-3 12345678-9\n',
        );
    });

    it('prints JSON with the output', async () => {
        expect(await cliJson(['formatar', 'cep', '01310100'])).toEqual({
            input: '01310100',
            output: '01310-100',
        });
    });

    it('prints the help', async () => {
        const out = (await cli(['formatar', '-h'])).out;
        expect(out).toContain('Uso: capibr formatar <tipo> <valor> [opções]');
        expect(out).toContain('Aplica a máscara oficial');
        expect(out).toContain('Saída: 0, ou 2 em erro de uso.');
    });
});

describe('limpar', () => {
    it('removes the mask', async () => {
        expect(await cli(['limpar', 'cnpj', '11.222.333/0001-81'])).toEqual({
            code: 0,
            out: '11222333000181\n',
            err: '',
        });
        expect((await cli(['l', 'ie', '062.307.904/0081'])).out).toBe('0623079040081\n');
        expect((await cli(['l', 'rg', 'MG-12.345.678', '--uf', 'MG'])).out).toBe('MG12345678\n');
        expect((await cli(['l', 'conta', '1234-3', '12345678-9'])).out).toBe('12343 123456789\n');
    });

    it('prints the help', async () => {
        const out = (await cli(['limpar', '--help'])).out;
        expect(out).toContain('Uso: capibr limpar <tipo> <valor> [opções]');
        expect(out).toContain('Tira a máscara e os separadores.');
    });
});

describe('the list of documents', () => {
    it('finds each document by its name and its aliases', () => {
        for (const kind of DOCUMENTS) {
            expect(findDocument(kind.name, 'validar')).toBe(kind);
            for (const alias of kind.aliases) {
                expect(findDocument(alias, 'validar')).toBe(kind);
            }
        }
        expect(DOCUMENTS.map((kind) => kind.name)).toEqual([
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
            'cartao',
            'cep',
            'boleto',
            'pix-copia-e-cola',
            'chave-nfe',
            'telefone',
            'rg',
            'conta-bancaria',
        ]);
    });

    it('names the command in the error', () => {
        expect(() => findDocument('x', 'formatar')).toThrow(
            'tipo desconhecido: x (veja capibr formatar --help)',
        );
    });
});
