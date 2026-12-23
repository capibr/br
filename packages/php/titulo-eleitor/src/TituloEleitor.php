<?php

declare(strict_types=1);

namespace Capibr\TituloEleitor;

use Capibr\Core\Contracts\AbstractValidatableDocument;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Contracts\ValidationResult;
use Capibr\Core\Support\Random;

/**
 * Validates Brazilian voter registration numbers (título de eleitor, número de
 * inscrição eleitoral).
 *
 * The 12 digits are an 8-digit sequential number, the 2-digit code of the state
 * where the registration was made (01 to 28), and two Mod-11 check digits: the
 * first over the sequential number, the second over the state code followed by
 * the first check digit (Resolução TSE nº 23.659/2021, art. 36).
 *
 * Use it as an object (`(new TituloEleitor($value))->validate()`, with allow and
 * deny lists) or through the static shortcuts, which mirror the TypeScript helpers:
 *
 * | PHP                                   | TypeScript        |
 * | ------------------------------------- | ----------------- |
 * | `TituloEleitor::validateValue($v)`    | `validate(v)`     |
 * | `TituloEleitor::isValidValue($v)`     | `isValid(v)`      |
 * | `TituloEleitor::formatValue($v)`      | `format(v)`       |
 * | `TituloEleitor::stripValue($v)`       | `strip(v)`        |
 * | `TituloEleitor::generate($formatted)` | `generate(f)`     |
 *
 * @api
 */
final class TituloEleitor extends AbstractValidatableDocument
{
    /** Validates $value and returns the rich result (valid, reason, normalized, meta). */
    public static function validateValue(string $value): ValidationResult
    {
        return (new self($value))->validate();
    }

    /** True when $value is a valid título de eleitor, with separators or not. */
    public static function isValidValue(string $value): bool
    {
        return (new self($value))->isValid();
    }

    /**
     * The título de eleitor has no canonical mask: returns the digits alone, like
     * {@see stripValue()}. Kept so every Capibr package has the same shortcuts.
     */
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
     * Generates a valid voter registration number.
     *
     * @param bool|null $formatted Ignored: the título de eleitor has no canonical mask, so the
     *                             value is the same either way. The flag is kept so every
     *                             Capibr generator takes the same arguments.
     * @return string A number that always passes {@see validate()}.
     */
    public static function generate(?bool $formatted = null): string
    {
        // 8-digit sequential number and a state code from 01 to 28.
        $serial = str_pad((string) Random::randomInt(1, 99999999), 8, '0', STR_PAD_LEFT);
        $uf = str_pad((string) Random::randomInt(1, 28), 2, '0', STR_PAD_LEFT);

        $dv1 = self::firstCheckDigit($serial);
        $dv2 = self::secondCheckDigit($uf, $dv1);
        return $serial . $uf . $dv1 . $dv2;
    }

    protected function documentName(): string
    {
        return 'titulo-eleitor';
    }

    protected function doValidate(): ?ReasonCode
    {
        $digits = $this->sanitize($this->raw());

        // The registration number has exactly 12 digits.
        if (strlen($digits) !== 12) {
            return ReasonCode::WrongLength;
        }

        // The electoral court does not issue all-same-digit sequences.
        if (self::isRepeated($digits)) {
            return ReasonCode::KnownInvalid;
        }

        $uf = substr($digits, 8, 2);
        $dv1 = self::firstCheckDigit(substr($digits, 0, 8));
        $dv2 = self::secondCheckDigit($uf, $dv1);

        if ($digits[10] !== (string) $dv1 || $digits[11] !== (string) $dv2) {
            return ReasonCode::BadCheckDigit;
        }

        // The state code runs from 01 (SP) to 28 (Exterior, ZZ): Resolução TSE nº 23.659/2021,
        // art. 36, sole paragraph, item b.
        $code = intval($uf);
        if ($code < 1 || $code > 28) {
            return ReasonCode::UnknownUf;
        }

        return null;
    }

    /** True when every character of $digits is the same (000..., 111..., and so on). */
    private static function isRepeated(string $digits): bool
    {
        return count(array_unique(str_split($digits))) === 1;
    }

    /** Weighted sum of the sequential number (weights 2 to 9), mod 11; 10 gives 0. */
    private static function firstCheckDigit(string $serial): int
    {
        $sum = 0;
        foreach (str_split($serial) as $i => $digit) {
            $sum += intval($digit) * ($i + 2);
        }
        $dv = $sum % 11;

        return $dv === 10 ? 0 : $dv;
    }

    /** State code digits and the first check digit (weights 7, 8, 9), mod 11; 10 gives 0. */
    private static function secondCheckDigit(string $uf, int $dv1): int
    {
        $sum = $dv1 * 9;
        foreach (str_split($uf) as $i => $digit) {
            $sum += intval($digit) * ($i + 7);
        }
        $dv = $sum % 11;

        return $dv === 10 ? 0 : $dv;
    }
}
