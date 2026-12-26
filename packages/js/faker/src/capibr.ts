import { randomInt } from '@capibr/core';
import { generate as boleto } from '@capibr/boleto';
import { generate as cep } from '@capibr/cep';
import { generate as chaveNfe } from '@capibr/chave-nfe';
import { generate as cnh } from '@capibr/cnh';
import { generate as cnpj } from '@capibr/cnpj';
import { generate as cns } from '@capibr/cns';
import {
    generate as bankAccount,
    supportedBanks,
    validate as validateAccount,
} from '@capibr/bank-account';
import { generate as cpf } from '@capibr/cpf';
import {
    company,
    person,
    vehicle,
    type Company,
    type Person,
    type Vehicle,
} from '@capibr/fake-data';
import { generate as ie, StateEnum } from '@capibr/ie';
import { generate as pis } from '@capibr/pis';
import { generate as pix } from '@capibr/pix';
import { generate as licensePlate } from '@capibr/license-plate';
import { generate as renavam } from '@capibr/renavam';
import { generate as phone } from '@capibr/phone';
import { generate as tituloEleitor } from '@capibr/titulo-eleitor';
import { withFaker, type FakerLike } from './bridge.js';
import type {
    BankAccountOptions,
    BoletoOptions,
    ChaveNfeOptions,
    CnpjOptions,
    FakerCompanyOptions,
    FakerPersonOptions,
    FakerVehicleOptions,
    FormattedOptions,
    IeOptions,
    LicensePlateOptions,
    PhoneOptions,
    PixKeyOptions,
    TestBankAccount,
} from './types.js';

/** As 27 UFs, na ordem do `StateEnum` de `@capibr/ie`. */
const UFS = Object.keys(StateEnum);

/**
 * Geradores de documentos brasileiros ligados a uma instância do Faker. Todo valor é válido
 * para o próprio validador da Capibr e é sorteado pelo gerador da instância: depois de
 * `faker.seed(n)`, as mesmas chamadas dão os mesmos valores.
 */
export interface CapibrFaker {
    /** Um CPF válido (`generate()` de `@capibr/cpf`). */
    cpf(options?: FormattedOptions): string;
    /** Um CNPJ válido, numérico ou alfanumérico (`generate()` de `@capibr/cnpj`). */
    cnpj(options?: CnpjOptions): string;
    /**
     * Uma Inscrição Estadual válida de `uf`, ou de um estado sorteado entre os 27 (`@capibr/ie`).
     */
    ie(options?: IeOptions): string;
    /** Um número de registro de CNH válido, 11 dígitos (`@capibr/cnh`). */
    cnh(): string;
    /** Um RENAVAM válido, 11 dígitos (`@capibr/renavam`). */
    renavam(): string;
    /** Uma placa válida, Mercosul ou antiga (`@capibr/license-plate`). */
    licensePlate(options?: LicensePlateOptions): string;
    /** Um PIS/PASEP/NIT válido (`@capibr/pis`). */
    pis(options?: FormattedOptions): string;
    /** Um CNS válido, o Cartão Nacional de Saúde (`@capibr/cns`). */
    cns(options?: FormattedOptions): string;
    /** Um título de eleitor válido, 12 dígitos (`@capibr/titulo-eleitor`). */
    tituloEleitor(): string;
    /** Um CEP válido (`@capibr/cep`). */
    cep(options?: FormattedOptions): string;
    /** Um número de telefone válido do tipo dado, celular por padrão (`@capibr/phone`). */
    phone(options?: PhoneOptions): string;
    /** A linha digitável de um boleto válido, bancário por padrão (`@capibr/boleto`). */
    boleto(options?: BoletoOptions): string;
    /** Uma chave PIX válida do tipo dado, chave aleatória (EVP) por padrão (`@capibr/pix`). */
    pixKey(options?: PixKeyOptions): string;
    /** Uma chave de acesso válida de NF-e ou de outro documento fiscal (`@capibr/chave-nfe`). */
    chaveNfe(options?: ChaveNfeOptions): string;
    /**
     * Uma agência e uma conta válidas, dígitos verificadores incluídos, de `bank` ou de um banco
     * sorteado entre os que têm regra implementada em `@capibr/bank-account`.
     */
    bankAccount(options?: BankAccountOptions): TestBankAccount;
    /**
     * Uma pessoa cujos documentos concordam entre si e com o estado (`person()` de
     * `@capibr/fake-data`). As idades são contadas a partir de `referenceDate`, ou de
     * `faker.defaultRefDate()` (dia em UTC) quando ela é omitida.
     */
    person(options?: FakerPersonOptions): Person;
    /** Uma empresa cujos documentos concordam entre si e com o estado (`@capibr/fake-data`). */
    company(options?: FakerCompanyOptions): Company;
    /** Um veículo: placa, RENAVAM e ano do modelo (`@capibr/fake-data`). */
    vehicle(options?: FakerVehicleOptions): Vehicle;
}

/** O dia em UTC de `faker.defaultRefDate()`, como `YYYY-MM-DD`. */
function referenceDate(faker: FakerLike): string {
    return faker.defaultRefDate().toISOString().slice(0, 10);
}

/**
 * Liga os geradores da Capibr a `faker` (uma instância de `Faker` ou `SimpleFaker` de
 * `@faker-js/faker`): `capibr(faker).cpf({ formatted: true })`. Cada chamada sorteia pelo
 * gerador da instância, então `faker.seed(n)` torna os valores reproduzíveis. A instância é
 * lida a cada chamada, nunca copiada, então o objeto pode ser montado antes de a instância
 * ficar pronta (num campo de uma subclasse de `Faker`, por exemplo).
 */
export function capibr(faker: FakerLike): CapibrFaker {
    const run = <T>(fn: () => T): T => withFaker(faker, fn);
    // As datas do gerador partem da data de referência da instância, salvo se outra for dada.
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
        licensePlate: (options = {}) => run(() => licensePlate(options.formatted, options.old)),
        pis: (options = {}) => run(() => pis(options.formatted)),
        cns: (options = {}) => run(() => cns(options.formatted)),
        tituloEleitor: () => run(() => tituloEleitor()),
        cep: (options = {}) => run(() => cep(options.formatted)),
        phone: (options = {}) => run(() => phone(options.type, options.ddd, options.formatted)),
        boleto: (options = {}) => run(() => boleto(options.type, options.formatted)),
        pixKey: (options = {}) => run(() => pix(options.type)),
        chaveNfe: (options = {}) =>
            run(() => chaveNfe(options.model, options.formatted, options.alphanumeric)),
        bankAccount: (options = {}) =>
            run(() => {
                const banks = supportedBanks();
                const bank = options.bank ?? (banks[randomInt(0, banks.length - 1)] as string);
                const { branch, account } = bankAccount(bank, options.formatted);
                // O código de três dígitos, como o bank-account lê o banco dado ('1' é '001').
                const code = validateAccount(bank, branch, account).bank as string;
                return { bank: code, branch, account };
            }),
        person: (options = {}) => run(() => person(dated(options))),
        company: (options = {}) => run(() => company(dated(options))),
        vehicle: (options = {}) => run(() => vehicle(dated(options))),
    };
}
