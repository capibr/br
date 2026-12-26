import { describe, expect, it } from 'vitest';
import { DOCUMENTS } from '../src/documents.js';
import { GENERATORS } from '../src/generators.js';
import { help } from '../src/help.js';

/** As linhas de um texto de ajuda de `Tipos:` até a linha em branco depois da lista. */
function types(text: string): string {
    const start = text.indexOf('Tipos:\n');
    return text.slice(start, text.indexOf('\n\n', start));
}

describe('help', () => {
    it('lists the documents of validar, formatar and limpar', () => {
        const expected = [
            'Tipos:',
            '  cpf               CPF',
            '  cnpj              CNPJ, numérico ou alfanumérico',
            '  pix               chave PIX (CPF, CNPJ, e-mail, telefone ou aleatória)',
            '  ie                Inscrição Estadual (com --uf)',
            '  cnh               CNH',
            '  renavam           RENAVAM',
            '  placa             placa (Mercosul ou antiga) (atalho: license-plate)',
            '  pis               PIS/PASEP/NIT',
            '  cns               CNS (cartão do SUS)',
            '  titulo-eleitor    título de eleitor (atalho: titulo)',
            '  certidao          matrícula de certidão',
            '  cartao            número de cartão (Luhn) (atalho: payment-card)',
            '  cep               CEP',
            '  boleto            boleto (linha digitável ou código de barras)',
            '  pix-copia-e-cola  Pix copia e cola, o BR Code (atalhos: copia-e-cola, brcode)',
            '  chave-nfe         chave de acesso de NF-e e afins (atalho: nfe)',
            '  telefone          telefone fixo, celular, 0800 ou de utilidade pública (atalhos: tel, phone)',
            '  rg                RG (com --uf), ou CIN (com --cin)',
            '  conta-bancaria    agência e conta, com --banco (atalhos: conta, bank-account)',
        ].join('\n');
        for (const topic of ['validar', 'formatar', 'limpar'] as const) {
            expect(types(help(topic))).toBe(expected);
        }
    });

    it('lists what gerar makes', () => {
        expect(types(help('gerar'))).toBe(
            [
                'Tipos:',
                '  cpf               CPF',
                '  cnpj              CNPJ, com --alfanumerico no formato novo',
                '  pix               chave PIX, com --tipo cpf, cnpj, email, phone, evp',
                '  ie                Inscrição Estadual, com --uf',
                '  cnh               CNH',
                '  renavam           RENAVAM',
                '  placa             placa, com --antiga no padrão antigo (atalho: license-plate)',
                '  pis               PIS/PASEP',
                '  cns               CNS',
                '  titulo-eleitor    título de eleitor (atalho: titulo)',
                '  certidao          matrícula de certidão',
                '  cep               CEP',
                '  boleto            boleto, com --tipo bank, collection',
                '  pix-copia-e-cola  Pix copia e cola, com --tipo da chave (atalhos: copia-e-cola, brcode)',
                '  chave-nfe         chave de acesso, com --modelo (atalho: nfe)',
                '  telefone          telefone, com --tipo e --ddd (atalhos: tel, phone)',
                '  rg                RG, ou CIN com --cin',
                '  conta-bancaria    agência e conta, com --banco (atalhos: conta, bank-account)',
                '  pessoa            pessoa com documentos coerentes (atalho: person)',
                '  empresa           empresa com CNPJ, IE e endereço da mesma UF (atalho: company)',
                '  veiculo           veículo com placa, RENAVAM e ano (atalho: vehicle)',
                '  cartao            cartão de teste com bandeira e validade (atalho: payment-card)',
            ].join('\n'),
        );
    });

    it('names the supported banks', () => {
        expect(help('validar')).toContain(
            '  --banco <codigo>   conta-bancaria: código COMPE do banco (001, 033, 237, 341)\n',
        );
        expect(help('gerar')).toContain(
            '  --banco <codigo>       conta-bancaria (001, 033, 237, 341)\n',
        );
    });

    it('gives each document and generator the options and aliases it takes', () => {
        expect(
            Object.fromEntries(DOCUMENTS.map((kind) => [kind.name, [kind.options, kind.aliases]])),
        ).toEqual({
            cpf: [[], []],
            cnpj: [[], []],
            pix: [[], []],
            ie: [['uf'], []],
            cnh: [[], []],
            renavam: [[], []],
            placa: [[], ['license-plate']],
            pis: [[], []],
            cns: [[], []],
            'titulo-eleitor': [[], ['titulo']],
            certidao: [[], []],
            cartao: [[], ['payment-card']],
            cep: [[], []],
            boleto: [[], []],
            'pix-copia-e-cola': [[], ['copia-e-cola', 'brcode']],
            'chave-nfe': [[], ['nfe']],
            telefone: [['e164'], ['tel', 'phone']],
            rg: [['uf', 'cin'], []],
            'conta-bancaria': [['banco'], ['conta', 'bank-account']],
        });
        expect(
            Object.fromEntries(GENERATORS.map((kind) => [kind.name, [kind.options, kind.aliases]])),
        ).toEqual({
            cpf: [['formatado'], []],
            cnpj: [['formatado', 'alfanumerico'], []],
            pix: [['tipo'], []],
            ie: [['uf'], []],
            cnh: [[], []],
            renavam: [['formatado'], []],
            placa: [['formatado', 'antiga'], ['license-plate']],
            pis: [['formatado'], []],
            cns: [['formatado'], []],
            'titulo-eleitor': [['formatado'], ['titulo']],
            certidao: [[], []],
            cep: [['formatado'], []],
            boleto: [['tipo', 'formatado'], []],
            'pix-copia-e-cola': [['tipo'], ['copia-e-cola', 'brcode']],
            'chave-nfe': [['modelo', 'formatado', 'alfanumerico'], ['nfe']],
            telefone: [
                ['tipo', 'ddd', 'formatado'],
                ['tel', 'phone'],
            ],
            rg: [['cin', 'formatado'], []],
            'conta-bancaria': [
                ['banco', 'formatado'],
                ['conta', 'bank-account'],
            ],
            pessoa: [
                ['uf', 'sexo', 'idade-min', 'idade-max', 'pix', 'formatado', 'referencia'],
                ['person'],
            ],
            empresa: [['uf', 'alfanumerico', 'formatado', 'referencia'], ['company']],
            veiculo: [['antiga', 'formatado', 'referencia'], ['vehicle']],
            cartao: [['bandeira', 'formatado', 'referencia'], ['payment-card']],
        });
    });
});
