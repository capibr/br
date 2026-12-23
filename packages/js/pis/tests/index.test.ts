import { describe, it, expect } from 'vitest';
import * as pis from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the class, the helpers and the core types', () => {
        expect(Object.keys(pis).sort()).toEqual(
            [
                'Pis',
                'ReasonCode',
                'ValidationException',
                'format',
                'generate',
                'isValid',
                'strip',
                'validate',
            ].sort(),
        );
        expect(pis.ReasonCode).toBe(ReasonCode);
        expect(pis.ValidationException).toBe(ValidationException);
    });
});
