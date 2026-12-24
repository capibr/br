import { afterEach, describe, it, expect, vi } from 'vitest';
import {
    format,
    generate,
    isSupported,
    isValid,
    strip,
    supportedBanks,
    validate,
} from '../src/bank-account.js';

afterEach(() => {
    vi.restoreAllMocks();
});

const reason = (bank: string | number, branch: string, account: string) => {
    const { reason: r, field } = validate(bank, branch, account);
    return r === null ? null : `${field as string}:${r}`;
};

describe('bank', () => {
    it('reads the COMPE code as a number or as 1 to 3 digits, padded to 3', () => {
        for (const bank of [1, '1', '01', '001', ' 001 ', '\t1\n', '\v1\f\r']) {
            expect(validate(bank, '1234-3', '12345678-9').bank, JSON.stringify(bank)).toBe('001');
            expect(isSupported(bank)).toBe(true);
        }
    });

    it('reports a bank that is not supported, or not shaped like a code, as unsupported_bank', () => {
        for (const bank of ['104', 104, '260', '0001', 1000, -1, 1.5, '', 'abc', '1a', '0-01']) {
            expect(reason(bank, '1234', '1'), JSON.stringify(bank)).toBe('bank:unsupported_bank');
            expect(isSupported(bank)).toBe(false);
        }
        expect(validate('abc', '1', '2').bank).toBeNull();
        expect(validate('a1', '1', '2').bank).toBeNull();
        expect(validate('1a', '1', '2').bank).toBeNull();
        expect(validate(104, '1', '2').bank).toBe('104');
    });

    it('treats a value that is not a string or a number as unsupported (plain JavaScript)', () => {
        for (const bank of [null, undefined, {}, ['001']]) {
            expect(isSupported(bank as unknown as string)).toBe(false);
            expect(validate(bank as unknown as string, '1234-3', '12345678-9')).toMatchObject({
                valid: false,
                reason: 'unsupported_bank',
                bank: null,
            });
        }
    });

    it('lists the supported banks, as a copy', () => {
        const banks = supportedBanks();
        expect(banks).toEqual(['001', '033', '237', '341']);
        banks.push('104');
        expect(supportedBanks()).toHaveLength(4);
    });
});

describe('validation order', () => {
    it('checks the branch before the account', () => {
        expect(reason('001', '1234-4', '12345678-0')).toBe('branch:bad_check_digit');
        expect(reason('001', '12A4-3', '12345678-0')).toBe('branch:invalid_format');
        expect(reason('001', '1234-3', '1A')).toBe('account:invalid_format');
    });

    it('checks the format and the length of both fields before the check digits', () => {
        expect(reason('001', '1234-4', '1A')).toBe('account:invalid_format');
        expect(reason('001', '1234-4', '')).toBe('account:wrong_length');
    });

    it('checks the format before the length', () => {
        expect(reason('001', '12A', '1-9')).toBe('branch:invalid_format');
        expect(reason('341', '0057', '1234567A-0')).toBe('account:invalid_format');
    });
});

describe('fields', () => {
    it('takes the branch as exactly 4 digits, plus the check digit when the bank has one', () => {
        expect(reason('341', '0057', '72192-0')).toBeNull();
        expect(reason('341', '057', '72192-0')).toBe('branch:wrong_length');
        expect(reason('341', '00057', '72192-0')).toBe('branch:wrong_length');
        expect(reason('341', '', '72192-0')).toBe('branch:wrong_length');
        expect(reason('001', '1234-3', '1-9')).toBeNull();
        expect(reason('001', '234-3', '1-9')).toBe('branch:wrong_length');
        expect(reason('001', '01234-3', '1-9')).toBe('branch:wrong_length');
    });

    it('takes the account with 1 digit up to the bank length, plus the check digit', () => {
        expect(reason('341', '0057', '0')).toBe('account:wrong_length');
        expect(reason('341', '0057', '00072192-0')).toBe('account:wrong_length');
        expect(reason('341', '0057', '072192-0')).toBe('account:wrong_length');
        expect(reason('237', '9999-6', '01234567-4')).toBe('account:wrong_length');
        expect(reason('033', '2001', '001038237-7')).toBe('account:wrong_length');
        expect(reason('001', '1234-3', '012345678-9')).toBe('account:wrong_length');
    });

    it('takes the letter as a check digit only where the bank uses it', () => {
        expect(reason('001', '0006-X', '1-9')).toBeNull();
        expect(reason('001', '0006-P', '1-9')).toBe('branch:invalid_format');
        expect(reason('237', '0006-P', '1-8')).toBe('account:bad_check_digit');
        expect(reason('237', '0006-X', '1-9')).toBe('branch:invalid_format');
        expect(reason('341', '0057', '72192-X')).toBe('account:invalid_format');
        expect(reason('033', '2001', '01038237-P')).toBe('account:invalid_format');
        expect(reason('341', '0057', '72192-S')).toBe('account:invalid_format');
        expect(reason('341', '0057', '72192-e')).toBe('account:invalid_format');
        // Só na última posição.
        expect(reason('001', 'X006-X', '1-9')).toBe('branch:invalid_format');
        expect(reason('001', '0006-X', 'X1-9')).toBe('account:invalid_format');
    });

    it('rejects characters that strip() keeps', () => {
        expect(reason('001', '1234/3', '1-9')).toBe('branch:invalid_format');
        expect(reason('001', '1234-3', '1_9')).toBe('account:invalid_format');
        expect(reason('001', '1234-3', '١-9')).toBe('account:invalid_format');
    });

    it('treats values that are not strings as empty (plain JavaScript)', () => {
        expect(validate('001', null as unknown as string, '1-9')).toMatchObject({
            reason: 'wrong_length',
            field: 'branch',
            branch: '',
        });
        expect(validate('001', '1234-3', 123 as unknown as string)).toMatchObject({
            reason: 'wrong_length',
            field: 'account',
            account: '',
        });
    });
});

