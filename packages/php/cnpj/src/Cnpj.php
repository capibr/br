<?php

declare(strict_types=1);

namespace Capibr\Cnpj;

use Capibr\Core\Contracts\AbstractValidatableDocument;
use Capibr\Core\Contracts\DocumentMeta;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Contracts\ValidationResult;
use Capibr\Core\Support\Random;

/**
 * Validates Brazilian CNPJ (Cadastro Nacional da Pessoa Jurídica) numbers.
 *
 * Accepts the numeric CNPJ and the alphanumeric CNPJ that Receita Federal issues from
 * July 2026: the first 12 positions may be digits or letters A-Z, the last two (the
 * check digits) are always digits. Both use the same Mod-11 algorithm, with each
 * character valued at its ASCII code minus 48 ('0'-'9' are 0-9, 'A'-'Z' are 17-42).
 *
 * Use it as an object (`(new Cnpj($value))->validate()`, with allow and deny lists)
 * or through the static shortcuts, which mirror the TypeScript helpers:
 *
 * | PHP                                         | TypeScript       |
 * | ------------------------------------------- | ---------------- |
 * | `Cnpj::validateValue($v)`                   | `validate(v)`    |
 * | `Cnpj::isValidValue($v)`                    | `isValid(v)`     |
 * | `Cnpj::formatValue($v)`                     | `format(v)`      |
 * | `Cnpj::stripValue($v)`                      | `strip(v)`       |
 * | `Cnpj::generate($formatted, $alphanumeric)` | `generate(f, a)` |
 *
 * @api
 */
final class Cnpj extends AbstractValidatableDocument
{
    /** Characters of the alphanumeric CNPJ body, in the order the generator draws them. */
    private const ALPHABET = '0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ';

    /** Validates $value and returns the rich result (valid, reason, normalized, meta). */
    public static function validateValue(string $value): ValidationResult
    {
        return (new self($value))->validate();
    }

    /** True when $value is a valid CNPJ (numeric or alphanumeric), masked or not. */
    public static function isValidValue(string $value): bool
    {
        return (new self($value))->isValid();
    }

    /** Applies the mask 00.000.000/0000-00 (best-effort: a value that does not fit is returned stripped). */
    public static function formatValue(string $value): string
    {
        return (new self($value))->format();
    }

    /** Removes the separators (whitespace, '.', '/', '-') and uppercases the letters. */
    public static function stripValue(string $value): string
    {
        return (new self($value))->strip();
    }

    /**
     * Generates a valid CNPJ.
     *
     * @param bool $formatted When true, returns the masked form (00.000.000/0000-00).
     * @param bool $alphanumeric When true, the first 12 positions are drawn from 0-9 and A-Z
     *                           and hold at least one letter; otherwise they are digits only.
     * @return string A number that always passes {@see validate()}.
     */
    public static function generate(bool $formatted = false, bool $alphanumeric = false): string
    {
        do {
            $base = $alphanumeric ? self::randomBody() : Random::randomDigits(12);
        } while ($alphanumeric ? preg_match('/[A-Z]/', $base) !== 1 : self::isRepeated($base));

        $dv1 = self::checkDigit($base);
        $value = $base . $dv1 . self::checkDigit($base . $dv1);

        return $formatted ? (new self($value))->format() : $value;
    }

    protected function documentName(): string
    {
        return 'cnpj';
    }

    /**
     * CNPJ keeps letters, so it cannot strip to digits only: removes the separators
     * (ASCII whitespace, '.', '/' and '-') and uppercases ASCII letters. Any other
     * character is kept so that validation reports it as invalid_format.
     */
    protected function sanitize(string $value): string
    {
        return preg_replace('/[\s.\-\/]/', '', strtoupper($value)) ?? '';
    }

    protected function doValidate(): ?ReasonCode
    {
        $value = $this->sanitize($this->raw());

        // A CNPJ has exactly 14 characters (strlen() counts bytes, as the TypeScript side does).
        if (strlen($value) !== 14) {
            return ReasonCode::WrongLength;
        }

        // The first 12 positions are [0-9A-Z]; the check digits (positions 13 and 14) are digits.
        $body = substr($value, 0, 12);
        $checkDigits = substr($value, 12);
        if (preg_match('/[^0-9A-Z]/', $body) === 1 || preg_match('/\D/', $checkDigits) === 1) {
            return ReasonCode::InvalidFormat;
        }

        // Receita Federal reserves the 14-same-digit sequences (00.000.000/0000-00 and so on).
        // The check digits are digits, so only an all-digit value can repeat one character.
        if (self::isRepeated($value)) {
            return ReasonCode::KnownInvalid;
        }

        $dv1 = self::checkDigit($body);
        $dv2 = self::checkDigit($body . $dv1);

        return $checkDigits === $dv1 . $dv2 ? null : ReasonCode::BadCheckDigit;
    }

    /**
     * Headquarters (the order number in positions 9 to 12 is 0001) and whether the
     * number uses the alphanumeric format (any letter present).
     */
    protected function extractMeta(string $normalized): DocumentMeta
    {
        return new DocumentMeta(
            isMatriz: substr($normalized, 8, 4) === '0001',
            isAlphanumeric: preg_match('/[A-Z]/', $normalized) === 1,
        );
    }

    /** Canonical CNPJ mask: XX.XXX.XXX/XXXX-00, with letters allowed in the first 12 positions. */
    protected function mask(string $stripped): string
    {
        return preg_replace(
            '/^([0-9A-Z]{2})([0-9A-Z]{3})([0-9A-Z]{3})([0-9A-Z]{4})(\d{2})$/',
            '$1.$2.$3/$4-$5',
            $stripped,
        ) ?? $stripped;
    }

    /** Twelve characters drawn from 0-9 and A-Z. */
    private static function randomBody(): string
    {
        $body = '';
        for ($i = 0; $i < 12; $i++) {
            $body .= self::ALPHABET[Random::randomInt(0, strlen(self::ALPHABET) - 1)];
        }

        return $body;
    }

    /** True when every character of $value is the same (000..., 111..., and so on). */
    private static function isRepeated(string $value): bool
    {
        return count(array_unique(str_split($value))) === 1;
    }

    /**
     * Mod-11 check digit over $chars. Weights run 2, 3, ..., 9 from the rightmost
     * character and start again at 2 (for DV1 over 12 characters: 5 4 3 2 9 8 7 6 5 4 3 2).
     * A remainder below 2 gives 0, otherwise 11 - remainder.
     */
    private static function checkDigit(string $chars): int
    {
        $sum = 0;
        $weight = 2;
        for ($i = strlen($chars) - 1; $i >= 0; $i--) {
            $sum += (ord($chars[$i]) - 48) * $weight;
            $weight = $weight === 9 ? 2 : $weight + 1;
        }
        $rest = $sum % 11;

        return $rest < 2 ? 0 : 11 - $rest;
    }
}
