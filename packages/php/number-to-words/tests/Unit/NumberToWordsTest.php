<?php

declare(strict_types=1);

use Capibr\NumberToWords\NumberToWords;

it('writes every number below twenty', function () {
    expect(array_map(fn (int $n) => NumberToWords::cardinal($n), range(0, 19)))->toBe([
        'zero', 'um', 'dois', 'três', 'quatro', 'cinco', 'seis', 'sete', 'oito', 'nove', 'dez',
        'onze', 'doze', 'treze', 'catorze', 'quinze', 'dezesseis', 'dezessete', 'dezoito', 'dezenove',
    ]);
});

it('writes every number below one hundred', function () {
    expect(NumberToWords::cardinal(1))->toBe('um')
        ->and(NumberToWords::cardinal(9))->toBe('nove')
        ->and(NumberToWords::cardinal(10))->toBe('dez')
        ->and(NumberToWords::cardinal(19))->toBe('dezenove')
        ->and(NumberToWords::cardinal(20))->toBe('vinte')
        ->and(NumberToWords::cardinal(21))->toBe('vinte e um')
        ->and(NumberToWords::cardinal(90))->toBe('noventa')
        ->and(NumberToWords::cardinal(99))->toBe('noventa e nove');
});

it('writes the hundreds', function () {
    expect(NumberToWords::cardinal(110))->toBe('cento e dez')
        ->and(NumberToWords::cardinal(200))->toBe('duzentos')
        ->and(NumberToWords::cardinal(999))->toBe('novecentos e noventa e nove')
        ->and(NumberToWords::cardinal(200, feminine: true))->toBe('duzentas')
        ->and(NumberToWords::cardinal(100, feminine: true))->toBe('cem')
        ->and(NumberToWords::cardinal(101, feminine: true))->toBe('cento e uma')
        ->and(NumberToWords::cardinal(302, feminine: true))->toBe('trezentas e duas');
});

it('joins the classes with "e" only before a round hundred or a number below one hundred', function () {
    expect(NumberToWords::cardinal(1001))->toBe('mil e um')
        ->and(NumberToWords::cardinal(1099))->toBe('mil e noventa e nove')
        ->and(NumberToWords::cardinal(1100))->toBe('mil e cem')
        ->and(NumberToWords::cardinal(1101))->toBe('mil cento e um')
        ->and(NumberToWords::cardinal(1999))->toBe('mil novecentos e noventa e nove')
        ->and(NumberToWords::cardinal(2000))->toBe('dois mil')
        ->and(NumberToWords::cardinal(100000))->toBe('cem mil')
        ->and(NumberToWords::cardinal(101000))->toBe('cento e um mil')
        ->and(NumberToWords::cardinal(1000001))->toBe('um milhão e um')
        ->and(NumberToWords::cardinal(1100100))->toBe('um milhão e cem mil e cem')
        ->and(NumberToWords::cardinal(1234567))->toBe('um milhão duzentos e trinta e quatro mil quinhentos e sessenta e sete');
});

it('writes every class up to the quatrilhões', function () {
    expect(NumberToWords::cardinal(2000000))->toBe('dois milhões')
        ->and(NumberToWords::cardinal(1000000000))->toBe('um bilhão')
        ->and(NumberToWords::cardinal(3000000000))->toBe('três bilhões')
        ->and(NumberToWords::cardinal(1000000000000))->toBe('um trilhão')
        ->and(NumberToWords::cardinal(4000000000000))->toBe('quatro trilhões')
        ->and(NumberToWords::cardinal(5000000000000000))->toBe('cinco quatrilhões');
});

it('keeps millions masculine in the feminine', function () {
    expect(NumberToWords::cardinal(1, feminine: true))->toBe('uma')
        ->and(NumberToWords::cardinal(1001, feminine: true))->toBe('mil e uma')
        ->and(NumberToWords::cardinal(201000, feminine: true))->toBe('duzentas e uma mil')
        ->and(NumberToWords::cardinal(1000000, feminine: true))->toBe('um milhão')
        ->and(NumberToWords::cardinal(2200002, feminine: true))->toBe('dois milhões e duzentas mil e duas')
        ->and(NumberToWords::cardinal(12, feminine: true))->toBe('doze');
});

it('takes ints and digit strings', function () {
    expect(NumberToWords::cardinal(-1))->toBe('menos um')
        ->and(NumberToWords::cardinal('0012'))->toBe('doze')
        ->and(NumberToWords::cardinal('-0012'))->toBe('menos doze')
        ->and(NumberToWords::cardinal('000'))->toBe('zero')
        ->and(NumberToWords::cardinal(9007199254740991))
        ->toBe('nove quatrilhões e sete trilhões cento e noventa e nove bilhões duzentos e cinquenta e quatro milhões setecentos e quarenta mil novecentos e noventa e um');
});

it('rejects what is not a whole number up to 18 digits', function () {
    expect(fn () => NumberToWords::cardinal('1e3'))->toThrow(InvalidArgumentException::class, 'Expected an integer, got "1e3".')
        ->and(fn () => NumberToWords::cardinal('12 '))->toThrow(InvalidArgumentException::class)
        ->and(fn () => NumberToWords::cardinal("12\n"))->toThrow(InvalidArgumentException::class)
        ->and(fn () => NumberToWords::cardinal('--1'))->toThrow(InvalidArgumentException::class)
        ->and(fn () => NumberToWords::cardinal(PHP_INT_MAX))->toThrow(InvalidArgumentException::class, 'Up to 999 quatrilhões (18 digits).')
        ->and(NumberToWords::cardinal('000999999999999999999'))->toStartWith('novecentos e noventa e nove quatrilhões');
});

