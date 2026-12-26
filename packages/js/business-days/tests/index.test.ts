import { describe, expect, it } from 'vitest';
import * as api from '../src/index.js';

describe('public API', () => {
    it('exports the four functions', () => {
        expect(Object.keys(api).sort()).toEqual([
            'addBusinessDays',
            'businessDaysBetween',
            'isBusinessDay',
            'nextBusinessDay',
        ]);
    });
});
