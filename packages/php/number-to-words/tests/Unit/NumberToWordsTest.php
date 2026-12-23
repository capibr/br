<?php

declare(strict_types=1);

use Capibr\NumberToWords\Extenso;

it('writes every number below twenty', function () {
    expect(array_map(fn (int $n) => Extenso::numero($n), range(0, 19)))->toBe([
        'zero', 'um', 'dois', 'três', 'quatro', 'cinco', 'seis', 'sete', 'oito', 'nove', 'dez',
        'onze', 'doze', 'treze', 'catorze', 'quinze', 'dezesseis', 'dezessete', 'dezoito', 'dezenove',
    ]);
});

it('writes every number below one hundred', function () {
    expect(Extenso::numero(1))->toBe('um')
        ->and(Extenso::numero(9))->toBe('nove')
        ->and(Extenso::numero(10))->toBe('dez')
        ->and(Extenso::numero(19))->toBe('dezenove')
        ->and(Extenso::numero(20))->toBe('vinte')
        ->and(Extenso::numero(21))->toBe('vinte e um')
        ->and(Extenso::numero(90))->toBe('noventa')
        ->and(Extenso::numero(99))->toBe('noventa e nove');
});

it('writes the hundreds', function () {
    expect(Extenso::numero(110))->toBe('cento e dez')
        ->and(Extenso::numero(200))->toBe('duzentos')
        ->and(Extenso::numero(999))->toBe('novecentos e noventa e nove')
        ->and(Extenso::numero(200, feminino: true))->toBe('duzentas')
        ->and(Extenso::numero(100, feminino: true))->toBe('cem')
        ->and(Extenso::numero(101, feminino: true))->toBe('cento e uma')
        ->and(Extenso::numero(302, feminino: true))->toBe('trezentas e duas');
});

it('joins the classes with "e" only before a round hundred or a number below one hundred', function () {
    expect(Extenso::numero(1001))->toBe('mil e um')
        ->and(Extenso::numero(1099))->toBe('mil e noventa e nove')
        ->and(Extenso::numero(1100))->toBe('mil e cem')
        ->and(Extenso::numero(1101))->toBe('mil cento e um')
        ->and(Extenso::numero(1999))->toBe('mil novecentos e noventa e nove')
        ->and(Extenso::numero(2000))->toBe('dois mil')
        ->and(Extenso::numero(100000))->toBe('cem mil')
        ->and(Extenso::numero(101000))->toBe('cento e um mil')
        ->and(Extenso::numero(1000001))->toBe('um milhão e um')
        ->and(Extenso::numero(1100100))->toBe('um milhão e cem mil e cem')
        ->and(Extenso::numero(1234567))->toBe('um milhão duzentos e trinta e quatro mil quinhentos e sessenta e sete');
});

it('writes every class up to the quatrilhões', function () {
    expect(Extenso::numero(2000000))->toBe('dois milhões')
        ->and(Extenso::numero(1000000000))->toBe('um bilhão')
        ->and(Extenso::numero(3000000000))->toBe('três bilhões')
        ->and(Extenso::numero(1000000000000))->toBe('um trilhão')
        ->and(Extenso::numero(4000000000000))->toBe('quatro trilhões')
        ->and(Extenso::numero(5000000000000000))->toBe('cinco quatrilhões');
});

it('keeps millions masculine in the feminine', function () {
    expect(Extenso::numero(1, feminino: true))->toBe('uma')
        ->and(Extenso::numero(1001, feminino: true))->toBe('mil e uma')
        ->and(Extenso::numero(201000, feminino: true))->toBe('duzentas e uma mil')
        ->and(Extenso::numero(1000000, feminino: true))->toBe('um milhão')
        ->and(Extenso::numero(2200002, feminino: true))->toBe('dois milhões e duzentas mil e duas')
        ->and(Extenso::numero(12, feminino: true))->toBe('doze');
});

it('takes ints and digit strings', function () {
    expect(Extenso::numero(-1))->toBe('menos um')
        ->and(Extenso::numero('0012'))->toBe('doze')
        ->and(Extenso::numero('-0012'))->toBe('menos doze')
        ->and(Extenso::numero('000'))->toBe('zero')
        ->and(Extenso::numero(9007199254740991))
        ->toBe('nove quatrilhões e sete trilhões cento e noventa e nove bilhões duzentos e cinquenta e quatro milhões setecentos e quarenta mil novecentos e noventa e um');
});

it('rejects what is not a whole number up to 18 digits', function () {
    expect(fn () => Extenso::numero('1e3'))->toThrow(InvalidArgumentException::class, 'Expected an integer, got "1e3".')
        ->and(fn () => Extenso::numero('12 '))->toThrow(InvalidArgumentException::class)
        ->and(fn () => Extenso::numero("12\n"))->toThrow(InvalidArgumentException::class)
        ->and(fn () => Extenso::numero('--1'))->toThrow(InvalidArgumentException::class)
        ->and(fn () => Extenso::numero(PHP_INT_MAX))->toThrow(InvalidArgumentException::class, 'Up to 999 quatrilhões (18 digits).')
        ->and(Extenso::numero('000999999999999999999'))->toStartWith('novecentos e noventa e nove quatrilhões');
});

