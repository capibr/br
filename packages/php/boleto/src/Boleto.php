<?php

declare(strict_types=1);

namespace Capibr\Boleto;

use Capibr\Core\Contracts\AbstractValidatableDocument;
use Capibr\Core\Contracts\DocumentMeta;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Contracts\ValidationResult;
use Capibr\Core\Support\Random;

/**
 * Validates, converts and decodes Brazilian boletos.
 *
 * Bancário (bank collection, Banco Central Carta-Circular 2.926): a 44-digit barcode or a
 * 47-digit typeable line (linha digitável), with three module 10 field check digits and a
 * module 11 general check digit. Arrecadação (FEBRABAN collection layout): a 44-digit barcode
 * starting with 8 or a 48-digit typeable line, with module 10 or 11 check digits chosen by
 * the value identifier.
 *
 * Use it as an object (`(new Boleto($value))->validate()`, with allow and deny lists)
 * or through the static shortcuts, which mirror the TypeScript helpers:
 *
 * | PHP                                 | TypeScript                  |
 * | ----------------------------------- | --------------------------- |
 * | `Boleto::validateValue($v)`         | `validate(v)`               |
 * | `Boleto::isValidValue($v)`          | `isValid(v)`                |
 * | `Boleto::formatValue($v)`           | `format(v)`                 |
 * | `Boleto::stripValue($v)`            | `strip(v)`                  |
 * | `Boleto::generate($type, $f)`       | `generate(type, f)`         |
 * | `Boleto::parseValue($v)`            | `parse(v)`                  |
 * | `Boleto::toBarcodeValue($v)`        | `toBarcode(v)`              |
 * | `Boleto::toLinhaDigitavelValue($v)` | `toLinhaDigitavel(v)`       |
 *
 * @api
 */
final class Boleto extends AbstractValidatableDocument
{
    /** FEBRABAN segment codes of arrecadação (position 2) and their names. */
    private const SEGMENTS = [
        '1' => 'Prefeituras',
        '2' => 'Saneamento',
        '3' => 'Energia Elétrica e Gás',
        '4' => 'Telecomunicações',
        '5' => 'Órgãos Governamentais',
        '6' => 'Carnes e Assemelhados ou demais',
        '7' => 'Multas de trânsito',
        '9' => 'Uso exclusivo do banco',
    ];

    /** The segment codes FEBRABAN defines (0 and 8 are not defined). */
    private const SEGMENT_CODES = '12345679';

    /** Value identifiers (position 3): 6 and 7 use module 10, 8 and 9 use module 11. */
    private const VALUE_IDENTIFIERS = '6789';

    /** First digits the generator draws for a bank code: anything but 8, which marks arrecadação. */
    private const BANK_FIRST_DIGITS = '012345679';

    /** Validates $value and returns the rich result; meta->type holds the boleto family. */
    public static function validateValue(string $value): ValidationResult
    {
        return (new self($value))->validate();
    }

    /** True when $value is a valid boleto: a barcode (44 digits) or a typeable line (47 or 48). */
    public static function isValidValue(string $value): bool
    {
        return (new self($value))->isValid();
    }

    /** Applies the mask of the typeable line (47 or 48 digits); a barcode is returned unmasked. */
    public static function formatValue(string $value): string
    {
        return (new self($value))->format();
    }

    /** Removes everything but the digits. */
    public static function stripValue(string $value): string
    {
        return (new self($value))->strip();
    }

    /** Decodes a valid boleto (type, barcode, line, bank, due date, amount, segment), else null. */
    public static function parseValue(string $value): ?BoletoInfo
    {
        return (new self($value))->parse();
    }

    /** The 44-digit barcode of a valid boleto, else null. */
    public static function toBarcodeValue(string $value): ?string
    {
        return (new self($value))->toBarcode();
    }

    /** The typeable line (digits only) of a valid boleto, else null. */
    public static function toLinhaDigitavelValue(string $value): ?string
    {
        return (new self($value))->toLinhaDigitavel();
    }

    /**
     * Generates a valid boleto and returns its typeable line.
     *
     * @param string $type 'bancario' (47 digits, the default) or 'arrecadacao' (48 digits).
     * @param bool $formatted When true, returns the line with its separators.
     *
     * @throws \InvalidArgumentException When $type is not 'bancario' or 'arrecadacao'.
     */
    public static function generate(string $type = 'bancario', bool $formatted = false): string
    {
        if ($type === 'bancario') {
            $bank = self::BANK_FIRST_DIGITS[Random::randomInt(0, strlen(self::BANK_FIRST_DIGITS) - 1)];
            $rest = Random::randomDigits(3, $bank) . '9';
            $tail = Random::randomInt(1000, 9999) . Random::randomDigits(35);
            $barcode = $rest . self::mod11Bancario($rest . $tail) . $tail;
        } elseif ($type === 'arrecadacao') {
            $head = '8'
                . self::SEGMENT_CODES[Random::randomInt(0, strlen(self::SEGMENT_CODES) - 1)]
                . self::VALUE_IDENTIFIERS[Random::randomInt(0, strlen(self::VALUE_IDENTIFIERS) - 1)];
            $tail = Random::randomDigits(40);
            $barcode = $head . self::arrecadacaoCheckDigit($head . $tail) . $tail;
        } else {
            throw new \InvalidArgumentException("Unknown boleto type: {$type}");
        }
        $line = self::lineOf($barcode);

        return $formatted ? (new self($line))->format() : $line;
    }

