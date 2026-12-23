<?php

declare(strict_types=1);

namespace Capibr\ContaBancaria;

use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Support\Random;

/**
 * Agency and account check digits of the Brazilian banks whose rule the bank itself
 * publishes: Banco do Brasil (001), Santander (033), Bradesco (237) and Itaú (341).
 *
 * Static functions that mirror the TypeScript ones:
 *
 * | PHP                                              | TypeScript                       |
 * | ------------------------------------------------ | -------------------------------- |
 * | `ContaBancaria::validate($bank, $ag, $conta)`    | `validate(bank, ag, conta)`      |
 * | `ContaBancaria::isValid($bank, $ag, $conta)`     | `isValid(bank, ag, conta)`       |
 * | `ContaBancaria::format($bank, $ag, $conta)`      | `format(bank, ag, conta)`        |
 * | `ContaBancaria::strip($value)`                   | `strip(value)`                   |
 * | `ContaBancaria::generate($bank, $formatted)`     | `generate(bank, formatted)`      |
 * | `ContaBancaria::supportedBanks()`                | `supportedBanks()`               |
 * | `ContaBancaria::isSupported($bank)`              | `isSupported(bank)`              |
 *
 * @api
 */
final class ContaBancaria
{
    /** The reason given for a bank whose check-digit rule this package does not implement. */
    public const UNSUPPORTED_BANK = 'unsupported_bank';

    /**
     * Validates an agency and an account of a bank, check digits included.
     *
     * The bank picks the rule (see {@see supportedBanks()}); a bank whose rule this package
     * does not implement is unsupported_bank, never valid. The agency is checked first, then
     * the account, each for its format, its length and then its check digit; `field` says
     * which one the reason refers to.
     *
     * @param int|string $bank The COMPE code as an integer (1) or a string ('001').
     * @param string $agencia The agency, with its check digit when the bank's agency has one
     *                        ('1234-3' at Banco do Brasil, '1234' at Itaú).
     * @param string $conta The account with its check digit ('12345-6'); leading zeros may
     *                      be left out.
     */
    public static function validate(int|string $bank, string $agencia, string $conta): ContaBancariaResult
    {
        $ag = self::strip($agencia);
        $ct = self::strip($conta);
        $code = self::normalizeBank($bank);
        $result = fn (?string $reason, ?string $field): ContaBancariaResult => new ContaBancariaResult(
            $reason === null,
            $reason,
            $field,
            $code,
            $ag,
            $ct,
        );

        $rule = self::ruleOf($bank);
        if ($rule === null) {
            return $result(self::UNSUPPORTED_BANK, 'bank');
        }
        $agency = self::readAgency($rule, $ag);
        if (is_string($agency)) {
            return $result($agency, 'agencia');
        }
        $account = self::readAccount($rule, $ct);
        if (is_string($account)) {
            return $result($account, 'conta');
        }
        /** @var string $code */
        if ($rule['agencyHasDv'] && !in_array($agency['dv'], Rules::agencyDv($code, $agency['number']), true)) {
            return $result(ReasonCode::BadCheckDigit->value, 'agencia');
        }
        if (!in_array($account['dv'], Rules::accountDv($code, $agency['number'], $account['number']), true)) {
            return $result(ReasonCode::BadCheckDigit->value, 'conta');
        }

        return $result(null, null);
    }

    /** True when the agency and the account of $bank are valid, check digits included. */
    public static function isValid(int|string $bank, string $agencia, string $conta): bool
    {
        return self::validate($bank, $agencia, $conta)->valid;
    }

    /**
     * The agency and the account in the bank's layout: the number zero-padded to the bank's
     * length, then a hyphen and the check digit (agencia '1234-3', conta '00012345-5').
     * Best-effort, does not check the digits: a field that cannot be read, or both fields of
     * a bank that is not supported, are returned as {@see strip()} gives them.
     */
    public static function format(int|string $bank, string $agencia, string $conta): AgenciaConta
    {
        $ag = self::strip($agencia);
        $ct = self::strip($conta);
        $rule = self::ruleOf($bank);
        if ($rule === null) {
            return new AgenciaConta($ag, $ct);
        }
        $agency = self::readAgency($rule, $ag);
        $account = self::readAccount($rule, $ct);

        return new AgenciaConta(
            is_string($agency) ? $ag : self::mask($agency),
            is_string($account) ? $ct : self::mask($account),
        );
    }

    /**
     * Drops ASCII whitespace, dots and hyphens and upper-cases ASCII letters ('1234-x' gives
     * '1234X'). Any other character is kept, so that validation reports it as invalid_format.
     */
    public static function strip(string $value): string
    {
        return strtoupper(preg_replace('/[\x09-\x0D\x20.\-]/', '', $value) ?? '');
    }

