import { describe, it, expect } from 'vitest';
import * as licensePlate from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the class, the helpers and the core types', () => {
        expect(Object.keys(licensePlate).sort()).toEqual(
            [
                'LicensePlate',
                'ReasonCode',
                'ValidationException',
                'format',
                'generate',
                'isValid',
                'strip',
                'validate',
            ].sort(),
        );
        expect(licensePlate.ReasonCode).toBe(ReasonCode);
        expect(licensePlate.ValidationException).toBe(ValidationException);
    });
});