    /**
     * Decodes the boleto: type, barcode, typeable line, bank, due date, amount and segment.
     * Returns null when the value is not a valid boleto. The allow and deny lists are not
     * consulted: this reads the number itself.
     */
    public function parse(): ?BoletoInfo
    {
        if ($this->doValidate() !== null) {
            return null;
        }
        $barcode = self::barcodeOf($this->sanitize($this->raw));
        $line = self::lineOf($barcode);

        if ($barcode[0] === '8') {
            $identifier = (int) $barcode[2];

            return new BoletoInfo(
                type: 'arrecadacao',
                barcode: $barcode,
                linhaDigitavel: $line,
                bankCode: null,
                currencyCode: null,
                dueFactor: null,
                dueDate: null,
                amountInCents: $identifier % 2 === 0 ? (int) substr($barcode, 4, 11) : null,
                segment: (int) $barcode[1],
                segmentName: self::SEGMENTS[$barcode[1]],
                valueIdentifier: $identifier,
                freeField: null,
            );
        }

        $dueFactor = (int) substr($barcode, 5, 4);

        return new BoletoInfo(
            type: 'bancario',
            barcode: $barcode,
            linhaDigitavel: $line,
            bankCode: substr($barcode, 0, 3),
            currencyCode: $barcode[3],
            dueFactor: $dueFactor,
            dueDate: $dueFactor < 1000
                ? null
                : (new \DateTimeImmutable('2025-02-22', new \DateTimeZone('UTC')))
                    ->modify('+' . ($dueFactor - 1000) . ' days')
                    ->format('Y-m-d'),
            amountInCents: (int) substr($barcode, 9, 10),
            segment: null,
            segmentName: null,
            valueIdentifier: null,
            freeField: substr($barcode, 19),
        );
    }

    /** The 44-digit barcode, or null when the value is not a valid boleto. */
    public function toBarcode(): ?string
    {
        return $this->parse()?->barcode;
    }

    /** The typeable line (digits only), or null when the value is not a valid boleto. */
    public function toLinhaDigitavel(): ?string
    {
        return $this->parse()?->linhaDigitavel;
    }

    protected function documentName(): string
    {
        return 'boleto';
    }

    protected function doValidate(): ?ReasonCode
    {
        $value = $this->sanitize($this->raw);
        $length = strlen($value);

        if ($length !== 44 && $length !== 47 && $length !== 48) {
            return ReasonCode::WrongLength;
        }
        if (self::typeOf($value) === 'arrecadacao') {
            // A typeable line of 47 digits is bancário only, and a bank code never takes the
            // 8 that identifies arrecadação, so such a line cannot convert to a barcode.
            if (
                $length === 47
                || $value[0] !== '8'
                || !str_contains(self::SEGMENT_CODES, $value[1])
                || !str_contains(self::VALUE_IDENTIFIERS, $value[2])
            ) {
                return ReasonCode::InvalidFormat;
            }
            if ($length === 48) {
                for ($i = 0; $i < 48; $i += 12) {
                    if ((string) self::fieldCheckDigit($value, substr($value, $i, 11)) !== $value[$i + 11]) {
                        return ReasonCode::BadCheckDigit;
                    }
                }
            }
        } elseif ($length === 47) {
            foreach ([[0, 9], [10, 20], [21, 31]] as [$start, $end]) {
                if ((string) self::mod10(substr($value, $start, $end - $start)) !== $value[$end]) {
                    return ReasonCode::BadCheckDigit;
                }
            }
        }

        return self::generalCheckDigitOk(self::barcodeOf($value)) ? null : ReasonCode::BadCheckDigit;
    }

    /** The boleto family. */
    protected function extractMeta(string $normalized): DocumentMeta
    {
        return new DocumentMeta(type: self::typeOf($normalized));
    }