describe('check digits', () => {
    it('accepts 0 or P for a Bradesco remainder of 1, and only that digit otherwise', () => {
        expect(isValid('237', '0006-P', '0000006-P')).toBe(true);
        expect(isValid('237', '0006-0', '0000006-0')).toBe(true);
        expect(isValid('237', '0006-1', '0000006-0')).toBe(false);
        expect(isValid('237', '9999-6', '0000014-0')).toBe(true);
        expect(isValid('237', '9999-P', '0000014-0')).toBe(false);
    });

    it('computes Itaú over the branch and the account', () => {
        expect(isValid('341', '0057', '72192-0')).toBe(true);
        expect(isValid('341', '0058', '72192-0')).toBe(false);
        expect(isValid('341', '0058', '72192-9')).toBe(true);
    });

    it('computes Santander over the branch and the account', () => {
        expect(isValid('033', '2001', '01038237-7')).toBe(true);
        expect(isValid('033', '2002', '01038237-7')).toBe(false);
    });

    it('computes Banco do Brasil and Bradesco over the account alone', () => {
        expect(isValid('001', '1234-3', '12345678-9')).toBe(true);
        expect(isValid('001', '0001-9', '12345678-9')).toBe(true);
        expect(isValid('237', '9999-6', '1234567-4')).toBe(true);
        expect(isValid('237', '0001-9', '1234567-4')).toBe(true);
    });
});

describe('strip and format', () => {
    it('drops ASCII whitespace, dots and hyphens and upper-cases ASCII letters', () => {
        expect(strip(' 12.345-x\t')).toBe('12345X');
        expect(strip('\v1\n2\f3\r')).toBe('123');
        expect(strip('1234-p')).toBe('1234P');
        expect(strip('ñ1')).toBe('ñ1');
        expect(strip(undefined as unknown as string)).toBe('');
    });

    it('pads the number to the bank length and puts the check digit after a hyphen', () => {
        expect(format('001', '1234-3', '1-9')).toEqual({ branch: '1234-3', account: '00000001-9' });
        expect(format('341', '57', '72192-0')).toEqual({ branch: '57', account: '72192-0' });
        expect(format('237', '9999-6', '14-0')).toEqual({ branch: '9999-6', account: '0000014-0' });
        expect(format('033', '2001', '1038237-7')).toEqual({
            branch: '2001',
            account: '01038237-7',
        });
    });

    it('does not check the digits, and leaves a field it cannot read stripped', () => {
        expect(format('001', '1234-0', '1-0')).toEqual({ branch: '1234-0', account: '00000001-0' });
        expect(format('001', '12', '1A-0')).toEqual({ branch: '12', account: '1A0' });
        expect(format('104', '1234', '1-0')).toEqual({ branch: '1234', account: '10' });
    });
});

describe('generate', () => {
    it('gives a valid branch and account of each supported bank', () => {
        for (const bank of supportedBanks()) {
            for (let i = 0; i < 50; i++) {
                const { branch, account } = generate(bank);
                expect(isValid(bank, branch, account), `${bank} ${branch} ${account}`).toBe(true);
                expect(branch).toMatch(/^\d{4}[\dXP]?$/);
                expect(account).toMatch(/^\d+[\dXP]$/);
            }
        }
    });

    it('draws the branch and the full-length account, then appends the check digits', () => {
        vi.spyOn(Math, 'random').mockReturnValue(0);
        expect(generate('001')).toEqual({ branch: '00000', account: '000000000' });
        expect(generate(1, true)).toEqual({ branch: '0000-0', account: '00000000-0' });
        expect(generate('033')).toEqual({ branch: '0000', account: '000000000' });
        expect(generate('237', true)).toEqual({ branch: '0000-0', account: '0000000-0' });
        expect(generate('341', true)).toEqual({ branch: '0000', account: '00000-0' });
    });

    it('gives a Bradesco remainder of 1 as 0, and appends the letter X where it comes out', () => {
        // Sorteia 0,0,0,6 para a agência e depois 0,0,0,0,0,0,6 para a conta.
        const draws = [0, 0, 0, 6, 0, 0, 0, 0, 0, 0, 6];
        let i = 0;
        vi.spyOn(Math, 'random').mockImplementation(
            () => (draws[i++ % draws.length] as number) / 10,
        );
        expect(generate('237')).toEqual({ branch: '00060', account: '00000060' });
        i = 0;
        expect(generate('001', true)).toEqual({ branch: '0006-X', account: '00000060-4' });
    });

    it('throws for a bank that is not supported', () => {
        expect(() => generate('104')).toThrow(RangeError);
        expect(() => generate('104')).toThrow('conta-bancaria: unsupported bank "104"');
        expect(() => generate(104)).toThrow('conta-bancaria: unsupported bank 104');
    });
});
