<?php

declare(strict_types=1);

namespace Capibr\Placa;

use Capibr\Core\Contracts\AbstractValidatableDocument;
use Capibr\Core\Contracts\DocumentMeta;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Contracts\ValidationResult;
use Capibr\Core\Support\Random;

/**
 * Validates Brazilian vehicle plates in both layouts in use:
 *
 * - Mercosul: three letters, a digit, a letter and two digits (LLLNLNN, as in BRA1A23),
 *   written without a separator.
 * - Old (the gray plate, still valid until the vehicle changes plates): three letters and
 *   four digits (LLLNNNN), written with a hyphen (ABC-1234).
 *
 * meta->pattern says which one a valid plate uses: 'mercosul' or 'old'.
 *
 * Use it as an object (`(new Placa($value))->validate()`, with allow and deny lists)
 * or through the static shortcuts, which mirror the TypeScript helpers:
 *
 * | PHP                          | TypeScript       |
 * | ---------------------------- | ---------------- |
 * | `Placa::validateValue($v)`   | `validate(v)`    |
 * | `Placa::isValidValue($v)`    | `isValid(v)`     |
 * | `Placa::formatValue($v)`     | `format(v)`      |
 * | `Placa::stripValue($v)`      | `strip(v)`       |
 * | `Placa::generate($f, $old)`  | `generate(f, o)` |
 *
 * @api
 */
final class Placa extends AbstractValidatableDocument
{
    /** Letters a plate draws from, in the order the generator draws them. */
    private const LETTERS = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ';

    /**
     * Layouts of a 7-character plate. Validation and metadata only test a value that already
     * has 7 characters, so a 7-character pattern matches all of it without anchors.
     */
    private const MERCOSUL = '/[A-Z]{3}\d[A-Z]\d{2}/';
    private const OLD = '/[A-Z]{3}\d{4}/';

    /** Validates $value and returns the rich result (valid, reason, normalized, meta). */
    public static function validateValue(string $value): ValidationResult
    {
        return (new self($value))->validate();
    }

    /** True when $value is a valid plate (Mercosul or old), with or without separators. */
    public static function isValidValue(string $value): bool
    {
        return (new self($value))->isValid();
    }

    /**
     * Writes an old plate with its hyphen (ABC-1234); any other value, a Mercosul plate
     * included, is returned normalized.
     */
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
     * Generates a valid plate.
     *
     * @param bool $formatted When true, an old plate comes with its hyphen (ABC-1234); a
     *                        Mercosul plate has no separator, so it is the same either way.
     * @param bool $old When true, the plate uses the old layout (LLLNNNN); otherwise the
     *                  Mercosul layout (LLLNLNN).
     * @return string A plate that always passes {@see validate()}.
     */
    public static function generate(bool $formatted = false, bool $old = false): string
    {
        $plate = self::letter() . self::letter() . self::letter() . self::digit()
            . ($old ? self::digit() : self::letter()) . self::digit() . self::digit();

        return $formatted ? (new self($plate))->format() : $plate;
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

        // Mercosul (LLLNLNN) or old (LLLNNNN) layout.
        if (preg_match(self::MERCOSUL, $value) !== 1 && preg_match(self::OLD, $value) !== 1) {
            return ReasonCode::InvalidFormat;
        }

        return null;
    }

    /** Layout of a valid plate in meta->pattern: 'old' or 'mercosul'. */
    protected function extractMeta(string $normalized): DocumentMeta
    {
        return new DocumentMeta(pattern: preg_match(self::OLD, $normalized) === 1 ? 'old' : 'mercosul');
    }

    /** The old plate is written with a hyphen (ABC-1234); the Mercosul plate has none. */
    protected function mask(string $stripped): string
    {
        return preg_replace('/^([A-Z]{3})(\d{4})$/', '$1-$2', $stripped) ?? $stripped;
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
