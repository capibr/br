import { describe, it, expect } from 'vitest';
import { mod10Itau, mod11BancoDoBrasil, mod11Bradesco, RULES, santander } from '../src/rules.js';

describe('Banco do Brasil módulo 11', () => {
    it('reproduces the example of the bank manual (nosso-número 05009401448-1)', () => {
        expect(mod11BancoDoBrasil('05009401448')).toBe('1');
    });

    it('weighs from the right with 9 down to 2, starting over after 2', () => {
        // One digit at each position from the right, weights 9,8,...,2,9.
        const weights = [9, 8, 7, 6, 5, 4, 3, 2, 9];
        weights.forEach((weight, position) => {
            const digits = '1' + '0'.repeat(position);
            expect(mod11BancoDoBrasil(digits), digits).toBe(String(weight % 11));
        });
    });

    it('gives X for a remainder of 10 and 0 for a remainder of 0', () => {
        expect(mod11BancoDoBrasil('0006')).toBe('X');
        expect(mod11BancoDoBrasil('0000')).toBe('0');
        expect(mod11BancoDoBrasil('')).toBe('0');
        // 2 * 9 = 18, remainder 7.
        expect(mod11BancoDoBrasil('2')).toBe('7');
    });
});

describe('Bradesco módulo 11', () => {
    it('reproduces the example of the bank manual (agency 9999-6)', () => {
        expect(mod11Bradesco('9999')).toEqual(['6']);
    });

    it('weighs from the right with 2 up to 7, starting over after 7', () => {
        const weights = [2, 3, 4, 5, 6, 7, 2];
        weights.forEach((weight, position) => {
            const digits = '1' + '0'.repeat(position);
            expect(mod11Bradesco(digits), digits).toEqual([String(11 - weight)]);
        });
    });

    it('gives 0 for a remainder of 0, and 0 or P for a remainder of 1', () => {
        expect(mod11Bradesco('0000')).toEqual(['0']);
        // 6 * 2 = 12, remainder 1.
        expect(mod11Bradesco('6')).toEqual(['0', 'P']);
        // 5 * 2 = 10, remainder 10: 11 - 10 = 1.
        expect(mod11Bradesco('5')).toEqual(['1']);
    });
});

describe('Itaú módulo 10', () => {
    it('alternates the weights 2 and 1 from the right and sums the digits of the products', () => {
        expect(mod10Itau('1')).toBe('8');
        expect(mod10Itau('10')).toBe('9');
        expect(mod10Itau('100')).toBe('8');
        // 9 * 2 = 18 counts as 1 + 8 = 9: 10 - 9 = 1.
        expect(mod10Itau('9')).toBe('1');
        expect(mod10Itau('5')).toBe('9');
    });

    it('gives 0 when the sum is a multiple of 10', () => {
        expect(mod10Itau('0')).toBe('0');
        expect(mod10Itau('19')).toBe('0');
    });
});

describe('Santander', () => {
    it('reproduces the example of the bank layout (2001, 01038237-7)', () => {
        expect(santander('2001', '01038237')).toBe('7');
    });

    it('keeps only the units of each product and of the total', () => {
        // 9 * 9 = 81 counts as 1: 10 - 1 = 9.
        expect(santander('9000', '00000000')).toBe('9');
        // 9*9 + 9*7 = 81 + 63: units 1 + 3 = 4, 10 - 4 = 6.
        expect(santander('9900', '00000000')).toBe('6');
        expect(santander('0000', '00000000')).toBe('0');
        expect(santander('0000', '00000001')).toBe('7');
        expect(santander('0000', '10000000')).toBe('1');
    });
});

describe('RULES', () => {
    it('covers Banco do Brasil, Santander, Bradesco and Itaú, in this order', () => {
        expect([...RULES.keys()]).toEqual(['001', '033', '237', '341']);
    });

    it('sets the length and the letter of each bank', () => {
        const layout = [...RULES].map(([code, r]) => [
            code,
            r.accountLength,
            r.letter,
            r.agencyDv === null,
        ]);
        expect(layout).toEqual([
            ['001', 8, 'X', false],
            ['033', 8, null, true],
            ['237', 7, 'P', false],
            ['341', 5, null, true],
        ]);
    });

    it('computes Itaú from agency + account and Santander from both, BB and Bradesco from the account', () => {
        expect(RULES.get('341')?.accountDv('0057', '72192')).toEqual(['0']);
        expect(RULES.get('341')?.accountDv('0058', '72192')).toEqual(['9']);
        expect(RULES.get('033')?.accountDv('2001', '01038237')).toEqual(['7']);
        expect(RULES.get('001')?.accountDv('9999', '00000002')).toEqual(['7']);
        expect(RULES.get('001')?.agencyDv?.('0006')).toEqual(['X']);
        expect(RULES.get('237')?.accountDv('9999', '0000006')).toEqual(['0', 'P']);
        expect(RULES.get('237')?.agencyDv?.('9999')).toEqual(['6']);
    });
});
