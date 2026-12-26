<?php

declare(strict_types=1);

namespace Capibr\NumberToWords;

use InvalidArgumentException;

/**
 * Números, valores em reais e ordinais escritos por extenso em português do Brasil.
 *
 * Funções estáticas que espelham as do TypeScript:
 *
 * | PHP                                                          | TypeScript                                     |
 * | ------------------------------------------------------------ | ---------------------------------------------- |
 * | `NumberToWords::cardinal($v, $feminine, $alternateFourteen)` | `cardinal(v, { feminine, alternateFourteen })` |
 * | `NumberToWords::currency($v, $alternateFourteen)`            | `currency(v, { alternateFourteen })`           |
 * | `NumberToWords::ordinal($v, $feminine)`                      | `ordinal(v, { feminine })`                     |
 *
 * @api
 */
final class NumberToWords
{
    /** Até 999 quatrilhões (18 dígitos). */
    private const MAX_DIGITS = 18;

    /** Até 1.999 (milésimo nonagésimo nono): acima disso as fontes consultadas não dão regra. */
    private const MAX_ORDINAL = 1999;

    /**
     * Palavras dos números de 1 a 19 (grafia brasileira: dezesseis, dezessete, dezenove); o
     * zero é escrito só por spellCardinal().
     */
    private const UNITS = [
        '', 'um', 'dois', 'três', 'quatro', 'cinco', 'seis', 'sete', 'oito', 'nove', 'dez',
        'onze', 'doze', 'treze', 'catorze', 'quinze', 'dezesseis', 'dezessete', 'dezoito', 'dezenove',
    ];

    private const TENS = [
        '', '', 'vinte', 'trinta', 'quarenta', 'cinquenta', 'sessenta', 'setenta', 'oitenta', 'noventa',
    ];

    private const HUNDREDS = [
        '', 'cento', 'duzentos', 'trezentos', 'quatrocentos', 'quinhentos', 'seiscentos', 'setecentos',
        'oitocentos', 'novecentos',
    ];

    private const ORDINAL_UNITS = [
        '', 'primeiro', 'segundo', 'terceiro', 'quarto', 'quinto', 'sexto', 'sétimo', 'oitavo', 'nono',
    ];

    private const ORDINAL_TENS = [
        '', 'décimo', 'vigésimo', 'trigésimo', 'quadragésimo', 'quinquagésimo', 'sexagésimo',
        'septuagésimo', 'octogésimo', 'nonagésimo',
    ];

    private const ORDINAL_HUNDREDS = [
        '', 'centésimo', 'ducentésimo', 'tricentésimo', 'quadringentésimo', 'quingentésimo',
        'sexcentésimo', 'septingentésimo', 'octingentésimo', 'noningentésimo',
    ];

    /**
     * Um número inteiro por extenso, de zero a 999 quatrilhões (10^18 - 1), os negativos com
     * "menos". Aceita um int ou uma string de dígitos ASCII com um sinal de menos opcional no
     * início. $feminine dá uma, duas, duzentas até os milhares (os milhões continuam no
     * masculino); $alternateFourteen escreve 14 como "quatorze" em vez de "catorze" (as duas formas
     * estão certas).
     *
     * @throws InvalidArgumentException Quando $value não é inteiro ou passa de 18 dígitos.
     */
    public static function cardinal(int|string $value, bool $feminine = false, bool $alternateFourteen = false): string
    {
        [$negative, $digits] = self::readWhole($value);
        if (strlen($digits) > self::MAX_DIGITS) {
            throw new InvalidArgumentException('Up to 999 quatrilhões (18 digits).');
        }
        $words = self::spellCardinal($digits, $feminine, $alternateFourteen);

        return $negative ? 'menos ' . $words : $words;
    }

    /**
     * Um valor em reais por extenso. Um int é um valor em centavos (currency(150) é "um real e
     * cinquenta centavos"); uma string é um valor em reais com até duas casas decimais depois
     * de ponto ou vírgula ('1.50', '1,5').
     *
     * @throws InvalidArgumentException Quando $value não tem formato de valor ou passa de 18
     *                                  dígitos de reais.
     */
    public static function currency(int|string $value, bool $alternateFourteen = false): string
    {
        if (is_string($value)) {
            if (preg_match('/^(-?)(\d+)(?:[.,](\d{1,2}))?$/D', $value, $match) !== 1) {
                throw new InvalidArgumentException(sprintf('Expected an amount like 1234.56 or 1234,56, got "%s".', $value));
            }
            [$negative, $digits] = self::whole($match[1] === '-', $match[2] . str_pad($match[3] ?? '', 2, '0'));
        } else {
            [$negative, $digits] = self::readWhole($value);
        }
        $padded = str_pad($digits, 3, '0', STR_PAD_LEFT);
        // $digits não tem zeros à esquerda, então $reais também não tem.
        $reais = substr($padded, 0, -2);
        if (strlen($reais) > self::MAX_DIGITS) {
            throw new InvalidArgumentException('Up to 999 quatrilhões de reais (18 digits).');
        }
        $cents = (string) (int) substr($padded, -2);
        $parts = [];
        if ($reais !== '0') {
            // Um milhão, bilhão... redondo é substantivo: "um milhão de reais".
            // $reais não tem zeros à esquerda, então terminar em seis zeros quer dizer milhões
            // inteiros.
            $unit = $reais === '1' ? 'real' : (str_ends_with($reais, '000000') ? 'de reais' : 'reais');
            $parts[] = self::spellCardinal($reais, false, $alternateFourteen) . ' ' . $unit;
        }
        if ($cents !== '0') {
            $parts[] = self::spellCardinal($cents, false, $alternateFourteen) . ' ' . ($cents === '1' ? 'centavo' : 'centavos');
        }
        $words = $parts === [] ? 'zero reais' : implode(' e ', $parts);

        return $negative ? 'menos ' . $words : $words;
    }

