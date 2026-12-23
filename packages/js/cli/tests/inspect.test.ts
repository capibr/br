import { describe, expect, it } from 'vitest';
import * as boleto from '@capibr/boleto';
import * as chaveNfe from '@capibr/chave-nfe';
import * as pixCopiaECola from '@capibr/pix-copia-e-cola';
import * as telefone from '@capibr/telefone';
import { cli, cliJson, readSpec, type SpecCase } from './helpers.js';

/** Um boleto bancário de spec/boleto.json: banco 033, vencimento 2028-01-04, R$ 273,71. */
const LINHA = '03399028270335666124357800201014820460000027371';

describe('boleto', () => {
    it('shows what a bank slip carries', async () => {
        const line = boleto.generate('bancario');
        const info = boleto.parse(line) as boleto.BoletoInfo;
        const amount = info.amountInCents as number;
        const reais = String(Math.trunc(amount / 100)).replace(/\B(?=(\d{3})+$)/g, '.');
        expect(await cli(['boleto', line])).toEqual({
            code: 0,
            out: [
                'tipo:             bancário',
                `linha digitável:  ${boleto.format(line)}`,
                `código de barras: ${info.barcode}`,
                `banco:            ${info.bankCode as string}`,
                ...(info.dueDate === null ? [] : [`vencimento:       ${info.dueDate}`]),
                `valor:            R$ ${reais},${String(amount % 100).padStart(2, '0')}`,
                '',
            ].join('\n'),
            err: '',
        });
    });

    it('shows a collection slip with its segment and no due date', async () => {
        const line = '86620000123456700010000000000000000000000000';
        const info = boleto.parse(line) as boleto.BoletoInfo;
        const out = (await cli(['boleto', line])).out;
        expect(out).toContain('tipo:             arrecadação (convênio)\n');
        expect(out).toContain(`linha digitável:  ${boleto.format(info.linhaDigitavel)}\n`);
        expect(out).toContain(`segmento:         ${info.segmentName as string}\n`);
        expect(out).not.toContain('vencimento');
        expect(out).not.toContain('banco:');
        expect(out).toContain('valor:            R$ 12.345,67\n');
        const reference = (await cli(['boleto', '85740000000000012345678901234567890123456789']))
            .out;
        expect(reference).toContain('segmento:         Órgãos Governamentais\n');
        expect(reference).not.toContain('valor');
    });

    it('reports an invalid slip and exits with 1', async () => {
        expect(await cli(['boleto', '123'])).toEqual({
            code: 1,
            out: '123: inválido (tamanho errado)\n',
            err: '',
        });
    });

    it('reads several slips, separated by a blank line, and gives JSON', async () => {
        const out = (await cli(['boleto'], `${LINHA}\n${LINHA}\n`)).out;
        expect(out.split('\n\n')).toHaveLength(2);
        expect(out).toContain('valor:            R$ 273,71\n');
        expect(out).toContain('vencimento:       2028-01-04\n');
        expect(out).toContain('banco:            033\n');
        expect(await cliJson(['boleto', LINHA])).toEqual({
            input: LINHA,
            ...boleto.validate(LINHA),
            info: boleto.parse(LINHA),
        });
        expect(await cliJson(['boleto', '1'])).toEqual({
            input: '1',
            ...boleto.validate('1'),
            info: null,
        });
        expect(await cliJson(['boleto'], '1\n')).toHaveLength(1);
        expect(await cliJson(['boleto', '1', '2'])).toHaveLength(2);
    });

    it('prints the help', async () => {
        const out = (await cli(['boleto', '--help'])).out;
        expect(out).toContain('Uso: capibr boleto <linha digitável ou código de barras>');
        expect(out).toContain('Valida o boleto e mostra o tipo');
        expect(out).toContain('Sem valor, ou com -, lê um valor por linha');
    });
});

