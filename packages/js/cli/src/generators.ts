import * as boleto from '@capibr/boleto';
import * as cep from '@capibr/cep';
import * as certidao from '@capibr/certidao';
import * as chaveNfe from '@capibr/chave-nfe';
import * as cnh from '@capibr/cnh';
import * as cnpj from '@capibr/cnpj';
import * as cns from '@capibr/cns';
import * as bankAccount from '@capibr/bank-account';
import * as cpf from '@capibr/cpf';
import * as fakeData from '@capibr/fake-data';
import * as ie from '@capibr/ie';
import * as pis from '@capibr/pis';
import * as pix from '@capibr/pix';
import * as pixCopiaECola from '@capibr/pix-copia-e-cola';
import * as licensePlate from '@capibr/license-plate';
import * as renavam from '@capibr/renavam';
import * as rg from '@capibr/rg';
import * as phone from '@capibr/phone';
import * as tituloEleitor from '@capibr/titulo-eleitor';
import {
    choice,
    flag,
    integer,
    isoDate,
    text,
    uf,
    UsageError,
    type OptionName,
    type Values,
} from './args.js';
import { record } from './output.js';

/** Um item gerado: o que `--json` imprime e o que uma pessoa lê. */
export interface Generated {
    readonly json: unknown;
    readonly text: string;
}

/** Algo que o `gerar` produz. */
export interface Generator {
    readonly name: string;
    readonly aliases: readonly string[];
    readonly label: string;
    /** As opções que ele aceita além de --qtd, --semente e --json. */
    readonly options: readonly OptionName[];
    /** Confere as opções uma vez; a função que devolve produz um item. */
    readonly prepare: (values: Values) => () => Generated;
}

/**
 * O maior --qtd: o bastante para um arquivo de dados de teste, pouco o bastante para responder na
 * hora.
 */
export const MAX_COUNT = 10_000;

export const PIX_TYPES = ['cpf', 'cnpj', 'email', 'phone', 'evp'] as const;
export const PERSON_PIX_TYPES = ['cpf', 'email', 'phone', 'evp'] as const;
export const BOLETO_TYPES = ['bank', 'collection'] as const;
export const PHONE_TYPES = [
    'mobile',
    'landline',
    'satellite',
    'shared_cost',
    'donation',
    'toll_free',
    'premium_rate',
    'emergency',
    'public_utility',
] as const;
export const BRANDS = ['visa', 'mastercard', 'amex', 'elo', 'hipercard'] as const;

function plainText(value: string): Generated {
    return { json: value, text: value };
}

/** Um gerador de uma string, a partir das opções. */
function simple(
    name: string,
    label: string,
    options: OptionName[],
    make: (values: Values) => () => string,
    aliases: string[] = [],
): Generator {
    return {
        name,
        aliases,
        label,
        options,
        prepare: (values) => {
            const draw = make(values);
            return () => plainText(draw());
        },
    };
}

function formatted(values: Values): boolean {
    return flag(values, 'formatado');
}

function required(values: Values, option: OptionName, kind: string, hint: string): string {
    const value = text(values, option);
    if (value === undefined) {
        throw new UsageError(`${kind} precisa de --${option} (${hint})`);
    }
    return value;
}

/** As opções que os quatro registros do @capibr/fake-data compartilham. */
function common(values: Values): { formatted: boolean; referenceDate?: string } {
    const reference = text(values, 'referencia');
    return reference === undefined
        ? { formatted: formatted(values) }
        : { formatted: formatted(values), referenceDate: isoDate(reference) };
}

function optionalUf(values: Values): { uf?: string } {
    const value = text(values, 'uf');
    return value === undefined ? {} : { uf: uf(value) };
}

function personOptions(values: Values): fakeData.PersonOptions {
    const sex = text(values, 'sexo');
    const min = text(values, 'idade-min');
    const max = text(values, 'idade-max');
    const pixType = text(values, 'pix');
    return {
        ...common(values),
        ...optionalUf(values),
        ...(sex === undefined ? {} : { sex: choice(sex.toUpperCase(), '--sexo', ['F', 'M']) }),
        ...(min === undefined ? {} : { minAge: integer(min, '--idade-min', 18, 100) }),
        ...(max === undefined ? {} : { maxAge: integer(max, '--idade-max', 18, 100) }),
        ...(pixType === undefined ? {} : { pix: choice(pixType, '--pix', PERSON_PIX_TYPES) }),
    };
}