    /**
     * Um número ordinal por extenso, de 1 (primeiro) a 1.999 (milésimo nonagésimo nono).
     *
     * @throws InvalidArgumentException Quando $value não é inteiro de 1 a 1.999.
     */
    public static function ordinal(int|string $value, bool $feminine = false): string
    {
        [$negative, $digits] = self::readWhole($value);
        $n = (int) $digits;
        if ($negative || $n < 1 || $n > self::MAX_ORDINAL) {
            throw new InvalidArgumentException(sprintf('An ordinal goes from 1 to %d.', self::MAX_ORDINAL));
        }
        $words = array_values(array_filter([
            $n >= 1000 ? 'milésimo' : '',
            self::ORDINAL_HUNDREDS[intdiv($n, 100) % 10],
            self::ORDINAL_TENS[intdiv($n, 10) % 10],
            self::ORDINAL_UNITS[$n % 10],
        ], static fn (string $word): bool => $word !== ''));
        if ($feminine) {
            // Toda palavra ordinal termina em "o"; o feminino termina em "a".
            $words = array_map(static fn (string $word): string => substr($word, 0, -1) . 'a', $words);
        }

        return implode(' ', $words);
    }

    private static function spellCardinal(string $digits, bool $feminine, bool $alternateFourteen): string
    {
        if ($digits === '0') {
            return 'zero';
        }
        // Seis classes de três dígitos, dos quatrilhões até as unidades.
        $classes = str_split(str_pad($digits, self::MAX_DIGITS, '0', STR_PAD_LEFT), 3);
        $words = '';
        foreach ($classes as $i => $class) {
            $group = (int) $class;
            if ($group === 0) {
                continue;
            }
            // 0 para as unidades, 1 para os milhares, 2 para os milhões...
            $scale = count($classes) - 1 - $i;
            if ($scale === 0) {
                $part = self::upToThousand($group, $feminine, $alternateFourteen);
            } elseif ($scale === 1) {
                $part = $group === 1 ? 'mil' : self::upToThousand($group, $feminine, $alternateFourteen) . ' mil';
            } else {
                // Singular e plural das classes 10^6, 10^9, 10^12 e 10^15.
                [$singular, $plural] = match ($scale) {
                    2 => ['milhão', 'milhões'],
                    3 => ['bilhão', 'bilhões'],
                    4 => ['trilhão', 'trilhões'],
                    default => ['quatrilhão', 'quatrilhões'],
                };
                $part = self::upToThousand($group, false, $alternateFourteen) . ' ' . ($group === 1 ? $singular : $plural);
            }
            // "e" antes de uma classe abaixo de cem ou de uma centena redonda (com o algarismo das
            // centenas ou os dois últimos algarismos zero): "mil e cem", "mil e cinquenta", "um milhão
            // e duzentos mil"; nenhum nos demais casos: "mil duzentos e um".
            $joint = $class[0] === '0' || substr($class, 1) === '00' ? ' e ' : ' ';
            $words = $words === '' ? $part : $words . $joint . $part;
        }

        return $words;
    }

    /** De 1 a 999. */
    private static function upToThousand(int $n, bool $feminine, bool $alternateFourteen): string
    {
        if ($n === 100) {
            return 'cem';
        }
        $hundreds = intdiv($n, 100);
        $rest = $n % 100;
        $words = [];
        if ($hundreds > 0) {
            $word = self::HUNDREDS[$hundreds];
            // duzentos -> duzentas; cento não muda.
            $words[] = $feminine && $hundreds > 1 ? substr($word, 0, -2) . 'as' : $word;
        }
        if ($rest > 0) {
            $words[] = self::belowHundred($rest, $feminine, $alternateFourteen);
        }

        return implode(' e ', $words);
    }

    /** De 1 a 99. */
    private static function belowHundred(int $n, bool $feminine, bool $alternateFourteen): string
    {
        if ($n < 20) {
            return self::unit($n, $feminine, $alternateFourteen);
        }
        $tens = self::TENS[intdiv($n, 10)];
        $units = $n % 10;

        return $units === 0 ? $tens : $tens . ' e ' . self::unit($units, $feminine, $alternateFourteen);
    }

    private static function unit(int $n, bool $feminine, bool $alternateFourteen): string
    {
        if ($feminine && ($n === 1 || $n === 2)) {
            return $n === 1 ? 'uma' : 'duas';
        }
        if ($alternateFourteen && $n === 14) {
            return 'quatorze';
        }

        return self::UNITS[$n];
    }

    /** @return array{bool, string} o sinal e os dígitos sem zeros à esquerda */
    private static function readWhole(int|string $value): array
    {
        $text = (string) $value;
        if (preg_match('/^(-?)(\d+)$/D', $text, $match) !== 1) {
            throw new InvalidArgumentException(sprintf('Expected an integer, got "%s".', $text));
        }

        return self::whole($match[1] === '-', $match[2]);
    }

    /** @return array{bool, string} */
    private static function whole(bool $negative, string $raw): array
    {
        $digits = self::stripZeros($raw);

        return [$negative && $digits !== '0', $digits];
    }

    private static function stripZeros(string $digits): string
    {
        $stripped = ltrim($digits, '0');

        return $stripped === '' ? '0' : $stripped;
    }
}
