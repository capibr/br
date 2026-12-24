import { describe, it, expect } from 'vitest';
import { TABLE } from '../src/table.js';

describe('the embedded table', () => {
    it('has the 619 entries of the Tabela de CFOP v2.10', () => {
        expect(TABLE).toHaveLength(619);
        const byDigit: Record<string, number> = {};
        for (const entry of TABLE) {
            byDigit[entry.code.charAt(0)] = (byDigit[entry.code.charAt(0)] ?? 0) + 1;
        }
        expect(byDigit).toEqual({ '1': 131, '2': 125, '3': 32, '5': 154, '6': 149, '7': 28 });
    });

    it('counts the indicators of the source', () => {
        const count = (pick: (entry: (typeof TABLE)[number]) => boolean): number =>
            TABLE.filter(pick).length;
        expect(count((entry) => entry.allowedInNfe)).toBe(585);
        expect(count((entry) => entry.communication)).toBe(15);
        expect(count((entry) => entry.transport)).toBe(23);
        expect(count((entry) => entry.goodsReturn)).toBe(105);
        expect(count((entry) => entry.shipmentReturn)).toBe(64);
        expect(count((entry) => entry.annulment)).toBe(18);
        expect(count((entry) => entry.shipment)).toBe(52);
        expect(count((entry) => entry.fuelIndicator === 1)).toBe(16);
        expect(count((entry) => entry.fuelIndicator === 2)).toBe(47);
        expect(count((entry) => entry.fuel)).toBe(63);
        expect(count((entry) => entry.ibsCbsOnlyTaxpayer)).toBe(72);
        expect(count((entry) => entry.endDate !== null)).toBe(0);
        expect(count((entry) => entry.startDate !== '2006-01-01')).toBe(59);
    });

    it('keeps each entry consistent with its code', () => {
        for (const entry of TABLE) {
            expect(entry.code).toMatch(/^[1235-7][0-9]{3}$/);
            expect(entry.formatted).toBe(`${entry.code.charAt(0)}.${entry.code.slice(1)}`);
            expect(entry.direction).toBe(Number(entry.code.charAt(0)) < 5 ? 'entry' : 'exit');
            expect(entry.fuel).toBe(entry.fuelIndicator !== 0);
            expect(entry.title.trim()).toBe(entry.title);
            expect(entry.description.length).toBeGreaterThan(0);
        }
    });

    it('carries known rows as the source writes them', () => {
        const row = (code: string) => TABLE.find((entry) => entry.code === code);
        expect(row('5301')).toMatchObject({ allowedInNfe: false, communication: true });
        expect(row('5351')).toMatchObject({ allowedInNfe: false, transport: true });
        expect(row('5656')).toMatchObject({ fuel: true, fuelIndicator: 1 });
        expect(row('5655')).toMatchObject({ fuel: true, fuelIndicator: 2 });
        expect(row('7552')).toMatchObject({ startDate: '2021-06-01', direction: 'exit' });
        expect(row('5551')?.ibsCbsOnlyTaxpayer).toBe(true);
        expect(row('1206')).toMatchObject({ annulment: true, scope: 'state' });
        expect(row('1663')?.title).toBe(
            'Entrada de combustíveis ou lubrificantes para armazenagem.',
        );
    });
});
