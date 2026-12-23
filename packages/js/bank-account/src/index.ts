export {
    format,
    generate,
    isSupported,
    isValid,
    strip,
    supportedBanks,
    validate,
} from './conta-bancaria.js';
export type {
    AgenciaConta,
    ContaBancariaField,
    ContaBancariaReason,
    ContaBancariaResult,
} from './types.js';

// Reexportados de @capibr/core para bastar um único import.
export { ReasonCode } from '@capibr/core';
