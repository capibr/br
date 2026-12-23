import { describe, it, expect } from 'vitest';
import * as ie from '../src/index.js';
import { ReasonCode, ValidationException } from '@capibr/core';

describe('package entry point', () => {
    it('exports the class, the helpers, the states, the exception and the core types', () => {
        expect(Object.keys(ie).sort()).toEqual(
            [
                'Ie',
                'InvalidStateRuleException',
                'ReasonCode',
                'StateEnum',
                'ValidationException',
                'format',
                'generate',
                'isValid',
                'strip',
                'validate',
            ].sort(),
        );
        expect(ie.ReasonCode).toBe(ReasonCode);
        expect(ie.ValidationException).toBe(ValidationException);
        expect(Object.keys(ie.StateEnum)).toHaveLength(27);
    });
});
