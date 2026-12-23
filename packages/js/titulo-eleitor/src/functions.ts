import type { ValidationResult } from '@capibr/core';
import { TituloEleitor } from './titulo-eleitor.js';

/** True when `value` is a valid título de eleitor, with separators or not. */
export function isValid(value: string): boolean {
    return new TituloEleitor(value).isValid();
}

/** Valida `value` e devolve o resultado detalhado (valid, reason, normalized, meta). */
export function validate(value: string): ValidationResult {
    return new TituloEleitor(value).validate();
}

/**
 * The título de eleitor has no canonical mask: returns the digits alone, like {@link strip}.
 * Kept so every Capibr package has the same helpers.
 */
export function format(value: string): string {
    return new TituloEleitor(value).format();
}

/** Remove todo caractere que não é dígito. */
export function strip(value: string): string {
    return new TituloEleitor(value).strip();
}

/** Generates a valid título de eleitor (`formatted` changes nothing: there is no mask). */
export function generate(formatted?: boolean): string {
    return TituloEleitor.generate(formatted);
}
