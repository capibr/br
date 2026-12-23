import { describe, expect, it } from 'vitest';
import { moeda, numero, ordinal } from '../src/number-to-words.js';

describe('numero', () => {
    it('writes every number below twenty', () => {
        expect(Array.from({ length: 20 }, (_, n) => numero(n))).toEqual([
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
        expect(numero(1)).toBe('um');
        expect(numero(9)).toBe('nove');
        expect(numero(10)).toBe('dez');
        expect(numero(19)).toBe('dezenove');
        expect(numero(20)).toBe('vinte');
        expect(numero(21)).toBe('vinte e um');
        expect(numero(90)).toBe('noventa');
        expect(numero(99)).toBe('noventa e nove');
    });

    it('writes the hundreds', () => {
        expect(numero(110)).toBe('cento e dez');
        expect(numero(200)).toBe('duzentos');
        expect(numero(999)).toBe('novecentos e noventa e nove');
        expect(numero(200, { feminino: true })).toBe('duzentas');
        expect(numero(100, { feminino: true })).toBe('cem');
        expect(numero(101, { feminino: true })).toBe('cento e uma');
        expect(numero(302, { feminino: true })).toBe('trezentas e duas');
    });

    it('joins the classes with "e" only before a round hundred or a number below one hundred', () => {
        expect(numero(1001)).toBe('mil e um');
        expect(numero(1099)).toBe('mil e noventa e nove');
        expect(numero(1100)).toBe('mil e cem');
        expect(numero(1101)).toBe('mil cento e um');
        expect(numero(1999)).toBe('mil novecentos e noventa e nove');
        expect(numero(2000)).toBe('dois mil');
        expect(numero(100000)).toBe('cem mil');
        expect(numero(101000)).toBe('cento e um mil');
        expect(numero(1000001)).toBe('um milhão e um');
        expect(numero(1100100)).toBe('um milhão e cem mil e cem');
        expect(numero(1234567)).toBe(
            'um milhão duzentos e trinta e quatro mil quinhentos e sessenta e sete',
        );
    });

    it('writes every class up to the quatrilhões', () => {
        expect(numero(2000000)).toBe('dois milhões');
        expect(numero(1000000000)).toBe('um bilhão');
        expect(numero(3000000000)).toBe('três bilhões');
        expect(numero(1000000000000)).toBe('um trilhão');
        expect(numero(4000000000000)).toBe('quatro trilhões');
        expect(numero(5000000000000000n)).toBe('cinco quatrilhões');
    });

    it('keeps millions masculine in the feminine', () => {
        expect(numero(1, { feminino: true })).toBe('uma');
        expect(numero(1001, { feminino: true })).toBe('mil e uma');
        expect(numero(201000, { feminino: true })).toBe('duzentas e uma mil');
        expect(numero(1000000, { feminino: true })).toBe('um milhão');
        expect(numero(2200002, { feminino: true })).toBe('dois milhões e duzentas mil e duas');
        expect(numero(12, { feminino: true })).toBe('doze');
    });

    it('takes numbers, bigints and digit strings', () => {
        expect(numero(-1)).toBe('menos um');
        expect(numero(-0)).toBe('zero');
        expect(numero(12n)).toBe('doze');
        expect(numero(-12n)).toBe('menos doze');
        expect(numero('0012')).toBe('doze');
        expect(numero('-0012')).toBe('menos doze');
        expect(numero('000')).toBe('zero');
        expect(numero(Number.MAX_SAFE_INTEGER)).toBe(
            'nove quatrilhões e sete trilhões cento e noventa e nove bilhões duzentos e cinquenta e quatro milhões setecentos e quarenta mil novecentos e noventa e um',
        );
    });

    it('rejects what is not a whole number up to 18 digits', () => {
        expect(() => numero(1.5)).toThrow(new RangeError('Expected a safe integer, got 1.5.'));
        expect(() => numero(Number.NaN)).toThrow(RangeError);
        expect(() => numero(2 ** 53)).toThrow(RangeError);
        expect(() => numero('1e3')).toThrow(new RangeError('Expected an integer, got "1e3".'));
        expect(() => numero('12 ')).toThrow(RangeError);
        expect(() => numero('--1')).toThrow(RangeError);
        expect(() => numero(10n ** 18n)).toThrow(
            new RangeError('Up to 999 quatrilhões (18 digits).'),
        );
        expect(numero('000999999999999999999')).toMatch(/^novecentos e noventa e nove quatrilhões/);
        expect(() => numero(null as unknown as string)).toThrow(
            new TypeError('Expected a number, a bigint or a string of digits.'),
        );
    });
});

describe('moeda', () => {
    it('writes reais and centavos', () => {
        expect(moeda(101)).toBe('um real e um centavo');
        expect(moeda(199)).toBe('um real e noventa e nove centavos');
        expect(moeda(1000)).toBe('dez reais');
        expect(moeda(100000)).toBe('mil reais');
        expect(moeda(9)).toBe('nove centavos');
        expect(moeda(10n)).toBe('dez centavos');
    });

    it('says "de reais" after a round million or more', () => {
        expect(moeda('1000000')).toBe('um milhão de reais');
        expect(moeda('10000000')).toBe('dez milhões de reais');
        expect(moeda('1001000000')).toBe('um bilhão e um milhão de reais');
        expect(moeda('1000000000000')).toBe('um trilhão de reais');
        expect(moeda('1000001')).toBe('um milhão e um reais');
        expect(moeda('1000100')).toBe('um milhão e cem reais');
        expect(moeda('100000')).toBe('cem mil reais');
        expect(moeda('2000000.10')).toBe('dois milhões de reais e dez centavos');
    });

    it('reads strings as reais with up to two decimals', () => {
        expect(moeda('2')).toBe('dois reais');
        expect(moeda('2,05')).toBe('dois reais e cinco centavos');
        expect(moeda('2.5')).toBe('dois reais e cinquenta centavos');
        expect(moeda('0.01')).toBe('um centavo');
        expect(moeda('-0.00')).toBe('zero reais');
        expect(moeda('-1')).toBe('menos um real');
        expect(moeda('0099,90')).toBe('noventa e nove reais e noventa centavos');
        expect(() => moeda('2,055')).toThrow(
            new RangeError('Expected an amount like 1234.56 or 1234,56, got "2,055".'),
        );
        expect(() => moeda('.5')).toThrow(RangeError);
        expect(() => moeda('1 000')).toThrow(RangeError);
    });

    it('limits the reais to 18 digits', () => {
        expect(moeda('999999999999999999')).toMatch(/quatrilhões .* reais$/);
        expect(() => moeda(10n ** 20n)).toThrow(
            new RangeError('Up to 999 quatrilhões de reais (18 digits).'),
        );
        expect(moeda(10n ** 20n - 1n)).toMatch(/noventa e nove centavos$/);
    });

    it('can write quatorze', () => {
        expect(moeda(1414, { quatorze: true })).toBe('quatorze reais e quatorze centavos');
        expect(moeda(1414)).toBe('catorze reais e catorze centavos');
        expect(numero(1516, { quatorze: true })).toBe('mil quinhentos e dezesseis');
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
        expect(ordinal(1, { feminino: true })).toBe('primeira');
        expect(ordinal(1999, { feminino: true })).toBe('milésima noningentésima nonagésima nona');
        expect(ordinal(2, { feminino: false })).toBe('segundo');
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
