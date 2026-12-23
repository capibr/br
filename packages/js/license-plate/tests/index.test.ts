import { describe, it, expect } from 'vitest';
import * as placa from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the class, the helpers and the core types', () => {
        expect(Object.keys(placa).sort()).toEqual(
            [
                'Placa',
                'ReasonCode',
                'ValidationException',
                'format',
                'generate',
                'isValid',
                'strip',
                'validate',
            ].sort(),
        );
        expect(placa.ReasonCode).toBe(ReasonCode);
        expect(placa.ValidationException).toBe(ValidationException);
    });
});