    /**
     * Masks of the typeable line: `00000.00000 00000.000000 00000.000000 0 00000000000000`
     * (bancário, 47 digits) and `00000000000-0 00000000000-0 00000000000-0 00000000000-0`
     * (arrecadação, 48 digits). A barcode (44 digits) has no mask.
     */
    protected function mask(string $stripped): string
    {
        $bancario = preg_replace(
            '/^(\d{5})(\d{5})(\d{5})(\d{6})(\d{5})(\d{6})(\d)(\d{14})$/',
            '$1.$2 $3.$4 $5.$6 $7 $8',
            $stripped,
        ) ?? $stripped;

        return preg_replace(
            '/^(\d{11})(\d)(\d{11})(\d)(\d{11})(\d)(\d{11})(\d)$/',
            '$1-$2 $3-$4 $5-$6 $7-$8',
            $bancario,
        ) ?? $bancario;
    }

    /**
     * The boleto family: a value that starts with 8 (the FEBRABAN product identifier of
     * arrecadação) or has 48 digits is arrecadação, anything else is bancário.
     *
     * @return 'bancario'|'arrecadacao'
     */
    private static function typeOf(string $value): string
    {
        return $value[0] === '8' || strlen($value) === 48 ? 'arrecadacao' : 'bancario';
    }

    /**
     * Module 10 check digit: weights 2, 1, 2, 1, ... from the rightmost digit, the digits of
     * each product added up, and 10 minus the remainder of the sum by 10 (0 when it is 0).
     */
    private static function mod10(string $digits): int
    {
        $sum = 0;
        for ($i = strlen($digits) - 1, $w = 2; $i >= 0; $i--, $w = 3 - $w) {
            $product = (ord($digits[$i]) - 48) * $w;
            $sum += $product > 9 ? $product - 9 : $product;
        }
        $rest = $sum % 10;

        return $rest === 0 ? 0 : 10 - $rest;
    }

    /** Weighted sum of module 11: weights 2, 3, ..., 9 from the rightmost digit, then 2 again. */
    private static function sum11(string $digits): int
    {
        $sum = 0;
        for ($i = strlen($digits) - 1, $w = 2; $i >= 0; $i--, $w = $w === 9 ? 2 : $w + 1) {
            $sum += (ord($digits[$i]) - 48) * $w;
        }

        return $sum % 11;
    }

    /** Arrecadação module 11: 11 minus the remainder, 0 when the remainder is 0 or 1. */
    private static function mod11Arrecadacao(string $digits): int
    {
        $rest = self::sum11($digits);

        return $rest < 2 ? 0 : 11 - $rest;
    }

    /** Bancário module 11 (general check digit): 11 minus the remainder, 1 when that is 0, 10 or 11. */
    private static function mod11Bancario(string $digits): int
    {
        $rest = self::sum11($digits);

        return $rest < 2 ? 1 : 11 - $rest;
    }

    /** Module 10 for value identifiers 6 and 7, module 11 for 8 and 9. */
    private static function fieldCheckDigit(string $value, string $field): int
    {
        return $value[2] === '6' || $value[2] === '7' ? self::mod10($field) : self::mod11Arrecadacao($field);
    }

    /** The general check digit of an arrecadação barcode, over its 43 other digits. */
    private static function arrecadacaoCheckDigit(string $digits): int
    {
        return self::fieldCheckDigit($digits, $digits);
    }

    /** Whether the general check digit of a 44-digit barcode verifies. */
    private static function generalCheckDigitOk(string $barcode): bool
    {
        if ($barcode[0] === '8') {
            $rest = substr($barcode, 0, 3) . substr($barcode, 4);

            return (string) self::arrecadacaoCheckDigit($rest) === $barcode[3];
        }

        return (string) self::mod11Bancario(substr($barcode, 0, 4) . substr($barcode, 5)) === $barcode[4];
    }

    /** The 44-digit barcode of a barcode or typeable line (47 or 48 digits). */
    private static function barcodeOf(string $value): string
    {
        if (strlen($value) === 47) {
            return substr($value, 0, 4) . substr($value, 32) . substr($value, 4, 5)
                . substr($value, 10, 10) . substr($value, 21, 10);
        }
        if (strlen($value) === 48) {
            return substr($value, 0, 11) . substr($value, 12, 11) . substr($value, 24, 11) . substr($value, 36, 11);
        }

        return $value;
    }

    /** The typeable line (digits only) of a valid 44-digit barcode. */
    private static function lineOf(string $barcode): string
    {
        if ($barcode[0] === '8') {
            $line = '';
            for ($i = 0; $i < 44; $i += 11) {
                $field = substr($barcode, $i, 11);
                $line .= $field . self::fieldCheckDigit($barcode, $field);
            }

            return $line;
        }
        $field1 = substr($barcode, 0, 4) . substr($barcode, 19, 5);
        $field2 = substr($barcode, 24, 10);
        $field3 = substr($barcode, 34);

        return $field1 . self::mod10($field1) . $field2 . self::mod10($field2) . $field3 . self::mod10($field3)
            . substr($barcode, 4, 15);
    }
}
