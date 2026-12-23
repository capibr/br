<?php

declare(strict_types=1);

namespace Capibr\Telefone;

use Capibr\Core\Contracts\AbstractValidatableDocument;
use Capibr\Core\Contracts\DocumentMeta;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Contracts\ValidationResult;
use Capibr\Core\Exceptions\ValidationException;
use Capibr\Core\Support\Random;
use Capibr\Ddd\Ddd;
use Capibr\Ddd\DddInfo;

/**
 * Validates Brazilian phone numbers by Anatel's numbering plan (Resolução Anatel
 * 749/2022): numbers with an area code (landline, mobile, satellite), non-geographic
 * numbers (0300, 0303, 0500, 0800, 0900) and designated short codes (190, 192 and others).
 *
 * The input may carry the country code (+55), the national prefix 0, a carrier selection
 * code (0 21 11 ...), ASCII whitespace, dots, hyphens and parentheses.
 *
 * Kinds of number (the `type` of meta and of {@see TelefoneInfo}): landline (8-digit user
 * code starting with 2 to 6), mobile (9 digits starting with 7, 8 or 9), satellite (9
 * digits starting with 700), shared_cost (0300, 0303), donation (0500), toll_free (0800),
 * premium_rate (0900), emergency and public_utility (designated short codes).
 *
 * Use it as an object (`(new Telefone($value))->validate()`, with allow and deny lists)
 * or through the static shortcuts, which mirror the TypeScript helpers:
 *
 * | PHP                                          | TypeScript                 |
 * | -------------------------------------------- | -------------------------- |
 * | `Telefone::validateValue($v)`                | `validate(v)`              |
 * | `Telefone::isValidValue($v)`                 | `isValid(v)`               |
 * | `Telefone::infoValue($v)`                    | `info(v)`                  |
 * | `Telefone::formatValue($v)`                  | `format(v)`                |
 * | `Telefone::formatE164Value($v)`              | `formatE164(v)`            |
 * | `Telefone::stripValue($v)`                   | `strip(v)`                 |
 * | `Telefone::generate($type, $ddd, $formatted)`| `generate(type, ddd, f)`   |
 *
 * @api
 */
final class Telefone extends AbstractValidatableDocument
{
    /** Every kind of number, as `type` names it. */
    public const TYPES = [
        'landline',
        'mobile',
        'satellite',
        'shared_cost',
        'donation',
        'toll_free',
        'premium_rate',
        'emergency',
        'public_utility',
    ];

    /**
     * Series of the non-geographic codes (Código Não Geográfico, 10 digits dialled after
     * the national prefix 0), Resolução Anatel 749/2022, art. 18.
     */
    private const NON_GEOGRAPHIC = [
        '300' => 'shared_cost',
        '303' => 'shared_cost',
        '500' => 'donation',
        '800' => 'toll_free',
        '900' => 'premium_rate',
    ];

    /** Validates $value and returns the rich result (valid, reason, normalized, meta). */
    public static function validateValue(string $value): ValidationResult
    {
        return (new self($value))->validate();
    }

    /** True when $value is a valid Brazilian phone number, masked or not. */
    public static function isValidValue(string $value): bool
    {
        return (new self($value))->isValid();
    }

    /** Kind, area code and state of a valid number, or null when it is not valid. */
    public static function infoValue(string $value): ?TelefoneInfo
    {
        return (new self($value))->info();
    }

    /**
     * National form: (11) 2345-6789, (11) 98765-4321, 0800 123 4567 (best-effort: a value
     * that fits no mask is returned stripped).
     */
    public static function formatValue(string $value): string
    {
        return (new self($value))->format();
    }

    /** E.164 form (+5511987654321) for numbers with an area code; others are returned stripped. */
    public static function formatE164Value(string $value): string
    {
        return (new self($value))->formatE164();
    }

    /**
     * National form without separators: drops whitespace, dots, hyphens, parentheses, the
     * country code and the national prefix (with or without a carrier selection code).
     */
    public static function stripValue(string $value): string
    {
        return (new self($value))->strip();
    }

