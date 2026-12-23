import { describe, it, expect } from 'vitest';
import * as cep from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the class, the helpers and the core types', () => {
        expect(Object.keys(cep).sort()).toEqual(
            [
                'Cep',
                'ReasonCode',
                'ValidationException',
                'format',
                'generate',
                'isValid',
                'strip',
                'validate',
            ].sort(),
        );
        expect(cep.ReasonCode).toBe(ReasonCode);
        expect(cep.ValidationException).toBe(ValidationException);
    });
});
