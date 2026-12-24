import { describe, it, expect } from 'vitest';
import { all, findByCode, findByIspb } from '../src/banks.js';

const BB = {
    ispb: '00000000',
    shortName: 'BCO DO BRASIL S.A.',
    code: '001',
    compe: true,
    mainAccess: 'RSFN',
    fullName: 'Banco do Brasil S.A.',
    startDate: '2002-04-22',
};

describe('findByCode()', () => {
    it('answers every field of the participant', () => {
        expect(findByCode('001')).toEqual(BB);
        expect(findByCode('341')?.shortName).toBe('ITAÚ UNIBANCO S.A.');
        expect(findByCode('260')?.mainAccess).toBe('RSFN');
    });

    it('takes a number and pads it with zeros on the left', () => {
        expect(findByCode(1)).toEqual(BB);
        expect(findByCode('1')).toEqual(BB);
        expect(findByCode('01')).toEqual(BB);
        expect(findByCode(33)?.ispb).toBe('90400888');
        expect(findByCode(1.5)).toBeNull();
        expect(findByCode(-1)).toBeNull();
        expect(findByCode(1000)).toBeNull();
    });

    it('drops ASCII whitespace anywhere', () => {
        for (const sep of ['\t', '\n', '\v', '\f', '\r', ' ']) {
            expect(findByCode(`${sep}0${sep}0${sep}1${sep}`), JSON.stringify(sep)).toEqual(BB);
        }
        expect(findByCode('\u00a0001')).toBeNull();
        expect(findByCode('001\u2003')).toBeNull();
    });

    it('rejects a value that is not 1 to 3 ASCII digits', () => {
        for (const value of [
            '',
            ' ',
            '0001',
            '0011',
            'x001',
            '1234',
            'a01',
            '01a',
            '1-1',
            '+1',
            '1.0',
            '３４１',
        ]) {
            expect(findByCode(value), JSON.stringify(value)).toBeNull();
        }
    });

    it('never finds a participant without a code', () => {
        for (const value of ['0', '000', 'n/a', 'null', 0]) {
            expect(findByCode(value), JSON.stringify(value)).toBeNull();
        }
        expect(findByIspb('00038121')?.code).toBeNull();
    });

    it('answers null for a code no participant has', () => {
        expect(findByCode('999')).toBeNull();
        expect(findByCode(2)).toBeNull();
    });

    it('rejects a value that is neither a string nor a number', () => {
        for (const value of [null, undefined, true, {}, ['001'], 1n]) {
            expect(findByCode(value as unknown as string), String(value)).toBeNull();
        }
    });

    it('gives a copy: changing it does not change the table', () => {
        const bank = findByCode('001') as { shortName: string };
        bank.shortName = 'X';
        expect(findByCode('001')?.shortName).toBe('BCO DO BRASIL S.A.');
    });
});

describe('findByIspb()', () => {
    it('answers every field of the participant', () => {
        expect(findByIspb('00000000')).toEqual(BB);
        expect(findByIspb('60701190')?.code).toBe('341');
    });

    it('finds a participant without a code', () => {
        expect(findByIspb('00038121')).toEqual({
            ispb: '00038121',
            shortName: 'Selic',
            code: null,
            compe: false,
            mainAccess: 'RSFN',
            fullName: 'Banco Central do Brasil - Selic',
            startDate: '2002-04-22',
        });
        expect(findByIspb('28719664')?.shortName).toBe('Balcão B3');
    });

    it('takes a number and pads it with zeros on the left', () => {
        expect(findByIspb(0)).toEqual(BB);
        expect(findByIspb('0')).toEqual(BB);
        expect(findByIspb(208)?.code).toBe('070');
        expect(findByIspb(60701190)?.code).toBe('341');
        expect(findByIspb(123456789)).toBeNull();
        expect(findByIspb(0.5)).toBeNull();
    });

    it('drops ASCII whitespace anywhere', () => {
        for (const sep of ['\t', '\n', '\v', '\f', '\r', ' ']) {
            expect(findByIspb(`${sep}6070${sep}1190${sep}`)?.code, JSON.stringify(sep)).toBe('341');
        }
        expect(findByIspb('\u00a060701190')).toBeNull();
    });

    it('rejects a value that is not 1 to 8 ASCII digits', () => {
        for (const value of [
            '',
            '123456789',
            '000000000',
            '000000001',
            'x00000000',
            '6070119a',
            'a6070119',
            '60.701.190',
        ]) {
            expect(findByIspb(value), JSON.stringify(value)).toBeNull();
        }
        expect(findByIspb('null')).toBeNull();
    });

    it('answers null for an ISPB no participant has', () => {
        expect(findByIspb('99999999')).toBeNull();
        expect(findByIspb(1)).toBeNull();
    });

    it('rejects a value that is neither a string nor a number', () => {
        for (const value of [null, undefined, true, {}, ['00000000']]) {
            expect(findByIspb(value as unknown as string), String(value)).toBeNull();
        }
    });

    it('gives a copy: changing it does not change the table', () => {
        const bank = findByIspb('00000000') as { code: string };
        bank.code = '999';
        expect(findByIspb('00000000')?.code).toBe('001');
    });
});

describe('all()', () => {
    it('lists every participant in ascending ISPB order', () => {
        const list = all();
        expect(list).toHaveLength(473);
        expect(list[0]).toEqual(BB);
        for (let i = 1; i < list.length; i++) {
            expect(
                (list[i - 1] as { ispb: string }).ispb < (list[i] as { ispb: string }).ispb,
            ).toBe(true);
        }
        expect(list.filter((bank) => bank.code === null).map((bank) => bank.shortName)).toEqual([
            'Selic',
            'Bacen',
            'CIP SA Siloc',
            'CIP SA Sitraf',
            'CERC S.A.',
            'Balcão B3',
            'CIP SA C3',
            'CSDBR',
            'Câmara B3',
            'Câmbio B3',
        ]);
    });

    it('gives copies: changing the list or an entry does not change the table', () => {
        const list = all();
        (list[0] as { shortName: string }).shortName = 'X';
        list.length = 0;
        expect(all()).toHaveLength(473);
        expect(all()[0]?.shortName).toBe('BCO DO BRASIL S.A.');
    });
});
