import type { ValidationResult } from '@capibr/core';
import { Placa } from './placa.js';

/** True when `value` is a valid plate, with or without separators. */
export function isValid(value: string): boolean {
    return new Placa(value).isValid();
}

/** Validates `value` and returns the rich result (valid, reason, normalized, meta). */
export function validate(value: string): ValidationResult {
    return new Placa(value).validate();
}

/** The Mercosul plate has no separator: returns the normalized plate. */
export function format(value: string): string {
    return new Placa(value).format();
}

/** Uppercases the letters and removes every character that is not A-Z or 0-9. */
export function strip(value: string): string {
    return new Placa(value).strip();
}

/** Generates a valid plate in the Mercosul layout (LLLNLNN). */
export function generate(formatted?: boolean): string {
    return Placa.generate(formatted);
}
