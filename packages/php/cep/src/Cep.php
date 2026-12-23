<?php

declare(strict_types=1);

namespace Capibr\Cep;

use Capibr\Core\Contracts\AbstractValidatableDocument;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Contracts\ValidationResult;
use Capibr\Core\Support\Random;

/**
 * Validates Brazilian CEP (Código de Endereçamento Postal) numbers.
 *
 * Format-only: a CEP is valid when exactly 8 digits remain once every other
 * character is removed. There is no check digit.
 *
 * Use it as an object (`(new Cep($value))->validate()`, with allow and deny lists)
 * or through the static shortcuts, which mirror the TypeScript helpers:
 *
 * | PHP                         | TypeScript        |
 * | --------------------------- | ----------------- |
 * | `Cep::validateValue($v)`    | `validate(v)`     |
 * | `Cep::isValidValue($v)`     | `isValid(v)`      |
 * | `Cep::formatValue($v)`      | `format(v)`       |
 * | `Cep::stripValue($v)`       | `strip(v)`        |
 * | `Cep::generate($formatted)` | `generate(f)`     |
 *
 * @api
 */
final class Cep extends AbstractValidatableDocument
{
    /** Validates $value and returns the rich result (valid, reason, normalized, meta). */
    public static function validateValue(string $value): ValidationResult
    {
        return (new self($value))->validate();
    }

    /** True when $value is a valid CEP, masked or not. */
    public static function isValidValue(string $value): bool
    {
        return (new self($value))->isValid();
    }

    /** Applies the mask 00000-000 (best-effort: a value that does not fit is returned stripped). */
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
     * Generates a valid CEP (8 random digits; format-only, no check digit).
     *
     * @param bool $formatted When true, returns the masked form (00000-000).
     * @return string A number that always passes {@see validate()}.
     */
    public static function generate(bool $formatted = false): string
    {
        $value = Random::randomDigits(8);

        return $formatted ? (new self($value))->format() : $value;
    }

    protected function documentName(): string
    {
        return 'cep';
    }

    protected function doValidate(): ?ReasonCode
    {
        $digits = $this->sanitize($this->raw());

        // CEP (postal code) must have exactly 8 digits.
        // This is a format check only: range and locality rules belong to the consuming
        // application, since Correios (ECT) may assign new ranges after this release.
        return strlen($digits) === 8 ? null : ReasonCode::WrongLength;
    }

    /** Canonical CEP mask: 00000-000. */
    protected function mask(string $stripped): string
    {
        return preg_replace('/^(\d{5})(\d{3})$/', '$1-$2', $stripped) ?? $stripped;
    }
}
