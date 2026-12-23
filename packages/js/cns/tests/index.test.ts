import { describe, it, expect } from 'vitest';
import * as cns from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the class, the helpers and the core types', () => {
        expect(Object.keys(cns).sort()).toEqual(
            [
                'Cns',
                'ReasonCode',
                'ValidationException',
                'format',
                'generate',
                'isValid',
                'strip',
                'validate',
            ].sort(),
        );
        expect(cns.ReasonCode).toBe(ReasonCode);
        expect(cns.ValidationException).toBe(ValidationException);
    });
});
