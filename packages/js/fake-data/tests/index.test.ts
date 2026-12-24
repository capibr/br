import { describe, it, expect } from 'vitest';
import * as fakeData from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the generators, withSeed and the core types', () => {
        expect(Object.keys(fakeData).sort()).toEqual(
            [
                'ReasonCode',
                'ValidationException',
                'paymentCard',
                'company',
                'person',
                'vehicle',
                'withSeed',
            ].sort(),
        );
        expect(fakeData.ReasonCode).toBe(ReasonCode);
        expect(fakeData.ValidationException).toBe(ValidationException);
    });
});
