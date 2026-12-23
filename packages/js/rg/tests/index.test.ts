import { describe, it, expect } from 'vitest';
import * as rg from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the class, the helpers and the core types', () => {
        expect(Object.keys(rg).sort()).toEqual(
            [
                'ReasonCode',
                'Rg',
                'ValidationException',
                'format',
                'generate',
                'info',
                'isValid',
                'strip',
                'validate',
            ].sort(),
        );
        expect(rg.ReasonCode).toBe(ReasonCode);
        expect(rg.ValidationException).toBe(ValidationException);
    });
});
