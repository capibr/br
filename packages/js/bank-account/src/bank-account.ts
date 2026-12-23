import { randomDigits, ReasonCode } from '@capibr/core';
import { RULES, type BankRule } from './rules.js';
import type {
    AgenciaConta,
    ContaBancariaField,
    ContaBancariaReason,
    ContaBancariaResult,
} from './types.js';

/** Uma agência ou conta lida como o banco a organiza: o número e o dígito verificador. */
interface Field {
    readonly number: string;
    readonly dv: string | null;
}

/**
 * Lê o código de um banco como foi digitado: um número, ou uma string de 1 a 3 dígitos com
 * espaços em branco ASCII opcionais em volta (`' 1 '`, `'001'`). Devolve o código de três
 * dígitos completado com zeros, ou `null` quando o valor não tem essa forma.
 */
function normalizeBank(bank: unknown): string | null {
    if (typeof bank === 'number') {
        return normalizeBank(String(bank));
    }
    if (typeof bank !== 'string') {
        return null;
    }
    const value = bank.replace(/[\t\n\v\f\r ]/g, '');
    return /^\d{1,3}$/.test(value) ? value.padStart(3, '0') : null;
}

/** A regra de um banco suportado, ou `undefined`. */
function ruleOf(bank: unknown): BankRule | undefined {
    // String(null) é 'null', que não é chave.
    return RULES.get(String(normalizeBank(bank)));
}

/**
 * O número de uma agência ou conta, completado com zeros até `max` dígitos, com o dígito
 * verificador.
 */
function readNumber(
    number: string,
    dv: string | null,
    min: number,
    max: number,
): Field | ContaBancariaReason {
    if (/\D/.test(number)) {
        return ReasonCode.InvalidFormat;
    }
    if (number.length < min || number.length > max) {
        return ReasonCode.WrongLength;
    }
    return { number: number.padStart(max, '0'), dv };
}

/**
 * Separa uma agência ou conta já limpa em número (completado com zeros até `max` dígitos) e
 * dígito verificador, ou dá o motivo de não conseguir lê-la: `wrong_length` quando está vazia
 * ou o número tem menos de `min` ou mais de `max` dígitos, `invalid_format` quando o número
 * tem um caractere que não é dígito ou o dígito verificador não é um de `dvChars`.
 *
 * @param dvChars Os caracteres que o dígito verificador pode ser, ou `null` quando o campo
 *   não tem dígito verificador.
 */
function readField(
    value: string,
    dvChars: string | null,
    min: number,
    max: number,
): Field | ContaBancariaReason {
    if (dvChars === null) {
        return readNumber(value, null, min, max);
    }
    // Um valor vazio dá um dígito verificador vazio, que includes() aceita: o número vazio
    // então é wrong_length.
    const dv = value.slice(-1);
    if (!dvChars.includes(dv)) {
        return ReasonCode.InvalidFormat;
    }
    return readNumber(value.slice(0, -1), dv, min, max);
}

/** Os caracteres que o dígito verificador do banco pode ser: os dígitos e a letra do banco. */
function dvChars(rule: BankRule): string {
    return `0123456789${rule.letter ?? ''}`;
}

function readAgency(rule: BankRule, value: string): Field | ContaBancariaReason {
    return readField(value, rule.agencyDv === null ? null : dvChars(rule), 4, 4);
}

function readAccount(rule: BankRule, value: string): Field | ContaBancariaReason {
    return readField(value, dvChars(rule), 1, rule.accountLength);
}

function mask(field: Field): string {
    return field.dv === null ? field.number : `${field.number}-${field.dv}`;
}

/**
 * Tira espaços em branco ASCII, pontos e hífens e põe as letras ASCII em maiúscula
 * (`'1234-x'` dá `'1234X'`). Qualquer outro caractere fica, para que a validação o aponte
 * como invalid_format. Um valor que não é string (quem chama em JavaScript puro) dá `''`.
 */
export function strip(value: string): string {
    if (typeof value !== 'string') {
        return '';
    }
    return value.replace(/[\t\n\v\f\r .-]/g, '').replace(/[a-z]/g, (c) => c.toUpperCase());
}

