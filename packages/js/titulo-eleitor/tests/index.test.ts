import { describe, it, expect } from 'vitest';
import * as tituloEleitor from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the class, the helpers and the core types', () => {
        expect(Object.keys(tituloEleitor).sort()).toEqual(
            [
                'TituloEleitor',
                'ReasonCode',
                'ValidationException',
                'format',
                'generate',
                'isValid',
                'strip',
                'validate',
            ].sort(),
        );
        expect(tituloEleitor.ReasonCode).toBe(ReasonCode);
        expect(tituloEleitor.ValidationException).toBe(ValidationException);
    });
});
