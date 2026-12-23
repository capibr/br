import { describe, it, expect } from 'vitest';
import * as cnpj from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the class, the helpers and the core types', () => {
        expect(Object.keys(cnpj).sort()).toEqual(
            [
                'Cnpj',
                'ReasonCode',
                'ValidationException',
                'format',
                'generate',
                'isValid',
                'strip',
                'validate',
            ].sort(),
        );
        expect(cnpj.ReasonCode).toBe(ReasonCode);
        expect(cnpj.ValidationException).toBe(ValidationException);
    });
});
