import type { ValidationResult } from '@capibr/core';
import { Cep } from './cep.js';

/** True when `value` is a valid CEP, masked or not. */
export function isValid(value: string): boolean {
    return new Cep(value).isValid();
}

/** Valida `value` e devolve o resultado detalhado (valid, reason, normalized, meta). */
export function validate(value: string): ValidationResult {
    return new Cep(value).validate();
}

/** Applies the mask 00000-000 (best-effort: a value that does not fit is returned stripped). */
export function format(value: string): string {
    return new Cep(value).format();
}

/** Remove todo caractere que não é dígito. */
export function strip(value: string): string {
    return new Cep(value).strip();
}

/** Generates a valid CEP, masked when `formatted` is true. */
export function generate(formatted = false): string {
    return Cep.generate(formatted);
}
