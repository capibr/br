import type { ValidationResult } from '@capibr/core';
import { Telefone } from './telefone.js';
import type { TelefoneInfo, TelefoneType } from './types.js';

/** `true` quando `value` é um número de telefone brasileiro válido, com ou sem máscara. */
export function isValid(value: string): boolean {
    return new Telefone(value).isValid();
}

/** Valida `value` e devolve o resultado detalhado (valid, reason, normalized, meta). */
export function validate(value: string): ValidationResult {
    return new Telefone(value).validate();
}

/** Tipo, código de área e estado de um número válido, ou `null` quando ele não é válido. */
export function info(value: string): TelefoneInfo | null {
    return new Telefone(value).info();
}

/**
 * Forma nacional: `(11) 2345-6789`, `(11) 98765-4321`, `0800 123 4567` (melhor esforço: um
 * valor que não cabe em nenhuma máscara volta limpo).
 */
export function format(value: string): string {
    return new Telefone(value).format();
}

/** Forma E.164 (`+5511987654321`) para números com código de área; os outros voltam limpos. */
export function formatE164(value: string): string {
    return new Telefone(value).formatE164();
}

/**
 * Forma nacional sem separadores: tira espaços em branco, pontos, hífens, parênteses, o código
 * do país e o prefixo nacional (com ou sem código de seleção de prestadora).
 */
export function strip(value: string): string {
    return new Telefone(value).strip();
}

/** Gera um número válido do tipo `type`, com `ddd` quando ele tem código de área. */
export function generate(
    type: TelefoneType = 'mobile',
    ddd: string | number | null = null,
    formatted = false,
): string {
    return Telefone.generate(type, ddd, formatted);
}
