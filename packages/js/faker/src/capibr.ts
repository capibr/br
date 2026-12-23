import { randomInt } from '@capibr/core';
import { generate as boleto } from '@capibr/boleto';
import { generate as cep } from '@capibr/cep';
import { generate as chaveNfe } from '@capibr/chave-nfe';
import { generate as cnh } from '@capibr/cnh';
import { generate as cnpj } from '@capibr/cnpj';
import { generate as cns } from '@capibr/cns';
import {
    generate as contaBancaria,
    supportedBanks,
    validate as validateConta,
} from '@capibr/conta-bancaria';
import { generate as cpf } from '@capibr/cpf';
import { empresa, pessoa, veiculo, type Empresa, type Pessoa, type Veiculo } from '@capibr/gerador';
import { generate as ie, StateEnum } from '@capibr/ie';
import { generate as pis } from '@capibr/pis';
import { generate as pix } from '@capibr/pix';
import { generate as placa } from '@capibr/placa';
import { generate as renavam } from '@capibr/renavam';
import { generate as telefone } from '@capibr/telefone';
import { generate as tituloEleitor } from '@capibr/titulo-eleitor';
import { withFaker, type FakerLike } from './bridge.js';
import type {
    BoletoOptions,
    ChaveNfeOptions,
    CnpjOptions,
    ContaBancariaOptions,
    ContaBancariaTeste,
    FakerEmpresaOptions,
    FakerPessoaOptions,
    FakerVeiculoOptions,
    FormattedOptions,
    IeOptions,
    PixKeyOptions,
    PlacaOptions,
    TelefoneOptions,
} from './types.js';

/** The 27 UFs, in the order of `StateEnum` of `@capibr/ie`. */
const UFS = Object.keys(StateEnum);

/**
 * Brazilian document generators bound to one Faker instance. Every value is valid for its own
 * Capibr validator, and is drawn from the instance's randomizer: after `faker.seed(n)`, the
 * same calls give the same values.
 */
export interface CapibrFaker {
    /** A valid CPF (`generate()` of `@capibr/cpf`). */
    cpf(options?: FormattedOptions): string;
    /** A valid CNPJ, numeric or alphanumeric (`generate()` of `@capibr/cnpj`). */
    cnpj(options?: CnpjOptions): string;
    /** A valid Inscrição Estadual of `uf`, or of a state drawn among the 27 (`@capibr/ie`). */
    ie(options?: IeOptions): string;
    /** A valid CNH registration number, 11 digits (`@capibr/cnh`). */
    cnh(): string;
    /** A valid RENAVAM, 11 digits (`@capibr/renavam`). */
    renavam(): string;
    /** A valid plate, Mercosul or old layout (`@capibr/placa`). */
    placa(options?: PlacaOptions): string;
    /** A valid PIS/PASEP/NIT (`@capibr/pis`). */
    pis(options?: FormattedOptions): string;
    /** A valid CNS, the Cartão Nacional de Saúde (`@capibr/cns`). */
    cns(options?: FormattedOptions): string;
    /** A valid título de eleitor, 12 digits (`@capibr/titulo-eleitor`). */
    tituloEleitor(): string;
    /** A valid CEP (`@capibr/cep`). */
    cep(options?: FormattedOptions): string;
    /** A valid phone number of the given kind, a mobile by default (`@capibr/telefone`). */
    telefone(options?: TelefoneOptions): string;
    /** The typeable line of a valid boleto, bancário by default (`@capibr/boleto`). */
    boleto(options?: BoletoOptions): string;
    /** A valid PIX key of the given kind, a random key (EVP) by default (`@capibr/pix`). */
    pixKey(options?: PixKeyOptions): string;
    /** A valid access key of an NF-e or another fiscal document (`@capibr/chave-nfe`). */
    chaveNfe(options?: ChaveNfeOptions): string;
    /**
     * A valid agency and account, check digits included, of `bank` or of a bank drawn among
     * those whose rule `@capibr/conta-bancaria` implements.
     */
    contaBancaria(options?: ContaBancariaOptions): ContaBancariaTeste;
    /**
     * A person whose documents agree with each other and with the state (`pessoa()` of
     * `@capibr/gerador`). Ages are counted from `referenceDate`, or from
     * `faker.defaultRefDate()` (UTC day) when it is left out.
     */
    pessoa(options?: FakerPessoaOptions): Pessoa;
    /** A company whose documents agree with each other and with the state (`@capibr/gerador`). */
    empresa(options?: FakerEmpresaOptions): Empresa;
    /** A vehicle: plate, RENAVAM and model year (`@capibr/gerador`). */
    veiculo(options?: FakerVeiculoOptions): Veiculo;
}

/** The UTC day of `faker.defaultRefDate()`, as `YYYY-MM-DD`. */
function referenceDate(faker: FakerLike): string {
    return faker.defaultRefDate().toISOString().slice(0, 10);
}

/**
 * Binds the Capibr generators to `faker` (an instance of `Faker` or `SimpleFaker` of
 * `@faker-js/faker`): `capibr(faker).cpf({ formatted: true })`. Each call draws from the
 * instance's randomizer, so `faker.seed(n)` makes the values reproducible. The instance is
 * read on every call, never copied, so the object can be built before the instance is ready
 * (in a field of a `Faker` subclass, for one).
 */
export function capibr(faker: FakerLike): CapibrFaker {
    const run = <T>(fn: () => T): T => withFaker(faker, fn);
    // Draws the generator's dates from the instance's reference date unless one is given.
    const dated = <O extends { readonly referenceDate?: string }>(options: O): O => ({
        referenceDate: referenceDate(faker),
        ...options,
    });

    return {
        cpf: (options = {}) => run(() => cpf(options.formatted)),
        cnpj: (options = {}) => run(() => cnpj(options.formatted, options.alphanumeric)),
        ie: (options = {}) =>
            run(() => ie(options.uf ?? (UFS[randomInt(0, UFS.length - 1)] as string))),
        cnh: () => run(() => cnh()),
        renavam: () => run(() => renavam()),
        placa: (options = {}) => run(() => placa(options.formatted, options.old)),
        pis: (options = {}) => run(() => pis(options.formatted)),
        cns: (options = {}) => run(() => cns(options.formatted)),
        tituloEleitor: () => run(() => tituloEleitor()),
        cep: (options = {}) => run(() => cep(options.formatted)),
        telefone: (options = {}) =>
            run(() => telefone(options.type, options.ddd, options.formatted)),
        boleto: (options = {}) => run(() => boleto(options.type, options.formatted)),
        pixKey: (options = {}) => run(() => pix(options.type)),
        chaveNfe: (options = {}) =>
            run(() => chaveNfe(options.model, options.formatted, options.alphanumeric)),
        contaBancaria: (options = {}) =>
            run(() => {
                const banks = supportedBanks();
                const bank = options.bank ?? (banks[randomInt(0, banks.length - 1)] as string);
                const { agencia, conta } = contaBancaria(bank, options.formatted);
                // The three-digit code, as conta-bancaria reads the bank given ('1' is '001').
                const code = validateConta(bank, agencia, conta).bank as string;
                return { bank: code, agencia, conta };
            }),
        pessoa: (options = {}) => run(() => pessoa(dated(options))),
        empresa: (options = {}) => run(() => empresa(dated(options))),
        veiculo: (options = {}) => run(() => veiculo(dated(options))),
    };
}
