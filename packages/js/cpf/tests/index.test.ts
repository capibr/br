import { describe, it, expect } from 'vitest';
import * as cpf from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the class, the helpers and the core types', () => {
        expect(Object.keys(cpf).sort()).toEqual(
            [
                'Cpf',
                'ReasonCode',
                'ValidationException',
                'format',
                'generate',
                'isValid',
                'strip',
                'validate',
            ].sort(),
        );
        expect(cpf.ReasonCode).toBe(ReasonCode);
        expect(cpf.ValidationException).toBe(ValidationException);
    });
});
