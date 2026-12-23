import { describe, it, expect } from 'vitest';
import * as chave from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the class, the helpers and the core types', () => {
        expect(Object.keys(chave).sort()).toEqual(
            [
                'ChaveNfe',
                'ReasonCode',
                'ValidationException',
                'format',
                'generate',
                'isValid',
                'parse',
                'strip',
                'validate',
            ].sort(),
        );
        expect(chave.ReasonCode).toBe(ReasonCode);
        expect(chave.ValidationException).toBe(ValidationException);
    });
});
