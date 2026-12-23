import { describe, it, expect } from 'vitest';
import { ReasonCode } from '@capibr/core';
import * as contaBancaria from '../src/index.js';

describe('package entry point', () => {
    it('exports the functions and ReasonCode, and nothing else', () => {
        expect(Object.keys(contaBancaria).sort()).toEqual(
            [
                'ReasonCode',
                'format',
                'generate',
                'isSupported',
                'isValid',
                'strip',
                'supportedBanks',
                'validate',
            ].sort(),
        );
        expect(contaBancaria.ReasonCode).toBe(ReasonCode);
    });
});
