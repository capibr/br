export { Telefone } from './telefone.js';
export { format, formatE164, generate, info, isValid, strip, validate } from './functions.js';
export type { ShortCodeType, TelefoneInfo, TelefoneType } from './types.js';

// Reexportados de @capibr/core para bastar um único import.
export { ReasonCode, ValidationException } from '@capibr/core';
export type { DocumentMeta, ValidationResult } from '@capibr/core';