    /**
     * Generates a valid number of the given kind, for test data.
     *
     * Mobile numbers start with 9 and landlines with 2 to 5, the ranges in use; the plan
     * also reserves 7 and 8 (mobile) and 6 (landline) for later use.
     *
     * @param string $type One of {@see self::TYPES} (default 'mobile').
     * @param int|string|null $ddd The area code for landline, mobile and satellite numbers;
     *                             a random one when null. Ignored by the other kinds.
     * @param bool $formatted When true, returns the national form ({@see format()}).
     * @throws ValidationException (reason unknown_uf) When $ddd is not a Código Nacional in force.
     * @throws \InvalidArgumentException When $type is not one of {@see self::TYPES}.
     */
    public static function generate(string $type = 'mobile', int|string|null $ddd = null, bool $formatted = false): string
    {
        $value = self::draw($type, $ddd);

        return $formatted ? (new self($value))->format() : $value;
    }

    /**
     * Kind, area code and state of a valid number; null when the number is not valid or
     * was accepted by the allow list only (which proves nothing about its shape).
     */
    public function info(): ?TelefoneInfo
    {
        $result = $this->validate();
        if ($result->meta === null) {
            return null;
        }
        /** @var string $type */
        $type = $result->meta->type;

        return new TelefoneInfo(
            $type,
            self::hasAreaCode($type) ? substr($result->normalized, 0, 2) : null,
            $result->meta->uf,
        );
    }

    /**
     * The number in E.164 form (+5511987654321) when it has an area code; any other value
     * is returned as {@see strip()} gives it (best-effort, does not validate).
     */
    public function formatE164(): string
    {
        $n = $this->strip();

        return preg_match('/^[1-9]\d{9,10}$/', $n) === 1 ? '+55' . $n : $n;
    }

    protected function documentName(): string
    {
        return 'telefone';
    }

    /**
     * Brings the number to its national form: drops ASCII whitespace, dots, hyphens and
     * parentheses, then the country code (+55, or 55 before 10 or 11 digits), the national
     * prefix 0 with a carrier selection code (0 + 2 digits before 10 or 11 digits) or alone
     * (before 10 or 11 digits). A non-geographic number keeps its 0. Any other character is
     * kept, so that validation reports it as invalid_format.
     */
    protected function sanitize(string $value): string
    {
        $s = preg_replace('/[\x09-\x0D\x20().\-]/', '', $value) ?? '';
        if (str_starts_with($s, '+55')) {
            return substr($s, 3);
        }
        if (preg_match('/^55\d{10,11}$/', $s) === 1) {
            return substr($s, 2);
        }
        if (preg_match('/^0[1-9]{2}\d{10,11}$/', $s) === 1) {
            return substr($s, 3);
        }
        if (preg_match('/^0\d{10,11}$/', $s) === 1 && !self::isNonGeographic($s)) {
            return substr($s, 1);
        }

        return $s;
    }

    protected function doValidate(): ?ReasonCode
    {
        $n = $this->sanitize($this->raw());
        $length = strlen($n);

        if (preg_match('/\D/', $n) === 1) {
            return ReasonCode::InvalidFormat;
        }

        // Short codes: 3 digits (art. 13), some with extension digits (art. 14, § 3).
        if ($length >= 3 && $length <= 5) {
            return self::shortCodeType($n) !== null ? null : ReasonCode::InvalidFormat;
        }

        // A number that still starts with 0 can only be a non-geographic one (art. 18).
        if (str_starts_with($n, '0')) {
            return self::isNonGeographic($n) ? null : ReasonCode::WrongLength;
        }

        // Area code + 8-digit user code starting with 2 to 6 (art. 11), or + 9-digit user
        // code starting with 7, 8 or 9 (art. 12).
        $pattern = match ($length) {
            10 => '/^[2-6]/',
            11 => '/^[7-9]/',
            default => null,
        };
        if ($pattern === null) {
            return ReasonCode::WrongLength;
        }
        if (preg_match($pattern, substr($n, 2)) !== 1) {
            return ReasonCode::InvalidFormat;
        }

        return Ddd::info(substr($n, 0, 2)) === null ? ReasonCode::UnknownUf : null;
    }

