import { describe, it, expect } from 'vitest';
import * as gerador from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the generators, withSeed and the core types', () => {
        expect(Object.keys(gerador).sort()).toEqual(
            [
                'ReasonCode',
                'ValidationException',
                'cartao',
                'empresa',
                'pessoa',
                'veiculo',
                'withSeed',
            ].sort(),
        );
        expect(gerador.ReasonCode).toBe(ReasonCode);
        expect(gerador.ValidationException).toBe(ValidationException);
    });
});
