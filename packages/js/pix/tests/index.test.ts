import { describe, it, expect } from 'vitest';
import * as pix from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the class, the helpers and the core types', () => {
        expect(Object.keys(pix).sort()).toEqual(
            [
                'Pix',
                'ReasonCode',
                'ValidationException',
                'format',
                'generate',
                'isValid',
                'strip',
                'validate',
            ].sort(),
        );
        expect(pix.ReasonCode).toBe(ReasonCode);
        expect(pix.ValidationException).toBe(ValidationException);
    });
});