describe('pix', () => {
    it('shows a static code with an amount', async () => {
        const code = pixCopiaECola.build({
            key: 'fulano@example.com',
            merchantName: 'FULANO DE TAL',
            merchantCity: 'CUIABA',
            amountInCents: 123450,
            txid: 'PEDIDO42',
            infoAdicional: 'Pedido 42',
            postalCode: '78000000',
            unique: true,
        });
        expect(await cli(['pix', code])).toEqual({
            code: 0,
            out: [
                'tipo:       estático',
                'chave:      fulano@example.com (email)',
                'valor:      R$ 1.234,50',
                'recebedor:  FULANO DE TAL',
                'cidade:     CUIABA',
                'CEP:        78000000',
                'txid:       PEDIDO42',
                'informação: Pedido 42',
                'uso:        único',
                '',
            ].join('\n'),
            err: '',
        });
    });

    it('shows a code without amount nor txid, and whole reais', async () => {
        const free = pixCopiaECola.build({
            key: '+5565999998888',
            merchantName: 'FULANA',
            merchantCity: 'CUIABA',
        });
        expect((await cli(['pix', free])).out).toBe(
            [
                'tipo:      estático',
                'chave:     +5565999998888 (phone)',
                'valor:     livre (quem paga digita)',
                'recebedor: FULANA',
                'cidade:    CUIABA',
                '',
            ].join('\n'),
        );
        const whole = pixCopiaECola.build({
            key: '+5565999998888',
            merchantName: 'FULANA',
            merchantCity: 'CUIABA',
            amountInCents: 700,
        });
        expect((await cli(['pix', whole])).out).toContain('valor:     R$ 7,00\n');
        const tenth = pixCopiaECola.build({
            key: '+5565999998888',
            merchantName: 'FULANA',
            merchantCity: 'CUIABA',
            amountInCents: 1050,
        });
        expect((await cli(['pix', tenth])).out).toContain('valor:     R$ 10,50\n');
    });

    it('shows a dynamic code by its URL', async () => {
        const { cases } = readSpec<{ cases: SpecCase[] }>('pix-copia-e-cola.json');
        const dynamic = cases.find((c) => c.valid && c.meta?.type === 'dynamic')?.input as string;
        const info = pixCopiaECola.parse(dynamic) as pixCopiaECola.PixCopiaEColaInfo;
        const out = (await cli(['pix', dynamic])).out;
        expect(out).toContain('tipo:      dinâmico\n');
        expect(out).toContain(`URL:       ${info.url as string}\n`);
        expect(out).not.toContain('chave:');
    });

    it('reports an invalid code', async () => {
        expect(await cli(['pix', 'abc'])).toEqual({
            code: 1,
            out: 'abc: inválido (formato inválido)\n',
            err: '',
        });
    });

    it('prints the help', async () => {
        const out = (await cli(['pix', '-h'])).out;
        expect(out).toContain('Uso: capibr pix <copia e cola> [opções]');
        expect(out).toContain('mostra a chave, o valor, o recebedor e o txid');
    });
});

