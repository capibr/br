import { describe, it, expect } from 'vitest';
import * as pcc from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the class, the helpers and the core types', () => {
        expect(Object.keys(pcc).sort()).toEqual(
            [
                'PixCopiaECola',
                'ReasonCode',
                'ValidationException',
                'build',
                'format',
                'generate',
                'isValid',
                'parse',
                'strip',
                'validate',
            ].sort(),
        );
        expect(pcc.ReasonCode).toBe(ReasonCode);
        expect(pcc.ValidationException).toBe(ValidationException);
    });
});
