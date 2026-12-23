import { describe, it, expect } from 'vitest';
import * as boleto from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the class, the helpers and the core types', () => {
        expect(Object.keys(boleto).sort()).toEqual(
            [
                'Boleto',
                'ReasonCode',
                'ValidationException',
                'format',
                'generate',
                'isValid',
                'parse',
                'strip',
                'toBarcode',
                'toLinhaDigitavel',
                'validate',
            ].sort(),
        );
        expect(boleto.ReasonCode).toBe(ReasonCode);
        expect(boleto.ValidationException).toBe(ValidationException);
    });
});
