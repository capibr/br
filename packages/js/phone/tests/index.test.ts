import { describe, it, expect } from 'vitest';
import * as phone from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the class, the helpers and the core types', () => {
        expect(Object.keys(phone).sort()).toEqual(
            [
                'ReasonCode',
                'Phone',
                'ValidationException',
                'format',
                'formatE164',
                'generate',
                'info',
                'isValid',
                'strip',
                'validate',
            ].sort(),
        );
        expect(phone.ReasonCode).toBe(ReasonCode);
        expect(phone.ValidationException).toBe(ValidationException);
    });
});
