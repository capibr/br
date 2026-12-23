<?php

declare(strict_types=1);

namespace Capibr\Cartao;

use Capibr\Core\Contracts\AbstractValidatableDocument;
use Capibr\Core\Contracts\DocumentMeta;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Contracts\ValidationResult;
use Capibr\Core\Support\Random;

/**
 * Validates payment card numbers (PAN) with the Luhn algorithm (Mod-10, ISO/IEC 7812).
 *
 * Validation is integrity-only: it proves the number is well-formed and passes the check
 * digit, not that the card exists, is active or was issued. `meta->brand` is a best-effort
 * BIN heuristic ({@see BRAND_RULES}) that can drift as issuers change ranges; do not rely
 * on it for authorization.
 *
 * Use it as an object (`(new Cartao($value))->validate()`, with allow and deny lists)
 * or through the static shortcuts, which mirror the TypeScript helpers:
 *
 * | PHP                                    | TypeScript                   |
 * | -------------------------------------- | ---------------------------- |
 * | `Cartao::validateValue($v)`            | `validate(v)`                |
 * | `Cartao::isValidValue($v)`             | `isValid(v)`                 |
 * | `Cartao::formatValue($v)`              | `format(v)`                  |
 * | `Cartao::stripValue($v)`               | `strip(v)`                   |
 * | `Cartao::generate($brand, $formatted)` | `generate(brand, formatted)` |
 *
 * @api
 */
final class Cartao extends AbstractValidatableDocument
{
    /**
     * Brand detection by BIN, evaluated in order. Elo and Hipercard come before Visa,
     * Mastercard and Amex because their ranges start with 4, 5 or 6 and would otherwise be
     * shadowed. Each rule is [brand, list of regex over the digits]. The patterns only see
     * a validated number (8 digits or more), so a range is written with as few digits as
     * tell it apart: '509' stands for 509000-509999 and '2[3-6]' for 2300-2699.
     *
     * @var list<array{string, list<string>}>
     */
    private const BRAND_RULES = [
        ['elo', [
            '/^(401178|401179|431274|438935|451416|457393|457631|457632|504175)/',
            '/^(627780|636297|636368)/',
            '/^(506699|5067[0-6]\d|50677[0-8])/',
            '/^509/',
            '/^(65003[1-3]|65003[5-9]|6500[45]\d)/',
            '/^(65040[5-9]|6504[1-3]\d|65048[5-9]|65049\d|6505[0-2]\d|65053[0-8])/',
            '/^(65054[1-9]|6505[5-8]\d|65059[0-8]|6507[0-6]\d|65077[0-8]|65081[0-9]|6508[2-8]\d)/',
            '/^(65165[2-9]|6516[6-7]\d|65500\d|6550[1-4]\d|65505[0-8])/',
        ]],
        ['hipercard', [
            '/^(384100|384140|384160|606282|637095|637568|637599|637609|637612)/',
        ]],
        ['amex', ['/^3[47]/']],
        ['visa', ['/^4/']],
        ['mastercard', ['/^(5[1-5]|222[1-9]|22[3-9]\d|2[3-6]|27[01]\d|2720)/']],
    ];

    /**
     * Generator layout per brand: BIN prefixes and the total length. The prefixes are
     * picked so the BIN rules above always detect the intended brand (no Visa prefix
     * overlaps an Elo range, and no prefix is a single repeated digit).
     *
     * @var array<string, array{list<string>, int}>
     */
    private const GENERATE_BRANDS = [
        'visa' => [['47', '48', '49'], 16],
        'mastercard' => [['51', '52', '53', '54'], 16],
        'amex' => [['34', '37'], 15],
        'elo' => [['636368', '504175', '627780'], 16],
        'hipercard' => [['606282', '637095'], 16],
    ];

    /** Luhn's doubled value of each digit: 2 x d, minus 9 when that is above 9. */
    private const DOUBLED = [0, 2, 4, 6, 8, 1, 3, 5, 7, 9];

    /** Validates $value and returns the rich result; meta->brand holds the brand, if known. */
    public static function validateValue(string $value): ValidationResult
    {
        return (new self($value))->validate();
    }