it('writes reais and centavos', function () {
    expect(Extenso::moeda(101))->toBe('um real e um centavo')
        ->and(Extenso::moeda(199))->toBe('um real e noventa e nove centavos')
        ->and(Extenso::moeda(1000))->toBe('dez reais')
        ->and(Extenso::moeda(100000))->toBe('mil reais')
        ->and(Extenso::moeda(9))->toBe('nove centavos');
});

it('says "de reais" after a round million or more', function () {
    expect(Extenso::moeda('1000000'))->toBe('um milhão de reais')
        ->and(Extenso::moeda('10000000'))->toBe('dez milhões de reais')
        ->and(Extenso::moeda('1001000000'))->toBe('um bilhão e um milhão de reais')
        ->and(Extenso::moeda('1000000000000'))->toBe('um trilhão de reais')
        ->and(Extenso::moeda('1000001'))->toBe('um milhão e um reais')
        ->and(Extenso::moeda('1000100'))->toBe('um milhão e cem reais')
        ->and(Extenso::moeda('100000'))->toBe('cem mil reais')
        ->and(Extenso::moeda('2000000.10'))->toBe('dois milhões de reais e dez centavos');
});

it('reads strings as reais with up to two decimals', function () {
    expect(Extenso::moeda('2'))->toBe('dois reais')
        ->and(Extenso::moeda('2,05'))->toBe('dois reais e cinco centavos')
        ->and(Extenso::moeda('2.5'))->toBe('dois reais e cinquenta centavos')
        ->and(Extenso::moeda('0.01'))->toBe('um centavo')
        ->and(Extenso::moeda('-0.00'))->toBe('zero reais')
        ->and(Extenso::moeda('-1'))->toBe('menos um real')
        ->and(Extenso::moeda('0099,90'))->toBe('noventa e nove reais e noventa centavos')
        ->and(fn () => Extenso::moeda('2,055'))
        ->toThrow(InvalidArgumentException::class, 'Expected an amount like 1234.56 or 1234,56, got "2,055".')
        ->and(fn () => Extenso::moeda("2,05\n"))->toThrow(InvalidArgumentException::class)
        ->and(fn () => Extenso::moeda('.5'))->toThrow(InvalidArgumentException::class)
        ->and(fn () => Extenso::moeda('1 000'))->toThrow(InvalidArgumentException::class);
});

it('limits the reais to 18 digits', function () {
    expect(Extenso::moeda('999999999999999999'))->toEndWith(' reais')
        ->and(fn () => Extenso::moeda('1000000000000000000'))
        ->toThrow(InvalidArgumentException::class, 'Up to 999 quatrilhões de reais (18 digits).')
        ->and(Extenso::moeda(PHP_INT_MAX))->toEndWith('setecentos e cinquenta e oito reais e sete centavos')
        ->and(Extenso::moeda(-1))->toBe('menos um centavo');
});

it('can write quatorze', function () {
    expect(Extenso::moeda(1414, quatorze: true))->toBe('quatorze reais e quatorze centavos')
        ->and(Extenso::moeda(1414))->toBe('catorze reais e catorze centavos')
        ->and(Extenso::numero(14, quatorze: true))->toBe('quatorze')
        ->and(Extenso::numero(1516, quatorze: true))->toBe('mil quinhentos e dezesseis');
});

it('writes ordinal units, tens and hundreds', function () {
    $units = ['primeiro', 'segundo', 'terceiro', 'quarto', 'quinto', 'sexto', 'sétimo', 'oitavo', 'nono'];
    $tens = ['décimo', 'vigésimo', 'trigésimo', 'quadragésimo', 'quinquagésimo', 'sexagésimo', 'septuagésimo', 'octogésimo', 'nonagésimo'];
    $hundreds = ['centésimo', 'ducentésimo', 'tricentésimo', 'quadringentésimo', 'quingentésimo', 'sexcentésimo', 'septingentésimo', 'octingentésimo', 'noningentésimo'];
    foreach ($units as $i => $word) {
        expect(Extenso::ordinal($i + 1))->toBe($word)
            ->and(Extenso::ordinal(($i + 1) * 10))->toBe($tens[$i])
            ->and(Extenso::ordinal(($i + 1) * 100))->toBe($hundreds[$i]);
    }
    expect(Extenso::ordinal(1999))->toBe('milésimo noningentésimo nonagésimo nono')
        ->and(Extenso::ordinal(1001))->toBe('milésimo primeiro')
        ->and(Extenso::ordinal(105))->toBe('centésimo quinto')
        ->and(Extenso::ordinal(999))->toBe('noningentésimo nonagésimo nono');
});

it('writes the feminine ordinals', function () {
    expect(Extenso::ordinal(1, feminino: true))->toBe('primeira')
        ->and(Extenso::ordinal(1999, feminino: true))->toBe('milésima noningentésima nonagésima nona')
        ->and(Extenso::ordinal(2))->toBe('segundo');
});

it('checks the range of ordinals', function () {
    expect(Extenso::ordinal('0004'))->toBe('quarto')
        ->and(fn () => Extenso::ordinal(0))->toThrow(InvalidArgumentException::class, 'An ordinal goes from 1 to 1999.')
        ->and(fn () => Extenso::ordinal(2000))->toThrow(InvalidArgumentException::class)
        ->and(fn () => Extenso::ordinal('-1'))->toThrow(InvalidArgumentException::class)
        ->and(fn () => Extenso::ordinal('99999999999999999999999'))->toThrow(InvalidArgumentException::class);
});