it('writes reais and cents', function () {
    expect(NumberToWords::currency(101))->toBe('um real e um centavo')
        ->and(NumberToWords::currency(199))->toBe('um real e noventa e nove centavos')
        ->and(NumberToWords::currency(1000))->toBe('dez reais')
        ->and(NumberToWords::currency(100000))->toBe('mil reais')
        ->and(NumberToWords::currency(9))->toBe('nove centavos');
});

it('says "de reais" after a round million or more', function () {
    expect(NumberToWords::currency('1000000'))->toBe('um milhão de reais')
        ->and(NumberToWords::currency('10000000'))->toBe('dez milhões de reais')
        ->and(NumberToWords::currency('1001000000'))->toBe('um bilhão e um milhão de reais')
        ->and(NumberToWords::currency('1000000000000'))->toBe('um trilhão de reais')
        ->and(NumberToWords::currency('1000001'))->toBe('um milhão e um reais')
        ->and(NumberToWords::currency('1000100'))->toBe('um milhão e cem reais')
        ->and(NumberToWords::currency('100000'))->toBe('cem mil reais')
        ->and(NumberToWords::currency('2000000.10'))->toBe('dois milhões de reais e dez centavos');
});

it('reads strings as reais with up to two decimals', function () {
    expect(NumberToWords::currency('2'))->toBe('dois reais')
        ->and(NumberToWords::currency('2,05'))->toBe('dois reais e cinco centavos')
        ->and(NumberToWords::currency('2.5'))->toBe('dois reais e cinquenta centavos')
        ->and(NumberToWords::currency('0.01'))->toBe('um centavo')
        ->and(NumberToWords::currency('-0.00'))->toBe('zero reais')
        ->and(NumberToWords::currency('-1'))->toBe('menos um real')
        ->and(NumberToWords::currency('0099,90'))->toBe('noventa e nove reais e noventa centavos')
        ->and(fn () => NumberToWords::currency('2,055'))
        ->toThrow(InvalidArgumentException::class, 'Expected an amount like 1234.56 or 1234,56, got "2,055".')
        ->and(fn () => NumberToWords::currency("2,05\n"))->toThrow(InvalidArgumentException::class)
        ->and(fn () => NumberToWords::currency('.5'))->toThrow(InvalidArgumentException::class)
        ->and(fn () => NumberToWords::currency('1 000'))->toThrow(InvalidArgumentException::class);
});

it('limits the reais to 18 digits', function () {
    expect(NumberToWords::currency('999999999999999999'))->toEndWith(' reais')
        ->and(fn () => NumberToWords::currency('1000000000000000000'))
        ->toThrow(InvalidArgumentException::class, 'Up to 999 quatrilhões de reais (18 digits).')
        ->and(NumberToWords::currency(PHP_INT_MAX))->toEndWith('setecentos e cinquenta e oito reais e sete centavos')
        ->and(NumberToWords::currency(-1))->toBe('menos um centavo');
});

it('can write the alternate fourteen', function () {
    expect(NumberToWords::currency(1414, alternateFourteen: true))->toBe('quatorze reais e quatorze centavos')
        ->and(NumberToWords::currency(1414))->toBe('catorze reais e catorze centavos')
        ->and(NumberToWords::cardinal(14, alternateFourteen: true))->toBe('quatorze')
        ->and(NumberToWords::cardinal(1516, alternateFourteen: true))->toBe('mil quinhentos e dezesseis');
});

it('writes ordinal units, tens and hundreds', function () {
    $units = ['primeiro', 'segundo', 'terceiro', 'quarto', 'quinto', 'sexto', 'sétimo', 'oitavo', 'nono'];
    $tens = ['décimo', 'vigésimo', 'trigésimo', 'quadragésimo', 'quinquagésimo', 'sexagésimo', 'septuagésimo', 'octogésimo', 'nonagésimo'];
    $hundreds = ['centésimo', 'ducentésimo', 'tricentésimo', 'quadringentésimo', 'quingentésimo', 'sexcentésimo', 'septingentésimo', 'octingentésimo', 'noningentésimo'];
    foreach ($units as $i => $word) {
        expect(NumberToWords::ordinal($i + 1))->toBe($word)
            ->and(NumberToWords::ordinal(($i + 1) * 10))->toBe($tens[$i])
            ->and(NumberToWords::ordinal(($i + 1) * 100))->toBe($hundreds[$i]);
    }
    expect(NumberToWords::ordinal(1999))->toBe('milésimo noningentésimo nonagésimo nono')
        ->and(NumberToWords::ordinal(1001))->toBe('milésimo primeiro')
        ->and(NumberToWords::ordinal(105))->toBe('centésimo quinto')
        ->and(NumberToWords::ordinal(999))->toBe('noningentésimo nonagésimo nono');
});

it('writes the feminine ordinals', function () {
    expect(NumberToWords::ordinal(1, feminine: true))->toBe('primeira')
        ->and(NumberToWords::ordinal(1999, feminine: true))->toBe('milésima noningentésima nonagésima nona')
        ->and(NumberToWords::ordinal(2))->toBe('segundo');
});

it('checks the range of ordinals', function () {
    expect(NumberToWords::ordinal('0004'))->toBe('quarto')
        ->and(fn () => NumberToWords::ordinal(0))->toThrow(InvalidArgumentException::class, 'An ordinal goes from 1 to 1999.')
        ->and(fn () => NumberToWords::ordinal(2000))->toThrow(InvalidArgumentException::class)
        ->and(fn () => NumberToWords::ordinal('-1'))->toThrow(InvalidArgumentException::class)
        ->and(fn () => NumberToWords::ordinal('99999999999999999999999'))->toThrow(InvalidArgumentException::class);
});
