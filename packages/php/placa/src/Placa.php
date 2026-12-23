<?php

declare(strict_types=1);

namespace Capibr\Placa;

use Capibr\Core\Contracts\AbstractValidatableDocument;
use Capibr\Core\Contracts\DocumentMeta;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Contracts\ValidationResult;
use Capibr\Core\Support\Random;

/**
 * Validates Brazilian vehicle plates in the Mercosul layout: three letters, a digit, a
 * letter and two digits (LLLNLNN, as in BRA1A23).
 *
 * The plate has no separator, so format() returns the normalized value.
 *
 * Use it as an object (`(new Placa($value))->validate()`, with allow and deny lists)
 * or through the static shortcuts, which mirror the TypeScript helpers:
 *
 * | PHP                           | TypeScript    |
 * | ----------------------------- | ------------- |
 * | `Placa::validateValue($v)`    | `validate(v)` |
 * | `Placa::isValidValue($v)`     | `isValid(v)`  |
 * | `Placa::formatValue($v)`      | `format(v)`   |
 * | `Placa::stripValue($v)`       | `strip(v)`    |
 * | `Placa::generate($formatted)` | `generate(f)` |
 *
 * @api
 */
final class Placa extends AbstractValidatableDocument
{
    /** Letters a plate draws from, in the order the generator draws them. */
    private const LETTERS = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ';

    /** Validates $value and returns the rich result (valid, reason, normalized, meta). */
    public static function validateValue(string $value): ValidationResult
    {
        return (new self($value))->validate();
    }

    /** True when $value is a valid plate, with or without separators. */
    public static function isValidValue(string $value): bool
    {
        return (new self($value))->isValid();
    }

    /** The Mercosul plate has no separator: returns the normalized plate. */
    public static function formatValue(string $value): string
    {
        return (new self($value))->format();
    }

    /** Uppercases the letters and removes every character that is not A-Z or 0-9. */
    public static function stripValue(string $value): string
    {
        return (new self($value))->strip();
    }

    /**
     * Generates a valid plate in the Mercosul layout (LLLNLNN).
     *
     * @param bool|null $formatted The Mercosul plate has no separator, so the plate is the same
     *                             either way; kept for the same signature as the other documents.
     * @return string A plate that always passes {@see validate()}.
     */
    public static function generate(?bool $formatted = null): string
    {
        return self::letter() . self::letter() . self::letter() . self::digit()
            . self::letter() . self::digit() . self::digit();
    }

    protected function documentName(): string
    {
        return 'placa';
    }

    /**
     * A plate keeps its letters, so it cannot strip to digits only: uppercases ASCII
     * letters and removes every character that is not A-Z or 0-9 (separators, spaces
     * and any non-ASCII character).
     */
    protected function sanitize(string $value): string
    {
        return preg_replace('/[^A-Z0-9]/', '', strtoupper($value)) ?? '';
    }

    protected function doValidate(): ?ReasonCode
    {
        $value = $this->sanitize($this->raw());

        // A plate has exactly 7 characters.
        if (strlen($value) !== 7) {
            return ReasonCode::WrongLength;
        }

        // Mercosul layout: three letters, a digit, a letter and two digits. The value has
        // 7 characters, so a 7-character pattern matches all of it without anchors.
        if (preg_match('/[A-Z]{3}\d[A-Z]\d{2}/', $value) !== 1) {
            return ReasonCode::InvalidFormat;
        }

        return null;
    }

    /** Layout of a valid plate in meta->pattern: 'mercosul'. */
    protected function extractMeta(string $normalized): DocumentMeta
    {
        return new DocumentMeta(pattern: 'mercosul');
    }

    /** One letter from A to Z. */
    private static function letter(): string
    {
        return self::LETTERS[Random::randomInt(0, 25)];
    }

    /** One digit from 0 to 9. */
    private static function digit(): string
    {
        return (string) Random::randomInt(0, 9);
    }
}