    /** True when $value has 8 to 19 digits and passes Luhn, with or without separators. */
    public static function isValidValue(string $value): bool
    {
        return (new self($value))->isValid();
    }

    /**
     * Groups the digits as printed on the card (4-6-5 for Amex, 4-6-4 for Diners, groups of
     * four otherwise; best-effort: a value under 12 or over 19 digits is returned stripped).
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
     * Generates a test card number that passes Luhn and whose BIN is detected as $brand.
     * For fixtures only: it is not a real card.
     *
     * @param 'visa'|'mastercard'|'amex'|'elo'|'hipercard' $brand Visa by default.
     * @param bool $formatted When true, returns the number grouped as printed on the card.
     *
     * @throws \InvalidArgumentException When $brand is not one of the supported brands.
     */
    public static function generate(string $brand = 'visa', bool $formatted = false): string
    {
        if (!array_key_exists($brand, self::GENERATE_BRANDS)) {
            throw new \InvalidArgumentException("Unknown card brand: {$brand}");
        }

        [$prefixes, $length] = self::GENERATE_BRANDS[$brand];
        $body = Random::randomDigits($length - 1, $prefixes[Random::randomInt(0, count($prefixes) - 1)]);
        $value = $body . self::luhnDigit($body);

        return $formatted ? (new self($value))->format() : $value;
    }

    protected function documentName(): string
    {
        return 'cartao';
    }

    protected function doValidate(): ?ReasonCode
    {
        $digits = $this->sanitize($this->raw());

        // ISO/IEC 7812 allows 8 to 19 digits.
        $len = strlen($digits);
        if ($len < 8 || $len > 19) {
            return ReasonCode::WrongLength;
        }

        // One digit repeated (all zeros, for instance) can pass Luhn but is never a real
        // PAN, consistent with the other document validators.
        if (preg_match('/^(\d)\1*$/', $digits) === 1) {
            return ReasonCode::KnownInvalid;
        }

        return self::luhnSum($digits, false) % 10 === 0 ? null : ReasonCode::BadCheckDigit;
    }

    /**
     * Groups the digits the way they are printed on the card: 4-6-5 for a 15-digit
     * American Express (34, 37), 4-6-4 for a 14-digit Diners Club (30, 36, 38), and groups
     * of four for anything else from 12 to 19 digits. Shorter or longer values are returned
     * unchanged.
     */
    protected function mask(string $stripped): string
    {
        if (preg_match('/^(?:3[47]\d{13}|3[068]\d{12})$/', $stripped) === 1) {
            return substr($stripped, 0, 4) . ' ' . substr($stripped, 4, 6) . ' ' . substr($stripped, 10);
        }

        if (preg_match('/^\d{12,19}$/', $stripped) === 1) {
            return implode(' ', str_split($stripped, 4));
        }

        return $stripped;
    }

    /** Best-effort card brand inferred from the BIN; null when no rule matches. */
    protected function extractMeta(string $normalized): DocumentMeta
    {
        foreach (self::BRAND_RULES as [$brand, $patterns]) {
            foreach ($patterns as $pattern) {
                if (preg_match($pattern, $normalized) === 1) {
                    return new DocumentMeta(brand: $brand);
                }
            }
        }

        return new DocumentMeta();
    }

    /** The check digit that makes $body followed by it pass Luhn. */
    private static function luhnDigit(string $body): int
    {
        return (10 - (self::luhnSum($body, true) % 10)) % 10;
    }

    /**
     * Luhn weighted sum from the rightmost digit, doubling every second digit (a doubled
     * digit above 9 loses 9, see {@see DOUBLED}). $doubleFirst is true when the check digit
     * is not part of $digits yet, so the rightmost digit is the first one doubled.
     */
    private static function luhnSum(string $digits, bool $doubleFirst): int
    {
        $sum = 0;
        $double = $doubleFirst;
        for ($i = strlen($digits) - 1; $i >= 0; $i--) {
            $d = intval($digits[$i]);
            $sum += $double ? self::DOUBLED[$d] : $d;
            $double = !$double;
        }

        return $sum;
    }
}