    /** Kind of a valid number, and the state of its area code when it has one. */
    protected function extractMeta(string $normalized): DocumentMeta
    {
        $type = self::typeOf($normalized);
        // A valid number with an area code has one in force, so info() is not null here.
        /** @var DddInfo|null $area */
        $area = self::hasAreaCode($type) ? Ddd::info(substr($normalized, 0, 2)) : null;

        return new DocumentMeta(uf: $area?->uf, type: $type);
    }

    /**
     * National form: (11) 2345-6789, (11) 98765-4321, 0800 123 4567; a short code or a value
     * that fits no mask is returned as {@see strip()} gives it.
     */
    protected function mask(string $stripped): string
    {
        return preg_replace(
            ['/^([1-9]\d)(\d{4})(\d{4})$/', '/^([1-9]\d)(\d{5})(\d{4})$/', '/^(0\d{3})(\d{3})(\d{4})$/'],
            ['($1) $2-$3', '($1) $2-$3', '$1 $2 $3'],
            $stripped,
        ) ?? $stripped;
    }

    /** True for 0 + one of the non-geographic series + 7 digits. */
    private static function isNonGeographic(string $value): bool
    {
        return preg_match('/^0\d{10}$/', $value) === 1 && array_key_exists(substr($value, 1, 3), self::NON_GEOGRAPHIC);
    }

    private static function hasAreaCode(string $type): bool
    {
        return $type === 'landline' || $type === 'mobile' || $type === 'satellite';
    }

    /**
     * Kind of a valid number. A number with an area code never matches a non-geographic
     * series at positions 2 to 4: its user code starts with 2 to 9, and every series has a
     * 0 in the middle.
     */
    private static function typeOf(string $n): string
    {
        return self::shortCodeType($n)
            ?? self::NON_GEOGRAPHIC[substr($n, 1, 3)]
            ?? (strlen($n) === 10 ? 'landline' : (substr($n, 2, 3) === '700' ? 'satellite' : 'mobile'));
    }

    /** Kind of a designated short code, or null when $n is none. */
    private static function shortCodeType(string $n): ?string
    {
        return in_array($n, ShortCodes::EMERGENCY, true)
            ? 'emergency'
            : (in_array($n, ShortCodes::PUBLIC_UTILITY, true) ? 'public_utility' : null);
    }

    private static function draw(string $type, int|string|null $ddd): string
    {
        $shortCodes = match ($type) {
            'emergency' => ShortCodes::EMERGENCY,
            'public_utility' => ShortCodes::PUBLIC_UTILITY,
            default => [],
        };
        if ($shortCodes !== []) {
            return $shortCodes[Random::randomInt(0, count($shortCodes) - 1)];
        }

        $series = array_keys(array_filter(self::NON_GEOGRAPHIC, fn (string $t): bool => $t === $type));
        if ($series !== []) {
            return '0' . $series[Random::randomInt(0, count($series) - 1)] . Random::randomDigits(7);
        }

        if ($type !== 'mobile' && $type !== 'landline' && $type !== 'satellite') {
            throw new \InvalidArgumentException('telefone: unknown type ' . json_encode($type, JSON_THROW_ON_ERROR));
        }

        $area = self::areaCode($ddd);
        if ($type === 'mobile') {
            return $area . '9' . Random::randomDigits(8);
        }

        return $type === 'landline'
            ? $area . Random::randomInt(2, 5) . Random::randomDigits(7)
            : $area . '700' . Random::randomDigits(6);
    }

    /** The given area code, checked, or a random one in force. */
    private static function areaCode(int|string|null $ddd): string
    {
        if ($ddd === null) {
            $codes = Ddd::all();

            return $codes[Random::randomInt(0, count($codes) - 1)]->ddd;
        }
        $entry = Ddd::info($ddd);
        if ($entry === null) {
            throw new ValidationException('telefone', ReasonCode::UnknownUf, (string) $ddd);
        }

        return $entry->ddd;
    }
}
