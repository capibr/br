<?php

declare(strict_types=1);

namespace Capibr\Extenso;

use InvalidArgumentException;

/**
 * Numbers, amounts in reais and ordinals written out in Brazilian Portuguese.
 */
final class Extenso
{
    /** Up to 999 quatrilhões (18 digits). */
    private const MAX_DIGITS = 18;

    /** Up to 1.999 (milésimo nonagésimo nono): above it the sources consulted give no rule. */
    private const MAX_ORDINAL = 1999;

    /**
     * Words of the numbers 1 to 19 (Brazilian spelling: dezesseis, dezessete, dezenove); zero is
     * written by cardinal() alone.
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
     * A whole number written out, from zero to 999 quatrilhões (10^18 - 1), negative ones with
     * "menos". Takes an int or a string of ASCII digits with an optional leading minus sign.
     * $feminino gives uma, duas, duzentas up to the thousands (millions stay masculine);
     * $quatorze writes 14 as "quatorze" instead of "catorze" (both are correct).
     */
    public static function numero(int|string $value, bool $feminino = false, bool $quatorze = false): string
    {
        [$negative, $digits] = self::readWhole($value);
        if (strlen($digits) > self::MAX_DIGITS) {
            throw new InvalidArgumentException('Up to 999 quatrilhões (18 digits).');
        }
        $words = self::cardinal($digits, $feminino, $quatorze);

        return $negative ? 'menos ' . $words : $words;
    }

    /**
     * An amount of money in reais written out. An int is an amount of centavos (moeda(150) is
     * "um real e cinquenta centavos"); a string is an amount of reais with up to two decimal
     * places after a dot or a comma ('1.50', '1,5').
     */
    public static function moeda(int|string $value, bool $quatorze = false): string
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
        // $digits has no leading zeros, so neither has $reais.
        $reais = substr($padded, 0, -2);
        if (strlen($reais) > self::MAX_DIGITS) {
            throw new InvalidArgumentException('Up to 999 quatrilhões de reais (18 digits).');
        }
        $centavos = (string) (int) substr($padded, -2);
        $parts = [];
        if ($reais !== '0') {
            // A round million, billion... is a noun: "um milhão de reais".
            // $reais has no leading zeros, so ending in six zeros means a whole number of millions.
            $unit = $reais === '1' ? 'real' : (str_ends_with($reais, '000000') ? 'de reais' : 'reais');
            $parts[] = self::cardinal($reais, false, $quatorze) . ' ' . $unit;
        }
        if ($centavos !== '0') {
            $parts[] = self::cardinal($centavos, false, $quatorze) . ' ' . ($centavos === '1' ? 'centavo' : 'centavos');
        }
        $words = $parts === [] ? 'zero reais' : implode(' e ', $parts);

        return $negative ? 'menos ' . $words : $words;
    }

    /** An ordinal number written out, from 1 (primeiro) to 1.999 (milésimo nonagésimo nono). */
    public static function ordinal(int|string $value, bool $feminino = false): string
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
        if ($feminino) {
            // Every ordinal word ends in "o"; the feminine ends in "a".
            $words = array_map(static fn (string $word): string => substr($word, 0, -1) . 'a', $words);
        }

        return implode(' ', $words);
    }

    private static function cardinal(string $digits, bool $feminino, bool $quatorze): string
    {
        if ($digits === '0') {
            return 'zero';
        }
        // Six classes of three digits, from the quatrilhões down to the units.
        $classes = str_split(str_pad($digits, self::MAX_DIGITS, '0', STR_PAD_LEFT), 3);
        $words = '';
        foreach ($classes as $i => $class) {
            $group = (int) $class;
            if ($group === 0) {
                continue;
            }
            // 0 for the units, 1 for the thousands, 2 for the millions...
            $scale = count($classes) - 1 - $i;
            if ($scale === 0) {
                $part = self::upToThousand($group, $feminino, $quatorze);
            } elseif ($scale === 1) {
                $part = $group === 1 ? 'mil' : self::upToThousand($group, $feminino, $quatorze) . ' mil';
            } else {
                // Singular and plural of the classes 10^6, 10^9, 10^12 and 10^15.
                [$singular, $plural] = match ($scale) {
                    2 => ['milhão', 'milhões'],
                    3 => ['bilhão', 'bilhões'],
                    4 => ['trilhão', 'trilhões'],
                    default => ['quatrilhão', 'quatrilhões'],
                };
                $part = self::upToThousand($group, false, $quatorze) . ' ' . ($group === 1 ? $singular : $plural);
            }
            // "e" before a class that is below one hundred or a round hundred (its hundreds digit
            // or its last two digits are zero): "mil e cem", "mil e cinquenta", "um milhão e
            // duzentos mil"; none otherwise: "mil duzentos e um".
            $joint = $class[0] === '0' || substr($class, 1) === '00' ? ' e ' : ' ';
            $words = $words === '' ? $part : $words . $joint . $part;
        }

        return $words;
    }

    /** 1 to 999. */
    private static function upToThousand(int $n, bool $feminino, bool $quatorze): string
    {
        if ($n === 100) {
            return 'cem';
        }
        $hundreds = intdiv($n, 100);
        $rest = $n % 100;
        $words = [];
        if ($hundreds > 0) {
            $word = self::HUNDREDS[$hundreds];
            // duzentos -> duzentas; cento does not change.
            $words[] = $feminino && $hundreds > 1 ? substr($word, 0, -2) . 'as' : $word;
        }
        if ($rest > 0) {
            $words[] = self::belowHundred($rest, $feminino, $quatorze);
        }

        return implode(' e ', $words);
    }

    /** 1 to 99. */
    private static function belowHundred(int $n, bool $feminino, bool $quatorze): string
    {
        if ($n < 20) {
            return self::unit($n, $feminino, $quatorze);
        }
        $tens = self::TENS[intdiv($n, 10)];
        $units = $n % 10;

        return $units === 0 ? $tens : $tens . ' e ' . self::unit($units, $feminino, $quatorze);
    }

    private static function unit(int $n, bool $feminino, bool $quatorze): string
    {
        if ($feminino && ($n === 1 || $n === 2)) {
            return $n === 1 ? 'uma' : 'duas';
        }
        if ($quatorze && $n === 14) {
            return 'quatorze';
        }

        return self::UNITS[$n];
    }

    /** @return array{bool, string} the sign and the digits without leading zeros */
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