function personText(p: fakeData.Person): string {
    return record([
        ['nome', p.name],
        ['sexo', p.sex],
        ['nascimento', p.birthDate],
        ['idade', p.age],
        ['CPF', p.cpf],
        ['RG', p.rg],
        ['CNH', p.cnh],
        ['título de eleitor', p.tituloEleitor],
        ['PIS', p.pis],
        ['CNS', p.cns],
        ['UF', p.uf],
        ['CEP', p.cep],
        ['telefone', p.phone],
        ['celular', p.mobile],
        ['e-mail', p.email],
        ['chave PIX', p.pix === null ? null : `${p.pix.key} (${p.pix.type})`],
    ]);
}

function companyText(e: fakeData.Company): string {
    return record([
        ['razão social', e.legalName],
        ['nome fantasia', e.tradeName],
        ['CNPJ', e.cnpj],
        ['IE', e.ie],
        ['UF', e.uf],
        ['abertura', e.openingDate],
        ['CEP', e.cep],
        ['telefone', e.phone],
        ['e-mail', e.email],
    ]);
}

export const GENERATORS: readonly Generator[] = [
    simple('cpf', 'CPF', ['formatado'], (v) => () => cpf.generate(formatted(v))),
    simple(
        'cnpj',
        'CNPJ, com --alfanumerico no formato novo',
        ['formatado', 'alfanumerico'],
        (v) => {
            const alpha = flag(v, 'alfanumerico');
            return () => cnpj.generate(formatted(v), alpha);
        },
    ),
    simple('pix', `chave PIX, com --tipo ${PIX_TYPES.join(', ')}`, ['tipo'], (v) => {
        const type = choice(text(v, 'tipo') ?? 'evp', '--tipo', PIX_TYPES);
        return () => pix.generate(type);
    }),
    simple('ie', 'Inscrição Estadual, com --uf', ['uf'], (v) => {
        const state = uf(required(v, 'uf', 'ie', 'a UF do estado'));
        return () => ie.generate(state);
    }),
    simple('cnh', 'CNH', [], () => () => cnh.generate()),
    simple('renavam', 'RENAVAM', ['formatado'], (v) => () => renavam.generate(formatted(v))),
    simple(
        'placa',
        'placa, com --antiga no padrão antigo',
        ['formatado', 'antiga'],
        (v) => {
            const old = flag(v, 'antiga');
            return () => licensePlate.generate(formatted(v), old);
        },
        ['license-plate'],
    ),
    simple('pis', 'PIS/PASEP', ['formatado'], (v) => () => pis.generate(formatted(v))),
    simple('cns', 'CNS', ['formatado'], (v) => () => cns.generate(formatted(v))),
    simple(
        'titulo-eleitor',
        'título de eleitor',
        ['formatado'],
        (v) => () => tituloEleitor.generate(formatted(v)),
        ['titulo'],
    ),
    simple('certidao', 'matrícula de certidão', [], () => () => certidao.generate()),
    simple('cep', 'CEP', ['formatado'], (v) => () => cep.generate(formatted(v))),
    simple(
        'boleto',
        `boleto, com --tipo ${BOLETO_TYPES.join(', ')}`,
        ['tipo', 'formatado'],
        (v) => {
            const type = choice(text(v, 'tipo') ?? 'bank', '--tipo', BOLETO_TYPES);
            return () => boleto.generate(type, formatted(v));
        },
    ),
    simple(
        'pix-copia-e-cola',
        'Pix copia e cola, com --tipo da chave',
        ['tipo'],
        (v) => {
            const type = choice(text(v, 'tipo') ?? 'evp', '--tipo', PIX_TYPES);
            return () => pixCopiaECola.generate(type);
        },
        ['copia-e-cola', 'brcode'],
    ),
    simple(
        'chave-nfe',
        'chave de acesso, com --modelo',
        ['modelo', 'formatado', 'alfanumerico'],
        (v) => {
            const model = text(v, 'modelo') ?? '55';
            const alpha = flag(v, 'alfanumerico');
            return () => chaveNfe.generate(model, formatted(v), alpha);
        },
        ['nfe'],
    ),
    simple(
        'telefone',
        'telefone, com --tipo e --ddd',
        ['tipo', 'ddd', 'formatado'],
        (v) => {
            const type = choice(text(v, 'tipo') ?? 'mobile', '--tipo', PHONE_TYPES);
            const ddd = text(v, 'ddd') ?? null;
            return () => phone.generate(type, ddd, formatted(v));
        },
        ['tel', 'phone'],
    ),
    simple('rg', 'RG, ou CIN com --cin', ['cin', 'formatado'], (v) => {
        const options = { cin: flag(v, 'cin'), formatted: formatted(v) };
        return () => rg.generate(options);
    }),
    {
        name: 'conta-bancaria',
        aliases: ['conta', 'bank-account'],
        label: 'agência e conta, com --banco',
        options: ['banco', 'formatado'],
        prepare: (v) => {
            const code = required(v, 'banco', 'conta-bancaria', 'o código COMPE, como 001');
            if (!bankAccount.isSupported(code)) {
                const banks = bankAccount.supportedBanks().join(', ');
                throw new UsageError(`banco não suportado: ${code} (use ${banks})`);
            }
            return () => {
                const result = bankAccount.generate(code, formatted(v));
                return { json: result, text: `${result.branch} ${result.account}` };
            };
        },
    },
    {
        name: 'pessoa',
        aliases: ['person'],
        label: 'pessoa com documentos coerentes',
        options: ['uf', 'sexo', 'idade-min', 'idade-max', 'pix', 'formatado', 'referencia'],
        prepare: (v) => {
            const options = personOptions(v);
            return () => {
                const result = fakeData.person(options);
                return { json: result, text: personText(result) };
            };
        },
    },
    {
        name: 'empresa',
        aliases: ['company'],
        label: 'empresa com CNPJ, IE e endereço da mesma UF',
        options: ['uf', 'alfanumerico', 'formatado', 'referencia'],
        prepare: (v) => {
            const options = {
                ...common(v),
                ...optionalUf(v),
                alphanumeric: flag(v, 'alfanumerico'),
            };
            return () => {
                const result = fakeData.company(options);
                return { json: result, text: companyText(result) };
            };
        },
    },
    {
        name: 'veiculo',
        aliases: ['vehicle'],
        label: 'veículo com placa, RENAVAM e ano',
        options: ['antiga', 'formatado', 'referencia'],
        prepare: (v) => {
            const options = { ...common(v), oldPlate: flag(v, 'antiga') };
            return () => {
                const result = fakeData.vehicle(options);
                const lines = record([
                    ['placa', result.licensePlate],
                    ['RENAVAM', result.renavam],
                    ['ano do modelo', result.modelYear],
                ]);
                return { json: result, text: lines };
            };
        },
    },
    {
        name: 'cartao',
        aliases: ['payment-card'],
        label: 'cartão de teste com bandeira e validade',
        options: ['bandeira', 'formatado', 'referencia'],
        prepare: (v) => {
            const brand = choice(text(v, 'bandeira') ?? 'visa', '--bandeira', BRANDS);
            const options = { ...common(v), brand };
            return () => {
                const result = fakeData.paymentCard(options);
                const lines = record([
                    ['número', result.number],
                    ['bandeira', result.brand],
                    ['validade', result.expiry],
                ]);
                return { json: result, text: lines };
            };
        },
    },
];

/** O gerador chamado `name` ou por um dos seus atalhos. */
export function findGenerator(name: string): Generator {
    const found = GENERATORS.find((kind) => kind.name === name || kind.aliases.includes(name));
    if (found === undefined) {
        throw new UsageError(`tipo desconhecido: ${name} (veja capibr gerar --help)`);
    }
    return found;
}
