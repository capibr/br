import { describe, it, expect } from 'vitest';
import { ReasonCode } from '@capibr/core';
import * as bankAccount from '../src/index.js';

describe('package entry point', () => {
    it('exports the functions and ReasonCode, and nothing else', () => {
        expect(Object.keys(bankAccount).sort()).toEqual(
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
        expect(bankAccount.ReasonCode).toBe(ReasonCode);
    });
});