    /**
     * Generates a valid agency and account of a supported bank, for test data. A Bradesco
     * check digit that may be 0 or P is given as 0.
     *
     * @param bool $formatted When true, returns them as {@see format()} gives them; otherwise unmasked.
     * @throws \InvalidArgumentException When the bank is not supported.
     */
    public static function generate(int|string $bank, bool $formatted = false): AgenciaConta
    {
        $rule = self::ruleOf($bank);
        if ($rule === null) {
            throw new \InvalidArgumentException('conta-bancaria: unsupported bank ' . json_encode($bank, JSON_THROW_ON_ERROR));
        }
        /** @var string $code */
        $code = self::normalizeBank($bank);
        $agency = Random::randomDigits(4);
        $account = Random::randomDigits($rule['accountLength']);
        $agencia = $rule['agencyHasDv'] ? $agency . Rules::agencyDv($code, $agency)[0] : $agency;
        $conta = $account . Rules::accountDv($code, $agency, $account)[0];

        return $formatted ? self::format($bank, $agencia, $conta) : new AgenciaConta($agencia, $conta);
    }

    /**
     * The COMPE codes of the banks whose check digits this package checks, in ascending order.
     *
     * @return list<string>
     */
    public static function supportedBanks(): array
    {
        // Numeric string keys ('237') come back as integers: turn them back into codes.
        return array_map(strval(...), array_keys(Rules::BANKS));
    }

    /** True when $bank is one of {@see supportedBanks()} (1, '001', ' 341 '). */
    public static function isSupported(int|string $bank): bool
    {
        return self::ruleOf($bank) !== null;
    }

    /**
     * Reads a bank code as typed: an integer, or a string of 1 to 3 digits with optional ASCII
     * whitespace around it (' 1 ', '001'). Returns the zero-padded three-digit code, or null
     * when the value is not shaped like one.
     */
    private static function normalizeBank(int|string $bank): ?string
    {
        $value = preg_replace('/[\x09-\x0D\x20]/', '', (string) $bank) ?? '';

        return preg_match('/^\d{1,3}$/', $value) === 1 ? str_pad($value, 3, '0', STR_PAD_LEFT) : null;
    }

    /**
     * The rule of a supported bank, or null.
     *
     * @return array{accountLength: int, letter: string|null, agencyHasDv: bool}|null
     */
    private static function ruleOf(int|string $bank): ?array
    {
        $code = self::normalizeBank($bank);

        return $code === null ? null : (Rules::BANKS[$code] ?? null);
    }

    /**
     * The number of an agency or an account, zero-padded to $max digits, with its check digit.
     *
     * @return array{number: string, dv: string|null}|string
     */
    private static function readNumber(string $number, ?string $dv, int $min, int $max): array|string
    {
        if (preg_match('/\D/', $number) === 1) {
            return ReasonCode::InvalidFormat->value;
        }
        $length = strlen($number);
        if ($length < $min || $length > $max) {
            return ReasonCode::WrongLength->value;
        }

        return ['number' => str_pad($number, $max, '0', STR_PAD_LEFT), 'dv' => $dv];
    }

    /**
     * Splits a stripped agency or account into its number (zero-padded to $max digits) and its
     * check digit, or gives the reason it cannot be read: wrong_length when it is empty or the
     * number has fewer than $min or more than $max digits, invalid_format when the number has a
     * character that is not a digit or the check digit is neither a digit nor $letter.
     *
     * @return array{number: string, dv: string|null}|string
     */
    private static function readField(string $value, bool $hasDv, ?string $letter, int $min, int $max): array|string
    {
        if (!$hasDv) {
            return self::readNumber($value, null, $min, $max);
        }
        if ($value === '') {
            return ReasonCode::WrongLength->value;
        }
        $dv = substr($value, -1);
        if (!ctype_digit($dv) && $dv !== $letter) {
            return ReasonCode::InvalidFormat->value;
        }

        return self::readNumber(substr($value, 0, -1), $dv, $min, $max);
    }

    /**
     * @param array{accountLength: int, letter: string|null, agencyHasDv: bool} $rule
     * @return array{number: string, dv: string|null}|string
     */
    private static function readAgency(array $rule, string $value): array|string
    {
        return self::readField($value, $rule['agencyHasDv'], $rule['letter'], 4, 4);
    }

    /**
     * @param array{accountLength: int, letter: string|null, agencyHasDv: bool} $rule
     * @return array{number: string, dv: string|null}|string
     */
    private static function readAccount(array $rule, string $value): array|string
    {
        return self::readField($value, true, $rule['letter'], 1, $rule['accountLength']);
    }

    /** @param array{number: string, dv: string|null} $field */
    private static function mask(array $field): string
    {
        return $field['dv'] === null ? $field['number'] : $field['number'] . '-' . $field['dv'];
    }
}
