import { describe, expect, it } from 'vitest';
import * as api from '../src/index.js';

describe('public API', () => {
    it('exports the functions and the list of UFs', () => {
        expect(Object.keys(api).sort()).toEqual([
            'UFS',
            'easter',
            'holidays',
            'isHoliday',
            'nextHoliday',
        ]);
        expect(api.UFS).toHaveLength(27);
        expect([...api.UFS].sort()).toEqual([...api.UFS]);
    });
});
