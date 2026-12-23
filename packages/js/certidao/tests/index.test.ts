import { describe, it, expect } from 'vitest';
import * as certidao from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the class, the helpers and the core types', () => {
        expect(Object.keys(certidao).sort()).toEqual(
            [
                'Certidao',
                'ReasonCode',
                'ValidationException',
                'format',
                'generate',
                'isValid',
                'strip',
                'validate',
            ].sort(),
        );
        expect(certidao.ReasonCode).toBe(ReasonCode);
        expect(certidao.ValidationException).toBe(ValidationException);
    });
});
