import * as boleto from '@capibr/boleto';
import * as chaveNfe from '@capibr/chave-nfe';
import * as cnpj from '@capibr/cnpj';
import * as cpf from '@capibr/cpf';
import * as pixCopiaECola from '@capibr/pix-copia-e-cola';
import * as telefone from '@capibr/telefone';
import type { ValidationResult } from '@capibr/core';
import { flag, parse } from '../args.js';
import { help, type HelpTopic } from '../help.js';
import { inputs, type Io } from '../io.js';
import { json, money, reasonText, record } from '../output.js';

/** Um comando que valida um valor e, quando ele é válido, mostra o que ele traz. */
interface Reader<T> {
    readonly validate: (value: string) => ValidationResult;
    readonly read: (value: string) => T;
    readonly describe: (info: T) => string;
}

async function inspect<T>(
    topic: HelpTopic,
    reader: Reader<T>,
    args: string[],
    io: Io,
): Promise<number> {
    const { positionals, values } = parse(args, ['help', 'json']);
    if (flag(values, 'help')) {
        io.stdout(help(topic));
        return 0;
    }
    const { values: items, fromStdin } = await inputs(positionals, io);
    let invalid = false;
    const results: unknown[] = [];
    const texts: string[] = [];
    for (const input of items) {
        const result = reader.validate(input);
        const info = result.valid ? reader.read(input) : null;
        invalid ||= !result.valid;
        results.push({ input, ...result, info });
        texts.push(
            info === null
                ? `${input}: inválido (${reasonText(result.reason as string)})`
                : reader.describe(info),
        );
    }
    const many = fromStdin || items.length > 1;
    io.stdout(`${flag(values, 'json') ? json(many ? results : results[0]) : texts.join('\n\n')}\n`);
    return invalid ? 1 : 0;
}

const SEGMENT_TYPES: Readonly<Record<string, string>> = {
    bancario: 'bancário',
    arrecadacao: 'arrecadação (convênio)',
};

function describeBoleto(info: boleto.BoletoInfo): string {
    return record([
        ['tipo', SEGMENT_TYPES[info.type] as string],
        ['linha digitável', boleto.format(info.linhaDigitavel)],
        ['código de barras', info.barcode],
        ['banco', info.bankCode],
        ['segmento', info.segmentName],
        ['vencimento', info.dueDate],
        ['valor', info.amountInCents === null ? null : money(info.amountInCents)],
    ]);
}

/** Roda `boleto`: lê linhas digitáveis ou códigos de barras. */
export function boletoCommand(args: string[], io: Io): Promise<number> {
    return inspect(
        'boleto',
        {
            validate: boleto.validate,
            read: (v) => boleto.parse(v) as boleto.BoletoInfo,
            describe: describeBoleto,
        },
        args,
        io,
    );
}

/** O valor de um BR Code (`100.5`, `1818.28`, `7`) em centavos. */
function cents(amount: string): number {
    return Math.round(Number(amount) * 100);
}

function describePix(info: pixCopiaECola.PixCopiaEColaInfo): string {
    return record([
        ['tipo', info.type === 'static' ? 'estático' : 'dinâmico'],
        ['chave', info.key === null ? null : `${info.key} (${info.keyType as string})`],
        ['URL', info.url],
        ['valor', info.amount === null ? 'livre (quem paga digita)' : money(cents(info.amount))],
        ['recebedor', info.merchantName],
        ['cidade', info.merchantCity],
        ['CEP', info.postalCode],
        ['txid', info.txid],
        ['informação', info.infoAdicional],
        ['uso', info.pointOfInitiationMethod === '12' ? 'único' : null],
    ]);
}

/** Roda `pix`: lê códigos Pix copia e cola. */
export function pixCommand(args: string[], io: Io): Promise<number> {
    return inspect(
        'pix',
        {
            validate: pixCopiaECola.validate,
            read: (v) => pixCopiaECola.parse(v) as pixCopiaECola.PixCopiaEColaInfo,
            describe: describePix,
        },
        args,
        io,
    );
}

function describeNfe(info: chaveNfe.ChaveNfeInfo): string {
    const issuer = info.issuerType === 'cnpj' ? cnpj.format(info.issuer) : cpf.format(info.issuer);
    return record([
        ['modelo', `${info.modelName} (${info.model})`],
        ['UF', `${info.uf} (${info.ufCode})`],
        ['emissão', `${info.year}-${String(info.month).padStart(2, '0')}`],
        ['emitente', `${info.issuerType.toUpperCase()} ${issuer}`],
        ['série', info.series],
        ['número', info.number],
        ['forma de emissão', info.emissionType],
        ['site autorizador', info.site],
        ['tipo de emitente', info.issuerKind],
        ['código numérico', info.numericCode],
        ['dígito', info.checkDigit],
    ]);
}

/** Roda `nfe`: lê chaves de acesso de NF-e e dos outros documentos fiscais. */
export function nfeCommand(args: string[], io: Io): Promise<number> {
    return inspect(
        'nfe',
        {
            validate: chaveNfe.validate,
            read: (v) => chaveNfe.parse(v) as chaveNfe.ChaveNfeInfo,
            describe: describeNfe,
        },
        args,
        io,
    );
}

const PHONE_TYPES: Readonly<Record<string, string>> = {
    landline: 'fixo',
    mobile: 'celular',
    satellite: 'satélite',
    shared_cost: 'custo compartilhado (0300, 0303)',
    donation: 'doação (0500)',
    toll_free: 'gratuito (0800)',
    premium_rate: 'tarifa especial (0900)',
    emergency: 'emergência',
    public_utility: 'utilidade pública',
};

interface PhoneInfo extends telefone.TelefoneInfo {
    readonly national: string;
    /** Só para números com código de área. */
    readonly e164: string | null;
}

function describePhone(info: PhoneInfo): string {
    return record([
        ['tipo', PHONE_TYPES[info.type] as string],
        ['DDD', info.ddd === null ? null : `${info.ddd} (${info.uf as string})`],
        ['nacional', info.national],
        ['E.164', info.e164],
    ]);
}

/** Roda `telefone`: diz o que é um número de telefone e dá as formas nacional e E.164. */
export function telefoneCommand(args: string[], io: Io): Promise<number> {
    return inspect(
        'telefone',
        {
            validate: telefone.validate,
            read: (v) => {
                const info = telefone.info(v) as telefone.TelefoneInfo;
                return {
                    ...info,
                    national: telefone.format(v),
                    e164: info.ddd === null ? null : telefone.formatE164(v),
                };
            },
            describe: describePhone,
        },
        args,
        io,
    );
}
