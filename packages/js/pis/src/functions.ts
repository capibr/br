import type { ValidationResult } from '@capibr/core';
import { Pis } from './pis.js';

/** True when `value` is a valid PIS/PASEP/NIT, masked or not. */
export function isValid(value: string): boolean {
    return new Pis(value).isValid();
}

/** Valida `value` e devolve o resultado detalhado (valid, reason, normalized, meta). */
export function validate(value: string): ValidationResult {
    return new Pis(value).validate();
}

/** Applies the mask 000.00000.00-0 (best-effort: a value that does not fit is returned stripped). */
export function format(value: string): string {
    return new Pis(value).format();
}

/** Remove todo caractere que não é dígito. */
export function strip(value: string): string {
    return new Pis(value).strip();
}

/** Generates a valid PIS/PASEP, masked when `formatted` is true. */
export function generate(formatted = false): string {
    return Pis.generate(formatted);
}
