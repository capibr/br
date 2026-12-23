import { describe, it, expect } from 'vitest';
import * as renavam from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the class, the helpers and the core types', () => {
        expect(Object.keys(renavam).sort()).toEqual(
            [
                'Renavam',
                'ReasonCode',
                'ValidationException',
                'format',
                'generate',
                'isValid',
                'strip',
                'validate',
            ].sort(),
        );
        expect(renavam.ReasonCode).toBe(ReasonCode);
        expect(renavam.ValidationException).toBe(ValidationException);
    });
});
