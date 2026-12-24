import { afterEach, describe, it, expect, vi } from 'vitest';
import { ValidationException } from '@capibr/core';
import { Rg } from '../src/rg.js';

afterEach(() => {
    vi.restoreAllMocks();
});

const reason = (value: string, options = {}) => new Rg(value, options).validate().reason;

const UFS = 'AC AL AM AP BA CE DF ES GO MA MG MS MT PA PB PE PI PR RJ RN RO RR RS SC SE SP TO';

describe('RG shape', () => {
    it('accepts digits, optionally ending in X, from 5 to 14 characters', () => {
        expect(reason('1234')).toBe('wrong_length');
        expect(reason('12345')).toBeNull();
        expect(reason('1234X')).toBeNull();
        expect(reason('12345678901234')).toBeNull();
        expect(reason('123456789012345')).toBe('wrong_length');
        expect(reason('1234567890123X')).toBeNull();
        expect(reason('1234567890123XX')).toBe('invalid_format');
    });

    it('takes X at the end only, in any case', () => {
        expect(reason('12345678x')).toBeNull();
        expect(new Rg('12345678x').strip()).toBe('12345678X');
        expect(reason('X12345678')).toBe('invalid_format');
        expect(reason('1234X5678')).toBe('invalid_format');
        expect(reason('12345678Y')).toBe('invalid_format');
        expect(reason('ABCDEFGH')).toBe('invalid_format');
    });

    it('drops ASCII whitespace, dots, hyphens and slashes', () => {
        for (const sep of ['\t', '\n', '\v', '\f', '\r', ' ', '.', '-', '/']) {
            expect(new Rg(`12${sep}345${sep}678${sep}9`).strip(), JSON.stringify(sep)).toBe(
                '123456789',
            );
        }
    });

    it('keeps any other character, so that it is reported as invalid_format', () => {
        for (const other of ['_', ',', '\\', '(', '\0', '\u00a0', '\u2028', '\uff11', 'é']) {
            const value = `12345678${other}`;
            expect(new Rg(value).strip(), JSON.stringify(other)).toBe(value);
            expect(reason(value), JSON.stringify(other)).toBe('invalid_format');
        }
        expect(new Rg('ab').strip()).toBe('AB');
        expect(new Rg('\u017f').strip()).toBe('\u017f');
    });

    it('has no mask', () => {
        expect(new Rg('12.345.678-9').format()).toBe('123456789');
        expect(new Rg('12.345.678-9', { uf: 'SP' }).format()).toBe('123456789');
    });
});

describe('issuing state', () => {
    it('accepts the 27 UFs in any case, trimmed as PHP trim() does, and echoes them in meta', () => {
        for (const uf of UFS.split(' ')) {
            expect(new Rg('123456789', { uf }).validate().meta?.uf).toBe(uf);
            expect(new Rg('123456789', { uf: uf.toLowerCase() }).validate().meta?.uf).toBe(uf);
        }
        for (const sep of ['\t', '\n', '\v', '\0', '\r', ' ']) {
            expect(new Rg('123456789', { uf: `${sep}sp${sep}` }).info()?.uf).toBe('SP');
        }
    });

    it('reports inner whitespace and the form feed as unknown_uf', () => {
        for (const sep of ['\t', '\n', '\v', '\f', '\r', ' ']) {
            expect(reason('123456789', { uf: `s${sep}p` }), JSON.stringify(sep)).toBe('unknown_uf');
        }
        expect(reason('123456789', { uf: '\fsp' })).toBe('unknown_uf');
    });

    it('reports a value that names no state as unknown_uf, after the shape', () => {
        expect(reason('123456789', { uf: 'XX' })).toBe('unknown_uf');
        expect(reason('123456789', { uf: '' })).toBe('unknown_uf');
        expect(reason('123456789', { uf: '35' })).toBe('unknown_uf');
        expect(reason('123456789', { uf: '\u017fp' })).toBe('unknown_uf');
        expect(reason('1234', { uf: 'XX' })).toBe('wrong_length');
    });

    it('treats a missing or non-string state as none', () => {
        expect(new Rg('123456789').info()).toEqual({ type: 'rg', uf: null, checked: false });
        expect(new Rg('123456789', { uf: null }).info()?.uf).toBeNull();
        expect(new Rg('123456789', { uf: 35 as unknown as string }).isValid()).toBe(true);
    });
});