describe('nfe', () => {
    it('shows the fields of an access key', async () => {
        const valid = '52060433009911002506550120000007800267301615';
        const info = chaveNfe.parse(valid) as chaveNfe.ChaveNfeInfo;
        const out = (await cli(['nfe', valid])).out;
        expect(out).toBe(
            [
                `modelo:           ${info.modelName} (${info.model})`,
                `UF:               ${info.uf} (${info.ufCode})`,
                `emissão:          ${info.year}-${String(info.month).padStart(2, '0')}`,
                `emitente:         CNPJ ${info.issuer.replace(/^(..)(...)(...)(....)(..)$/, '$1.$2.$3/$4-$5')}`,
                `série:            ${info.series}`,
                `número:           ${info.number}`,
                `forma de emissão: ${info.emissionType}`,
                `código numérico:  ${info.numericCode}`,
                `dígito:           ${info.checkDigit}`,
                '',
            ].join('\n'),
        );
    });

    it('formats a CPF issuer, and shows the site and kind of issuer when present', async () => {
        const { cases } = readSpec<{ cases: SpecCase[] }>('chave-nfe.json');
        const valid = cases.filter((c) => c.valid).map((c) => c.input);
        const byCpf = valid.find((input) => chaveNfe.parse(input)?.issuerType === 'cpf') as string;
        const withSite = valid.find((input) => chaveNfe.parse(input)?.site !== null) as string;
        const withKind = valid.find(
            (input) => chaveNfe.parse(input)?.issuerKind !== null,
        ) as string;
        const cpfInfo = chaveNfe.parse(byCpf) as chaveNfe.ChaveNfeInfo;
        expect((await cli(['nfe', byCpf])).out).toContain(
            `emitente:         CPF ${cpfInfo.issuer.replace(/^(...)(...)(...)(..)$/, '$1.$2.$3-$4')}\n`,
        );
        const siteInfo = chaveNfe.parse(withSite) as chaveNfe.ChaveNfeInfo;
        expect((await cli(['nfe', withSite])).out).toContain(
            `site autorizador: ${siteInfo.site as string}\n`,
        );
        const kindInfo = chaveNfe.parse(withKind) as chaveNfe.ChaveNfeInfo;
        expect((await cli(['nfe', withKind])).out).toContain(
            `tipo de emitente: ${kindInfo.issuerKind as string}\n`,
        );
    });

    it('reports an invalid key', async () => {
        expect(await cli(['nfe', '1'])).toEqual({
            code: 1,
            out: '1: inválido (tamanho errado)\n',
            err: '',
        });
    });

    it('prints the help', async () => {
        const out = (await cli(['nfe', '--help'])).out;
        expect(out).toContain('Uso: capibr nfe <chave de acesso> [opções]');
        expect(out).toContain('Valida a chave de 44 posições');
    });
});

describe('telefone', () => {
    it('shows the kind, the area code and both forms', async () => {
        expect(await cli(['telefone', '(65) 3321-1234'])).toEqual({
            code: 0,
            out: [
                'tipo:     fixo',
                'DDD:      65 (MT)',
                'nacional: (65) 3321-1234',
                'E.164:    +556533211234',
                '',
            ].join('\n'),
            err: '',
        });
    });

    it('names every kind of number in Portuguese', async () => {
        const kinds: [string, string][] = [
            ['mobile', 'celular'],
            ['satellite', 'satélite'],
            ['shared_cost', 'custo compartilhado (0300, 0303)'],
            ['donation', 'doação (0500)'],
            ['toll_free', 'gratuito (0800)'],
            ['premium_rate', 'tarifa especial (0900)'],
            ['emergency', 'emergência'],
            ['public_utility', 'utilidade pública'],
        ];
        for (const [type, name] of kinds) {
            const number = telefone.generate(type as telefone.TelefoneType, '11');
            expect((await cli(['tel', number])).out).toContain(`tipo:     ${name}\n`);
        }
    });

    it('leaves the area code and E.164 out of numbers without one', async () => {
        expect((await cli(['tel', '0800 123 4567'])).out).toBe(
            'tipo:     gratuito (0800)\nnacional: 0800 123 4567\n',
        );
        expect(await cliJson(['tel', '190'])).toEqual({
            input: '190',
            ...telefone.validate('190'),
            info: { type: 'emergency', ddd: null, uf: null, national: '190', e164: null },
        });
    });

    it('reports an invalid number', async () => {
        expect(await cli(['tel', '12'])).toEqual({
            code: 1,
            out: '12: inválido (tamanho errado)\n',
            err: '',
        });
    });

    it('prints the help', async () => {
        const out = (await cli(['telefone', '--help'])).out;
        expect(out).toContain('Uso: capibr telefone <numero> [opções]');
        expect(out).toContain('Valida um telefone e diz o tipo');
    });
});
