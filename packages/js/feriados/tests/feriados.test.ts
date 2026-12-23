import { describe, expect, it } from 'vitest';
import { holidays, isHoliday, nextHoliday } from '../src/feriados.js';
import { RULES } from '../src/rules.js';
import { UFS } from '../src/types.js';

describe('holidays', () => {
    it('lists the national holidays and optional days off of a year, sorted', () => {
        const list = holidays(2026);
        expect(list).toHaveLength(13);
        expect(list[0]).toEqual({
            date: '2026-01-01',
            name: 'Confraternização Universal',
            type: 'national',
            uf: null,
            law: 'Lei nº 662/1949, art. 1º (redação da Lei nº 10.607/2002)',
        });
        expect(list.map((h) => h.date)).toEqual([...list.map((h) => h.date)].sort());
    });

    it('adds the holidays of one state only', () => {
        const sp = holidays(2026, { uf: 'SP' });
        expect(sp.filter((h) => h.type === 'state').map((h) => h.uf)).toEqual(['SP']);
        expect(holidays(2026, { uf: null })).toEqual(holidays(2026));
        expect(holidays(2026, {})).toEqual(holidays(2026));
    });

    it('reads the UF ignoring case and the whitespace trim() removes', () => {
        expect(holidays(2026, { uf: '\t\n\r\0\v sp \v\0\r\n\t' })).toEqual(
            holidays(2026, { uf: 'SP' }),
        );
        expect(holidays(2026, { uf: 'Sp' })).toEqual(holidays(2026, { uf: 'SP' }));
    });

    it('rejects an unknown UF', () => {
        expect(() => holidays(2026, { uf: 'XX' })).toThrow(new RangeError('Unknown UF "XX".'));
        expect(() => holidays(2026, { uf: ' ' })).toThrow(RangeError);
        expect(() => holidays(2026, { uf: 'S P' })).toThrow(RangeError);
        expect(() => holidays(2026, { uf: 'ßP' })).toThrow(RangeError);
        expect(() => holidays(2026, { uf: 35 as unknown as string })).toThrow(
            new TypeError('The UF must be a string.'),
        );
    });

    it('keeps one entry per date: national, then state, then optional, then rule order', () => {
        const ac = holidays(2011, { uf: 'AC' });
        expect(ac.filter((h) => h.date === '2011-03-08')).toEqual([
            expect.objectContaining({ type: 'state', name: 'Dia Internacional da Mulher' }),
        ]);
        const y2000 = holidays(2000);
        expect(y2000.filter((h) => h.date === '2000-04-21')).toEqual([
            expect.objectContaining({
                type: 'national',
                name: 'Paixão de Cristo (Sexta-feira Santa)',
            }),
        ]);
        const ap = holidays(2024, { uf: 'AP' });
        expect(ap.filter((h) => h.date === '2024-11-20')).toEqual([
            expect.objectContaining({ type: 'national', uf: null }),
        ]);
        const ap2023 = holidays(2023, { uf: 'AP' });
        expect(ap2023.filter((h) => h.date === '2023-11-20')).toEqual([
            expect.objectContaining({ type: 'state', uf: 'AP' }),
        ]);
    });

    it('applies each rule from the date its law took effect', () => {
        expect(holidays(2019, { uf: 'ES' }).some((h) => h.uf === 'ES')).toBe(false);
        expect(holidays(2020, { uf: 'ES' }).filter((h) => h.uf === 'ES')).toEqual([
            expect.objectContaining({ date: '2020-04-20' }),
        ]);
        expect(holidays(2024, { uf: 'TO' }).some((h) => h.date === '2024-08-15')).toBe(false);
        expect(holidays(2008, { uf: 'RJ' }).some((h) => h.date === '2008-04-23')).toBe(true);
        expect(holidays(2007, { uf: 'RJ' }).some((h) => h.date === '2007-04-23')).toBe(false);
    });

    it('checks the year', () => {
        expect(() => holidays(1949)).toThrow(RangeError);
    });
});

describe('isHoliday', () => {
    it('answers for national, state and optional days', () => {
        expect(isHoliday('2026-04-21')).toBe(true);
        expect(isHoliday('2026-04-22')).toBe(false);
        expect(isHoliday('2026-02-16')).toBe(false);
        expect(isHoliday('2026-02-16', { optional: false })).toBe(false);
        expect(isHoliday('2026-02-16', { optional: true })).toBe(true);
        expect(isHoliday('2026-04-21', { optional: true })).toBe(true);
        expect(isHoliday('2026-07-09', { uf: 'SP' })).toBe(true);
        expect(isHoliday('2026-07-09')).toBe(false);
    });

    it('takes a Date as its local calendar day', () => {
        expect(isHoliday(new Date(2026, 11, 25, 23, 30))).toBe(true);
        expect(isHoliday(new Date(2026, 11, 26, 0, 30))).toBe(false);
    });

    it('rejects a bad date', () => {
        expect(() => isHoliday('2026-02-30')).toThrow(RangeError);
    });
});

describe('nextHoliday', () => {
    it('finds the next holiday after a date, crossing the year', () => {
        expect(nextHoliday('2026-04-20').date).toBe('2026-04-21');
        expect(nextHoliday('2026-04-21').date).toBe('2026-05-01');
        expect(nextHoliday('2026-12-25').date).toBe('2027-01-01');
        expect(nextHoliday(new Date(2026, 11, 24)).date).toBe('2026-12-25');
    });

    it('skips optional days off unless asked', () => {
        expect(nextHoliday('2026-02-01').date).toBe('2026-04-03');
        expect(nextHoliday('2026-02-01', { optional: true }).date).toBe('2026-02-16');
    });

    it('sees the state holidays of the UF', () => {
        expect(nextHoliday('2026-07-01', { uf: 'SP' })).toEqual(
            expect.objectContaining({ date: '2026-07-09', type: 'state', uf: 'SP' }),
        );
        expect(nextHoliday('2026-07-01').date).toBe('2026-09-07');
    });

    it('throws when there is no holiday left up to 9999', () => {
        expect(nextHoliday('9999-12-24').date).toBe('9999-12-25');
        expect(() => nextHoliday('9999-12-25')).toThrow(
            new RangeError('No holiday after 9999-12-25 up to the year 9999.'),
        );
    });
});

describe('rules in time', () => {
    it('applies every rule from its first year on, and not the year before', () => {
        for (const rule of RULES) {
            const uf = rule.uf ?? undefined;
            const has = (year: number) =>
                holidays(year, { uf }).some((h) => h.name === rule.name && h.uf === rule.uf);
            if (rule.since > 1950) {
                expect(has(rule.since - 1), `${rule.id} before ${rule.since}`).toBe(false);
            }
            const first = Math.max(rule.since, 1950);
            // Consciência Negra of AP and MT gives way to the national one from 2024 on.
            if (
                first < 2024 ||
                rule.id === 'consciencia-negra' ||
                rule.month !== 11 ||
                rule.day !== 20
            ) {
                expect(has(first), `${rule.id} in ${first}`).toBe(true);
            }
        }
    });
});

describe('UFs', () => {
    it('accepts each of the 27, in any case', () => {
        for (const uf of UFS) {
            expect(holidays(2026, { uf: uf.toLowerCase() })).toEqual(holidays(2026, { uf }));
        }
        // GO, MG, PR and SC have no state holiday of their own.
        for (const uf of ['GO', 'MG', 'PR', 'SC']) {
            expect(holidays(2026, { uf })).toEqual(holidays(2026));
        }
    });
});
