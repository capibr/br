import { describe, expect, it } from 'vitest';
import { cardinal, currency, ordinal } from '../src/number-to-words.js';

describe('cardinal', () => {
    it('writes every number below twenty', () => {
        expect(Array.from({ length: 20 }, (_, n) => cardinal(n))).toEqual([
            'zero',
            'um',
            'dois',
            'três',
            'quatro',
            'cinco',
            'seis',
            'sete',
            'oito',
            'nove',
            'dez',
            'onze',
            'doze',
            'treze',
            'catorze',
            'quinze',
            'dezesseis',
            'dezessete',
            'dezoito',
            'dezenove',
        ]);
    });

    it('writes every number below one hundred', () => {
        expect(cardinal(1)).toBe('um');
        expect(cardinal(9)).toBe('nove');
        expect(cardinal(10)).toBe('dez');
        expect(cardinal(19)).toBe('dezenove');
        expect(cardinal(20)).toBe('vinte');
        expect(cardinal(21)).toBe('vinte e um');
        expect(cardinal(90)).toBe('noventa');
        expect(cardinal(99)).toBe('noventa e nove');
    });

    it('writes the hundreds', () => {
        expect(cardinal(110)).toBe('cento e dez');
        expect(cardinal(200)).toBe('duzentos');
        expect(cardinal(999)).toBe('novecentos e noventa e nove');
        expect(cardinal(200, { feminine: true })).toBe('duzentas');
        expect(cardinal(100, { feminine: true })).toBe('cem');
        expect(cardinal(101, { feminine: true })).toBe('cento e uma');
        expect(cardinal(302, { feminine: true })).toBe('trezentas e duas');
    });

    it('joins the classes with "e" only before a round hundred or a number below one hundred', () => {
        expect(cardinal(1001)).toBe('mil e um');
        expect(cardinal(1099)).toBe('mil e noventa e nove');
        expect(cardinal(1100)).toBe('mil e cem');
        expect(cardinal(1101)).toBe('mil cento e um');
        expect(cardinal(1999)).toBe('mil novecentos e noventa e nove');
        expect(cardinal(2000)).toBe('dois mil');
        expect(cardinal(100000)).toBe('cem mil');
        expect(cardinal(101000)).toBe('cento e um mil');
        expect(cardinal(1000001)).toBe('um milhão e um');
        expect(cardinal(1100100)).toBe('um milhão e cem mil e cem');
        expect(cardinal(1234567)).toBe(
            'um milhão duzentos e trinta e quatro mil quinhentos e sessenta e sete',
        );
    });

    it('writes every class up to the quatrilhões', () => {
        expect(cardinal(2000000)).toBe('dois milhões');
        expect(cardinal(1000000000)).toBe('um bilhão');
        expect(cardinal(3000000000)).toBe('três bilhões');
        expect(cardinal(1000000000000)).toBe('um trilhão');
        expect(cardinal(4000000000000)).toBe('quatro trilhões');
        expect(cardinal(5000000000000000n)).toBe('cinco quatrilhões');
    });

    it('keeps millions masculine in the feminine', () => {
        expect(cardinal(1, { feminine: true })).toBe('uma');
        expect(cardinal(1001, { feminine: true })).toBe('mil e uma');
        expect(cardinal(201000, { feminine: true })).toBe('duzentas e uma mil');
        expect(cardinal(1000000, { feminine: true })).toBe('um milhão');
        expect(cardinal(2200002, { feminine: true })).toBe('dois milhões e duzentas mil e duas');
        expect(cardinal(12, { feminine: true })).toBe('doze');
    });

    it('takes numbers, bigints and digit strings', () => {
        expect(cardinal(-1)).toBe('menos um');
        expect(cardinal(-0)).toBe('zero');
        expect(cardinal(12n)).toBe('doze');
        expect(cardinal(-12n)).toBe('menos doze');
        expect(cardinal('0012')).toBe('doze');
        expect(cardinal('-0012')).toBe('menos doze');
        expect(cardinal('000')).toBe('zero');
        expect(cardinal(Number.MAX_SAFE_INTEGER)).toBe(
            'nove quatrilhões e sete trilhões cento e noventa e nove bilhões duzentos e cinquenta e quatro milhões setecentos e quarenta mil novecentos e noventa e um',
        );
    });

    it('rejects what is not a whole number up to 18 digits', () => {
        expect(() => cardinal(1.5)).toThrow(new RangeError('Expected a safe integer, got 1.5.'));
        expect(() => cardinal(Number.NaN)).toThrow(RangeError);
        expect(() => cardinal(2 ** 53)).toThrow(RangeError);
        expect(() => cardinal('1e3')).toThrow(new RangeError('Expected an integer, got "1e3".'));
        expect(() => cardinal('12 ')).toThrow(RangeError);
        expect(() => cardinal('--1')).toThrow(RangeError);
        expect(() => cardinal(10n ** 18n)).toThrow(
            new RangeError('Up to 999 quatrilhões (18 digits).'),
        );
        expect(cardinal('000999999999999999999')).toMatch(
            /^novecentos e noventa e nove quatrilhões/,
        );
        expect(() => cardinal(null as unknown as string)).toThrow(
            new TypeError('Expected a number, a bigint or a string of digits.'),
        );
    });
});

