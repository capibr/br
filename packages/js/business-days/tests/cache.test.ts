import { afterEach, describe, it, expect, vi } from 'vitest';
import { holidays } from '@capibr/holidays';
import { addBusinessDays, businessDaysBetween, isBusinessDay } from '../src/business-days.js';

// Embrulha holidays() num espião que chama a função real, para contar as chamadas.
vi.mock('@capibr/holidays', async (importOriginal) => {
    const actual = await importOriginal<typeof import('@capibr/holidays')>();
    return { ...actual, holidays: vi.fn(actual.holidays) };
});

afterEach(() => {
    vi.mocked(holidays).mockClear();
});

describe('holiday cache', () => {
    it('computes the holidays of each year once per call of addBusinessDays()', () => {
        // De 2026-01-01 a 2028: três anos, uma chamada de holidays() para cada.
        expect(addBusinessDays('2026-01-01', 600, { uf: 'SP', optional: true })).toBe(
            addBusinessDays('2026-01-01', 600, { uf: 'sp', optional: true }),
        );
        expect(vi.mocked(holidays).mock.calls).toEqual([
            [2026, { uf: 'SP' }],
            [2027, { uf: 'SP' }],
            [2028, { uf: 'SP' }],
            [2026, { uf: 'sp' }],
            [2027, { uf: 'sp' }],
            [2028, { uf: 'sp' }],
        ]);
    });

    it('computes the holidays of each year once per call of businessDaysBetween()', () => {
        expect(businessDaysBetween('2026-12-31', '2025-01-01')).toBe(-506);
        expect(vi.mocked(holidays).mock.calls).toEqual([
            [2026, { uf: null }],
            [2025, { uf: null }],
        ]);
    });

    it('asks nothing for a weekend day', () => {
        expect(isBusinessDay('2026-01-03')).toBe(false);
        expect(holidays).not.toHaveBeenCalled();
        expect(isBusinessDay('2026-01-02')).toBe(true);
        expect(holidays).toHaveBeenCalledOnce();
    });
});
