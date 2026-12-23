import { describe, it, expect } from 'vitest';
import { ReasonCode } from '../src/contracts/reason-code.js';
import { ValidationException } from '../src/exceptions/validation-exception.js';

describe('ReasonCode', () => {
    it('holds the six stable codes shared by every language', () => {
        expect(ReasonCode).toEqual({
            InvalidFormat: 'invalid_format',
            WrongLength: 'wrong_length',
            BadCheckDigit: 'bad_check_digit',
            UnknownUf: 'unknown_uf',
            KnownInvalid: 'known_invalid',
            Denied: 'denied',
        });
    });
});

describe(ValidationException.name, () => {
    it('carries the document, the reason and the normalized value', () => {
        const e = new ValidationException('cpf', ReasonCode.WrongLength, '123');
        expect(e).toBeInstanceOf(Error);
        expect(e.name).toBe('ValidationException');
        expect(e.message).toBe('cpf: wrong_length');
        expect(e.document).toBe('cpf');
        expect(e.reason).toBe('wrong_length');
        expect(e.normalized).toBe('123');
    });
});
