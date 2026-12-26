import type { DocumentMeta } from '@capibr/core';
import * as boleto from '@capibr/boleto';
import * as paymentCard from '@capibr/payment-card';
import * as cep from '@capibr/cep';
import * as certidao from '@capibr/certidao';
import * as chaveNfe from '@capibr/chave-nfe';
import * as cnh from '@capibr/cnh';
import * as cnpj from '@capibr/cnpj';
import * as cns from '@capibr/cns';
import * as bankAccount from '@capibr/bank-account';
import * as cpf from '@capibr/cpf';
import * as ie from '@capibr/ie';
import * as pis from '@capibr/pis';
import * as pix from '@capibr/pix';
import * as pixCopiaECola from '@capibr/pix-copia-e-cola';
import * as licensePlate from '@capibr/license-plate';
import * as renavam from '@capibr/renavam';
import * as rg from '@capibr/rg';
import * as phone from '@capibr/phone';
import * as tituloEleitor from '@capibr/titulo-eleitor';
import { flag, text, UsageError, type OptionName, type Values } from './args.js';

/** O que o `validar` informa de um valor: o resultado do próprio pacote, mais a entrada. */
export interface Check {
    readonly valid: boolean;
    readonly reason: string | null;
    readonly meta?: DocumentMeta | null;
    /** conta-bancaria: a entrada a que o motivo se refere. */
    readonly field?: string | null;
}

/** Um documento que `validar`, `formatar` e `limpar` aceitam. */
export interface DocumentKind {
    readonly name: string;
    readonly aliases: readonly string[];
    readonly label: string;
    /** As opções que esses três comandos aceitam para ele. */
    readonly options: readonly OptionName[];
    /** Quantas palavras um valor tem: 2 na conta-bancaria (agência e conta). */
    readonly words: 1 | 2;
    readonly validate: (value: string, values: Values) => Check;
    readonly format: (value: string, values: Values) => string;
    readonly strip: (value: string, values: Values) => string;
}

/** Um documento simples: validate, format e strip recebem só o valor. */
interface Plain {
    validate(value: string): Check;
    format(value: string): string;
    strip(value: string): string;
}

function plain(name: string, label: string, pkg: Plain, aliases: string[] = []): DocumentKind {
    return {
        name,
        aliases,
        label,
        options: [],
        words: 1,
        validate: (value) => pkg.validate(value),
        format: (value) => pkg.format(value),
        strip: (value) => pkg.strip(value),
    };
}

/**
 * O estado de uma IE: uma UF (em qualquer caixa) ou o código IBGE, lido pelo próprio
 * @capibr/ie, para que a CLI aceite exatamente os estados que a biblioteca aceita.
 */
function state(values: Values): string {
    const value = text(values, 'uf');
    if (value === undefined) {
        throw new UsageError('ie precisa de --uf (a UF ou o código IBGE do estado)');
    }
    try {
        // Só o estado conta aqui: o construtor da IE lança exceção num estado desconhecido.
        ie.format(value, value);
    } catch {
        throw new UsageError(`UF desconhecida: ${value}`);
    }
    return value;
}

function rgOptions(values: Values): rg.RgOptions {
    return { uf: text(values, 'uf') ?? null, cin: flag(values, 'cin') };
}

function bank(values: Values): string {
    const value = text(values, 'banco');
    if (value === undefined) {
        throw new UsageError('conta-bancaria precisa de --banco (o código COMPE, como 001)');
    }
    return value;
}

/** Separa `agência conta`: duas palavras separadas por espaço em branco. */
function account(value: string): [string, string] {
    const words = value.trim().split(/\s+/);
    if (words.length !== 2) {
        throw new UsageError(
            `conta-bancaria leva a agência e a conta, separadas por espaço: ${value}`,
        );
    }
    return words as [string, string];
}

export const DOCUMENTS: readonly DocumentKind[] = [
    plain('cpf', 'CPF', cpf),
    plain('cnpj', 'CNPJ, numérico ou alfanumérico', cnpj),
    plain('pix', 'chave PIX (CPF, CNPJ, e-mail, telefone ou aleatória)', pix),
    {
        name: 'ie',
        aliases: [],
        label: 'Inscrição Estadual (com --uf)',
        options: ['uf'],
        words: 1,
        validate: (value, values) => ie.validate(value, state(values)),
        format: (value, values) => ie.format(value, state(values)),
        strip: (value) => ie.strip(value),
    },
    plain('cnh', 'CNH', cnh),
    plain('renavam', 'RENAVAM', renavam),
    plain('placa', 'placa (Mercosul ou antiga)', licensePlate, ['license-plate']),
    plain('pis', 'PIS/PASEP/NIT', pis),
    plain('cns', 'CNS (cartão do SUS)', cns),
    plain('titulo-eleitor', 'título de eleitor', tituloEleitor, ['titulo']),
    plain('certidao', 'matrícula de certidão', certidao),
    plain('cartao', 'número de cartão (Luhn)', paymentCard, ['payment-card']),
    plain('cep', 'CEP', cep),
    plain('boleto', 'boleto (linha digitável ou código de barras)', boleto),
    plain('pix-copia-e-cola', 'Pix copia e cola, o BR Code', pixCopiaECola, [
        'copia-e-cola',
        'brcode',
    ]),
    plain('chave-nfe', 'chave de acesso de NF-e e afins', chaveNfe, ['nfe']),
    {
        ...plain('telefone', 'telefone fixo, celular, 0800 ou de utilidade pública', phone, [
            'tel',
            'phone',
        ]),
        options: ['e164'],
        format: (value, values) =>
            flag(values, 'e164') ? phone.formatE164(value) : phone.format(value),
    },
    {
        name: 'rg',
        aliases: [],
        label: 'RG (com --uf), ou CIN (com --cin)',
        options: ['uf', 'cin'],
        words: 1,
        validate: (value, values) => rg.validate(value, rgOptions(values)),
        format: (value, values) => rg.format(value, rgOptions(values)),
        strip: (value, values) => rg.strip(value, rgOptions(values)),
    },
    {
        name: 'conta-bancaria',
        aliases: ['conta', 'bank-account'],
        label: 'agência e conta, com --banco',
        options: ['banco'],
        words: 2,
        validate: (value, values) => bankAccount.validate(bank(values), ...account(value)),
        format: (value, values) => {
            const result = bankAccount.format(bank(values), ...account(value));
            return `${result.branch} ${result.account}`;
        },
        strip: (value) => account(value).map(bankAccount.strip).join(' '),
    },
];

/** O documento chamado `name` ou por um dos seus atalhos. */
export function findDocument(name: string, command: string): DocumentKind {
    const found = DOCUMENTS.find((kind) => kind.name === name || kind.aliases.includes(name));
    if (found === undefined) {
        throw new UsageError(`tipo desconhecido: ${name} (veja capibr ${command} --help)`);
    }
    return found;
}
