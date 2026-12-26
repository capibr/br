import { describe, it, expect } from 'vitest';
import * as chaveNfe from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the class, the helpers and the core types', () => {
        expect(Object.keys(chaveNfe).sort()).toEqual(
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
        expect(chaveNfe.ReasonCode).toBe(ReasonCode);
        expect(chaveNfe.ValidationException).toBe(ValidationException);
    });
});