/**
 * Valida a agência e a conta de um banco, dígitos verificadores incluídos.
 *
 * O banco escolhe a regra (veja {@link supportedBanks}); um banco cuja regra este pacote não
 * implementa é `unsupported_bank`, nunca válido. A agência é conferida primeiro, depois a
 * conta, cada uma pelo formato, pelo tamanho e por fim pelo dígito verificador; `field` diz a
 * qual das duas o motivo se refere.
 *
 * @param bank O código COMPE como número (`1`) ou string (`'001'`).
 * @param agencia A agência, com o dígito verificador quando a agência do banco tem um
 *   (`'1234-3'` no Banco do Brasil, `'1234'` no Itaú).
 * @param conta A conta com o dígito verificador (`'12345-6'`); os zeros à esquerda podem
 *   ficar de fora.
 */
export function validate(
    bank: string | number,
    agencia: string,
    conta: string,
): ContaBancariaResult {
    const ag = strip(agencia);
    const ct = strip(conta);
    const code = normalizeBank(bank);
    const result = (
        reason: ContaBancariaReason | null,
        field: ContaBancariaField | null,
    ): ContaBancariaResult => ({
        valid: reason === null,
        reason,
        field,
        bank: code,
        agencia: ag,
        conta: ct,
    });

    const rule = ruleOf(bank);
    if (rule === undefined) {
        return result('unsupported_bank', 'bank');
    }
    const agency = readAgency(rule, ag);
    if (typeof agency === 'string') {
        return result(agency, 'agencia');
    }
    const account = readAccount(rule, ct);
    if (typeof account === 'string') {
        return result(account, 'conta');
    }
    if (rule.agencyDv !== null && !rule.agencyDv(agency.number).includes(agency.dv as string)) {
        return result(ReasonCode.BadCheckDigit, 'agencia');
    }
    if (!rule.accountDv(agency.number, account.number).includes(account.dv as string)) {
        return result(ReasonCode.BadCheckDigit, 'conta');
    }
    return result(null, null);
}

/** `true` quando a agência e a conta de `bank` são válidas, dígitos verificadores incluídos. */
export function isValid(bank: string | number, agencia: string, conta: string): boolean {
    return validate(bank, agencia, conta).valid;
}

/**
 * A agência e a conta no layout do banco: o número completado com zeros até o tamanho do
 * banco, depois um hífen e o dígito verificador (`{ agencia: '1234-3', conta: '00012345-5' }`).
 * Melhor esforço, não confere os dígitos: um campo que não dá para ler, ou os dois campos de
 * um banco não suportado, voltam como {@link strip} os devolve.
 */
export function format(bank: string | number, agencia: string, conta: string): AgenciaConta {
    const ag = strip(agencia);
    const ct = strip(conta);
    const rule = ruleOf(bank);
    if (rule === undefined) {
        return { agencia: ag, conta: ct };
    }
    const agency = readAgency(rule, ag);
    const account = readAccount(rule, ct);
    return {
        agencia: typeof agency === 'string' ? ag : mask(agency),
        conta: typeof account === 'string' ? ct : mask(account),
    };
}

/**
 * Gera uma agência e uma conta válidas de um banco suportado, para dados de teste. Um dígito
 * verificador do Bradesco que pode ser `0` ou `P` sai como `0`.
 *
 * @param formatted Quando `true`, devolve como {@link format} as devolve; senão, sem máscara.
 * @throws RangeError Quando o banco não é suportado.
 */
export function generate(bank: string | number, formatted = false): AgenciaConta {
    const rule = ruleOf(bank);
    if (rule === undefined) {
        throw new RangeError(`conta-bancaria: unsupported bank ${JSON.stringify(bank)}`);
    }
    const agency = randomDigits(4);
    const account = randomDigits(rule.accountLength);
    const agencia = rule.agencyDv === null ? agency : agency + (rule.agencyDv(agency)[0] as string);
    const conta = account + (rule.accountDv(agency, account)[0] as string);
    return formatted ? format(bank, agencia, conta) : { agencia, conta };
}

/**
 * Os códigos COMPE dos bancos cujos dígitos verificadores este pacote confere, em ordem crescente.
 */
export function supportedBanks(): string[] {
    return [...RULES.keys()];
}

/** `true` quando `bank` é um dos {@link supportedBanks} (`1`, `'001'`, `' 341 '`). */
export function isSupported(bank: string | number): boolean {
    return ruleOf(bank) !== undefined;
}
