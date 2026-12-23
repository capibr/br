import { describe, it, expect } from 'vitest';
import * as cnh from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the class, the helpers and the core types', () => {
        expect(Object.keys(cnh).sort()).toEqual(
            [
                'Cnh',
                'ReasonCode',
                'ValidationException',
                'format',
                'generate',
                'isValid',
                'strip',
                'validate',
            ].sort(),
        );
        expect(cnh.ReasonCode).toBe(ReasonCode);
        expect(cnh.ValidationException).toBe(ValidationException);
    });
});