describe('CIN (Carteira de Identidade Nacional)', () => {
    it('validates the number as a CPF and says the check digits were verified', () => {
        const rg = new Rg('529.982.247-25', { cin: true, uf: 'SP' });
        expect(rg.validate().reason).toBeNull();
        expect(rg.info()).toEqual({ type: 'cin', uf: 'SP', checked: true });
        expect(rg.validate().meta?.type).toBe('cin');
        expect(rg.format()).toBe('529.982.247-25');
        expect(rg.strip()).toBe('52998224725');
    });

    it('gives the CPF reasons', () => {
        expect(reason('529.982.247-24', { cin: true })).toBe('bad_check_digit');
        expect(reason('000.000.000-00', { cin: true })).toBe('known_invalid');
        expect(reason('529.982.247', { cin: true })).toBe('wrong_length');
        expect(reason('529.982.247-25', { cin: true, uf: 'XX' })).toBe('unknown_uf');
    });

    it('is off unless cin is true', () => {
        expect(new Rg('529.982.247-24').isValid()).toBe(true);
        expect(new Rg('529.982.247-24', { cin: 'yes' as unknown as boolean }).isValid()).toBe(true);
        expect(new Rg('529.982.247-24', { cin: false }).info()?.checked).toBe(false);
    });
});

describe('info(), lists and exceptions', () => {
    it('info() is null for an invalid number and for an allow-listed one', () => {
        expect(new Rg('1234').info()).toBeNull();
        const rg = new Rg('12').allowList(['12']);
        expect(rg.isValid()).toBe(true);
        expect(rg.info()).toBeNull();
    });

    it('denyList() compares without separators', () => {
        expect(new Rg('12.345.678-x').denyList(['12345678X']).validate().reason).toBe('denied');
        expect(
            new Rg('52998224725', { cin: true }).denyList(['529.982.247-25']).validate().reason,
        ).toBe('denied');
    });

    it('validateOrFail() throws with the document name', () => {
        expect(() => new Rg('123456789').validateOrFail()).not.toThrow();
        try {
            new Rg('1234').validateOrFail();
            expect.unreachable();
        } catch (e) {
            expect(e).toBeInstanceOf(ValidationException);
            expect((e as ValidationException).document).toBe('rg');
            expect((e as ValidationException).reason).toBe('wrong_length');
        }
    });

    it('rejects a value that is not a string (plain JavaScript callers)', () => {
        expect(new Rg(null as unknown as string).validate().reason).toBe('invalid_format');
        expect(new Rg(123456789 as unknown as string).isValid()).toBe(false);
    });
});

describe('generate()', () => {
    it('generates 9 random digits for an RG (500 samples)', () => {
        for (let i = 0; i < 500; i++) {
            const value = Rg.generate();
            expect(value).toMatch(/^\d{9}$/);
            expect(new Rg(value).isValid()).toBe(true);
        }
        vi.spyOn(Math, 'random').mockReturnValue(0);
        expect(Rg.generate({ cin: false, formatted: true })).toBe('000000000');
    });

    it('generates a CPF for a CIN, masked when asked (500 samples)', () => {
        for (let i = 0; i < 500; i++) {
            const value = Rg.generate({ cin: true });
            expect(value).toMatch(/^\d{11}$/);
            expect(new Rg(value, { cin: true }).isValid()).toBe(true);
            expect(Rg.generate({ cin: true, formatted: true })).toMatch(
                /^\d{3}\.\d{3}\.\d{3}-\d{2}$/,
            );
        }
        expect(Rg.generate({ cin: true, formatted: false })).toMatch(/^\d{11}$/);
    });
});
