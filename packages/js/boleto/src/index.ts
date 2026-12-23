export { Boleto } from './boleto.js';
export type { BoletoInfo, BoletoType } from './boleto.js';
export {
    format,
    generate,
    isValid,
    parse,
    strip,
    toBarcode,
    toLinhaDigitavel,
    validate,
} from './functions.js';

// Reexportados de @capibr/core para bastar um único import.
export { ReasonCode, ValidationException } from '@capibr/core';
export type { DocumentMeta, ValidationResult } from '@capibr/core';
