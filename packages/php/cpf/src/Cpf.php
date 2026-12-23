<?php

declare(strict_types=1);

namespace Capibr\Cpf;

use Capibr\Core\Contracts\AbstractValidatableDocument;
use Capibr\Core\Contracts\DocumentMeta;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Contracts\ValidationResult;
use Capibr\Core\Support\Random;

/**
 * Validates Brazilian CPF (Cadastro de Pessoas Físicas) numbers.
 *
 * Applies the Mod-11 check-digit algorithm with two verification digits.
 *
 * Use it as an object (`(new Cpf($value))->validate()`, with allow and deny lists)
 * or through the static shortcuts, which mirror the TypeScript helpers:
 *
 * | PHP                         | TypeScript        |
 * | --------------------------- | ----------------- |
 * | `Cpf::validateValue($v)`    | `validate(v)`     |
 * | `Cpf::isValidValue($v)`     | `isValid(v)`      |
 * | `Cpf::formatValue($v)`      | `format(v)`       |
 * | `Cpf::stripValue($v)`       | `strip(v)`        |
 * | `Cpf::generate($formatted)` | `generate(f)`     |
 *
 * @api
 */
final class Cpf extends AbstractValidatableDocument
{
    /**
     * Fiscal region by the 9th digit (index 8). Each digit maps to a group of
     * states, not a single UF, so the value is the region's state list.
     *
     * @var list<string>
     */
    private const FISCAL_REGIONS = [
        'RS',
        'DF-GO-MS-MT-TO',
        'AC-AM-AP-PA-RO-RR',
        'CE-MA-PI',
        'AL-PB-PE-RN',
        'BA-SE',
        'MG',
        'ES-RJ',
        'SP',
        'PR-SC',
    ];

    /** Validates $value and returns the rich result (valid, reason, normalized, meta). */
    public static function validateValue(string $value): ValidationResult
    {
        return (new self($value))->validate();
    }

    /** True when $value is a valid CPF, masked or not. */
    public static function isValidValue(string $value): bool
    {
        return (new self($value))->isValid();
    }

    /** Applies the mask 000.000.000-00 (best-effort: a value that does not fit is returned stripped). */
    public static function formatValue(string $value): string
    {
        return (new self($value))->format();
    }

    /** Removes every character that is not a digit. */
    public static function stripValue(string $value): string
    {
        return (new self($value))->strip();
    }

    /**
     * Generates a valid CPF.
     *
     * @param bool $formatted When true, returns the masked form (000.000.000-00).
     * @return string A number that always passes {@see validate()}.
     */
    public static function generate(bool $formatted = false): string
    {
        // 9 random base digits, avoiding the all-same-digit sequence (reserved as invalid).
        do {
            $base = Random::randomDigits(9);
        } while (self::isRepeated($base));

        $dv1 = self::checkDigit($base, 10);
        $dv2 = self::checkDigit($base . $dv1, 11);
        $value = $base . $dv1 . $dv2;

        return $formatted ? (new self($value))->format() : $value;
    }

    protected function documentName(): string
    {
        return 'cpf';
    }

    protected function doValidate(): ?ReasonCode
    {
        $digits = $this->sanitize($this->raw());

        // CPF must have exactly 11 digits.
        if (strlen($digits) !== 11) {
            return ReasonCode::WrongLength;
        }

        // Receita Federal reserves every 11-same-digit sequence (000...000, 111...111)
        // as invalid: no valid CPF has all digits equal.
        if (self::isRepeated($digits)) {
            return ReasonCode::KnownInvalid;
        }

        // DV1: weighted sum of the first 9 digits (weights 10 down to 2), mod 11.
        // DV2: weighted sum of the first 10 digits, DV1 included (weights 11 down to 2), mod 11.
        // In both, a remainder below 2 gives 0, otherwise 11 - remainder.
        $dv1 = self::checkDigit(substr($digits, 0, 9), 10);
        $dv2 = self::checkDigit(substr($digits, 0, 10), 11);

        if ($digits[9] !== (string) $dv1 || $digits[10] !== (string) $dv2) {
            return ReasonCode::BadCheckDigit;
        }

        return null;
    }

    /** Fiscal region (group of states) inferred from the 9th digit. */
    protected function extractMeta(string $normalized): DocumentMeta
    {
        return new DocumentMeta(uf: self::FISCAL_REGIONS[intval($normalized[8])]);
    }

    /** Canonical CPF mask: 000.000.000-00. */
    protected function mask(string $stripped): string
    {
        return preg_replace('/^(\d{3})(\d{3})(\d{3})(\d{2})$/', '$1.$2.$3-$4', $stripped) ?? $stripped;
    }

    /** True when every character of $digits is the same (000..., 111..., and so on). */
    private static function isRepeated(string $digits): bool
    {
        return count(array_unique(str_split($digits))) === 1;
    }

    /**
     * Mod-11 check digit over $digits with descending weights starting at
     * $startWeight. Remainder < 2 yields 0 (the CPF convention).
     */
    private static function checkDigit(string $digits, int $startWeight): int
    {
        $sum = 0;
        foreach (str_split($digits) as $i => $digit) {
            $sum += intval($digit) * ($startWeight - $i);
        }
        $rest = $sum % 11;

        return $rest < 2 ? 0 : 11 - $rest;
    }
}
