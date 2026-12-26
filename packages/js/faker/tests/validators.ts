import { validate as validateBoleto } from '@capibr/boleto';
import { isValid as isValidCep } from '@capibr/cep';
import { parse as parseChaveNfe } from '@capibr/chave-nfe';
import { isValid as isValidCnh } from '@capibr/cnh';
import { isValid as isValidCnpj } from '@capibr/cnpj';
import { isValid as isValidCns } from '@capibr/cns';
import { isValid as isValidAccount } from '@capibr/bank-account';
import { isValid as isValidCpf } from '@capibr/cpf';
import type { Company, Person, Vehicle } from '@capibr/fake-data';
import { isValid as isValidIe, StateEnum } from '@capibr/ie';
import { isValid as isValidPis } from '@capibr/pis';
import { validate as validatePix } from '@capibr/pix';
import { validate as validateLicensePlate } from '@capibr/license-plate';
import { isValid as isValidRenavam } from '@capibr/renavam';
import { isValid as isValidRg } from '@capibr/rg';
import { info as phoneInfo, isValid as isValidPhone } from '@capibr/phone';
import { isValid as isValidTituloEleitor } from '@capibr/titulo-eleitor';
import type { TestBankAccount } from '../src/index.js';

/** Opções nomeadas de uma chamada, como `spec/faker.json` as dá. */
export type Options = Record<string, string | number | boolean>;

/** `true` quando `value` está com máscara: tem um caractere que não é letra nem dígito. */
function masked(value: string): boolean {
    return /[^0-9A-Z]/i.test(value);
}

/** O valor, lido como o tipo de saída dado. */
type Check = (value: unknown, options: Options) => boolean;

function text(check: (value: string, options: Options) => boolean): Check {
    return (value, options) => typeof value === 'string' && check(value, options);
}

/** `formatted` dá um valor com máscara, e sua ausência, um sem máscara. */
function mask(value: string, options: Options): boolean {
    return masked(value) === (options['formatted'] === true);
}

function checkPerson(p: Person, options: Options): boolean {
    const keyOk =
        options['pix'] === undefined
            ? p.pix === null
            : p.pix !== null &&
              p.pix.type === options['pix'] &&
              validatePix(p.pix.key).meta?.keyType === options['pix'];
    return (
        isValidCpf(p.cpf) &&
        isValidRg(p.rg) &&
        isValidCnh(p.cnh) &&
        isValidTituloEleitor(p.tituloEleitor) &&
        isValidPis(p.pis) &&
        isValidCns(p.cns) &&
        isValidCep(p.cep) &&
        phoneInfo(p.phone)?.uf === p.uf &&
        phoneInfo(p.mobile)?.type === 'mobile' &&
        (options['uf'] === undefined || p.uf === options['uf']) &&
        (options['sex'] === undefined || p.sex === options['sex']) &&
        (options['minAge'] === undefined || p.age >= (options['minAge'] as number)) &&
        (options['maxAge'] === undefined || p.age <= (options['maxAge'] as number)) &&
        masked(p.cpf) === (options['formatted'] === true) &&
        keyOk
    );
}

function checkCompany(e: Company, options: Options): boolean {
    return (
        isValidCnpj(e.cnpj) &&
        isValidIe(e.ie, e.uf) &&
        isValidCep(e.cep) &&
        phoneInfo(e.phone)?.uf === e.uf &&
        (options['uf'] === undefined || e.uf === options['uf']) &&
        /[A-Z]/.test(e.cnpj) === (options['alphanumeric'] === true) &&
        masked(e.cnpj) === (options['formatted'] === true)
    );
}

function checkVehicle(v: Vehicle, options: Options): boolean {
    return (
        validateLicensePlate(v.licensePlate).meta?.pattern ===
            (options['oldPlate'] === true ? 'old' : 'mercosul') &&
        isValidRenavam(v.renavam) &&
        Number.isInteger(v.modelYear)
    );
}

function checkAccount(c: TestBankAccount, options: Options): boolean {
    const bank = options['bank'];
    return (
        isValidAccount(c.bank, c.branch, c.account) &&
        /^\d{3}$/.test(c.bank) &&
        (bank === undefined || Number(c.bank) === Number(bank)) &&
        c.account.includes('-') === (options['formatted'] === true)
    );
}

/** O validador da saída de cada método: o pacote da Capibr do próprio método. */
export const VALIDATORS: Record<string, Check> = {
    cpf: text((v, o) => isValidCpf(v) && mask(v, o)),
    cnpj: text(
        (v, o) => isValidCnpj(v) && mask(v, o) && /[A-Z]/.test(v) === (o['alphanumeric'] === true),
    ),
    ie: text((v, o) =>
        o['uf'] === undefined
            ? Object.keys(StateEnum).some((uf) => isValidIe(v, uf))
            : isValidIe(v, String(o['uf'])),
    ),
    cnh: text((v) => isValidCnh(v) && /^\d{11}$/.test(v)),
    renavam: text((v) => isValidRenavam(v) && /^\d{11}$/.test(v)),
    licensePlate: text(
        (v, o) =>
            validateLicensePlate(v).meta?.pattern === (o['old'] === true ? 'old' : 'mercosul') &&
            (o['old'] !== true || mask(v, o)),
    ),
    pis: text((v, o) => isValidPis(v) && mask(v, o)),
    cns: text((v, o) => isValidCns(v) && mask(v, o)),
    tituloEleitor: text((v) => isValidTituloEleitor(v) && /^\d{12}$/.test(v)),
    cep: text((v, o) => isValidCep(v) && mask(v, o)),
    phone: text((v, o) => {
        const info = phoneInfo(v);
        return (
            isValidPhone(v) &&
            info?.type === (o['type'] ?? 'mobile') &&
            (o['ddd'] === undefined || info.ddd === o['ddd'])
        );
    }),
    boleto: text((v, o) => validateBoleto(v).meta?.type === (o['type'] ?? 'bank') && mask(v, o)),
    pixKey: text((v, o) => validatePix(v).meta?.keyType === (o['type'] ?? 'evp')),
    chaveNfe: text((v, o) => {
        const info = parseChaveNfe(v);
        return (
            info !== null &&
            info.model === (o['model'] ?? '55') &&
            /[A-Z]/.test(info.issuer) === (o['alphanumeric'] === true) &&
            mask(v, o)
        );
    }),
    bankAccount: (v, o) => checkAccount(v as TestBankAccount, o),
    person: (v, o) => checkPerson(v as Person, o),
    company: (v, o) => checkCompany(v as Company, o),
    vehicle: (v, o) => checkVehicle(v as Vehicle, o),
};
