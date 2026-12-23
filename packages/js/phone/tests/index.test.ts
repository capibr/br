import { describe, it, expect } from 'vitest';
import * as telefone from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the class, the helpers and the core types', () => {
        expect(Object.keys(telefone).sort()).toEqual(
            [
                'ReasonCode',
                'Telefone',
                'ValidationException',
                'format',
                'formatE164',
                'generate',
                'info',
                'isValid',
                'strip',
                'validate',
            ].sort(),
        );
        expect(telefone.ReasonCode).toBe(ReasonCode);
        expect(telefone.ValidationException).toBe(ValidationException);
    });
});