describe('currency', () => {
    it('writes reais and cents', () => {
        expect(currency(101)).toBe('um real e um centavo');
        expect(currency(199)).toBe('um real e noventa e nove centavos');
        expect(currency(1000)).toBe('dez reais');
        expect(currency(100000)).toBe('mil reais');
        expect(currency(9)).toBe('nove centavos');
        expect(currency(10n)).toBe('dez centavos');
    });

    it('says "de reais" after a round million or more', () => {
        expect(currency('1000000')).toBe('um milhão de reais');
        expect(currency('10000000')).toBe('dez milhões de reais');
        expect(currency('1001000000')).toBe('um bilhão e um milhão de reais');
        expect(currency('1000000000000')).toBe('um trilhão de reais');
        expect(currency('1000001')).toBe('um milhão e um reais');
        expect(currency('1000100')).toBe('um milhão e cem reais');
        expect(currency('100000')).toBe('cem mil reais');
        expect(currency('2000000.10')).toBe('dois milhões de reais e dez centavos');
    });

    it('reads strings as reais with up to two decimals', () => {
        expect(currency('2')).toBe('dois reais');
        expect(currency('2,05')).toBe('dois reais e cinco centavos');
        expect(currency('2.5')).toBe('dois reais e cinquenta centavos');
        expect(currency('0.01')).toBe('um centavo');
        expect(currency('-0.00')).toBe('zero reais');
        expect(currency('-1')).toBe('menos um real');
        expect(currency('0099,90')).toBe('noventa e nove reais e noventa centavos');
        expect(() => currency('2,055')).toThrow(
            new RangeError('Expected an amount like 1234.56 or 1234,56, got "2,055".'),
        );
        expect(() => currency('.5')).toThrow(RangeError);
        expect(() => currency('1 000')).toThrow(RangeError);
    });

    it('limits the reais to 18 digits', () => {
        expect(currency('999999999999999999')).toMatch(/quatrilhões .* reais$/);
        expect(() => currency(10n ** 20n)).toThrow(
            new RangeError('Up to 999 quatrilhões de reais (18 digits).'),
        );
        expect(currency(10n ** 20n - 1n)).toMatch(/noventa e nove centavos$/);
    });

    it('can write the alternate fourteen', () => {
        expect(currency(1414, { alternateFourteen: true })).toBe(
            'quatorze reais e quatorze centavos',
        );
        expect(currency(1414)).toBe('catorze reais e catorze centavos');
        expect(cardinal(1516, { alternateFourteen: true })).toBe('mil quinhentos e dezesseis');
    });
});

describe('ordinal', () => {
    it('writes units, tens and hundreds', () => {
        const units = [
            'primeiro',
            'segundo',
            'terceiro',
            'quarto',
            'quinto',
            'sexto',
            'sétimo',
            'oitavo',
            'nono',
        ];
        units.forEach((word, i) => expect(ordinal(i + 1)).toBe(word));
        const tens = [
            'décimo',
            'vigésimo',
            'trigésimo',
            'quadragésimo',
            'quinquagésimo',
            'sexagésimo',
            'septuagésimo',
            'octogésimo',
            'nonagésimo',
        ];
        tens.forEach((word, i) => expect(ordinal((i + 1) * 10)).toBe(word));
        const hundreds = [
            'centésimo',
            'ducentésimo',
            'tricentésimo',
            'quadringentésimo',
            'quingentésimo',
            'sexcentésimo',
            'septingentésimo',
            'octingentésimo',
            'noningentésimo',
        ];
        hundreds.forEach((word, i) => expect(ordinal((i + 1) * 100)).toBe(word));
        expect(ordinal(1999)).toBe('milésimo noningentésimo nonagésimo nono');
        expect(ordinal(1001)).toBe('milésimo primeiro');
        expect(ordinal(105)).toBe('centésimo quinto');
        expect(ordinal(999)).toBe('noningentésimo nonagésimo nono');
    });

    it('writes the feminine', () => {
        expect(ordinal(1, { feminine: true })).toBe('primeira');
        expect(ordinal(1999, { feminine: true })).toBe('milésima noningentésima nonagésima nona');
        expect(ordinal(2, { feminine: false })).toBe('segundo');
    });

    it('takes bigints and strings and checks the range', () => {
        expect(ordinal(3n)).toBe('terceiro');
        expect(ordinal('0004')).toBe('quarto');
        expect(() => ordinal(0)).toThrow(new RangeError('An ordinal goes from 1 to 1999.'));
        expect(() => ordinal(2000)).toThrow(RangeError);
        expect(() => ordinal('-1')).toThrow(RangeError);
        expect(() => ordinal('99999999999999999999999')).toThrow(RangeError);
    });
});
