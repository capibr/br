import { describe, it, expect } from 'vitest';
import * as paymentCard from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the class, the helpers and the core types', () => {
        expect(Object.keys(paymentCard).sort()).toEqual(
            [
                'PaymentCard',
                'ReasonCode',
                'ValidationException',
                'format',
                'generate',
                'isValid',
                'strip',
                'validate',
            ].sort(),
        );
        expect(paymentCard.ReasonCode).toBe(ReasonCode);
        expect(paymentCard.ValidationException).toBe(ValidationException);
    });
});
