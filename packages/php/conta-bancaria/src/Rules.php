<?php

declare(strict_types=1);

namespace Capibr\ContaBancaria;

/**
 * The check-digit rule of each supported bank. Internal: {@see ContaBancaria} reads it.
 *
 * Every rule below comes from a document published by the bank itself; see the README for
 * the documents and their dates. A bank goes in only when its rule is written down there.
 *
 * @internal
 */
final class Rules
{
    /**
     * The supported banks, by COMPE code (PHP turns '237' and '341' into integer keys): the digits of the account number without its check
     * digit (shorter numbers are zero-padded), the letter the bank uses as a check digit
     * besides 0 to 9, and whether its 4-digit agency has a check digit.
     *
     * @var array<int|string, array{accountLength: int, letter: string|null, agencyHasDv: bool}>
     */
    public const BANKS = [
        '001' => ['accountLength' => 8, 'letter' => 'X', 'agencyHasDv' => true],
        '033' => ['accountLength' => 8, 'letter' => null, 'agencyHasDv' => false],
        '237' => ['accountLength' => 7, 'letter' => 'P', 'agencyHasDv' => true],
        '341' => ['accountLength' => 5, 'letter' => null, 'agencyHasDv' => false],
    ];

    /** Santander's weights for agency (4) + 00 + account (8), in order. */
    private const SANTANDER_WEIGHTS = [9, 7, 3, 1, 0, 0, 9, 7, 1, 3, 1, 9, 7, 3];

    /**
     * The accepted check digits of a 4-digit agency of a bank whose agency has one
     * (Banco do Brasil and Bradesco).
     *
     * @return list<string>
     */
    public static function agencyDv(string $bank, string $agency): array
    {
        return $bank === '001' ? [self::mod11BancoDoBrasil($agency)] : self::mod11Bradesco($agency);
    }

    /**
     * The accepted check digits of an account, given the agency and the zero-padded account.
     *
     * @return list<string>
     */
    public static function accountDv(string $bank, string $agency, string $account): array
    {
        return match ($bank) {
            '001' => [self::mod11BancoDoBrasil($account)],
            '033' => [self::santander($agency, $account)],
            '237' => self::mod11Bradesco($account),
            default => [self::mod10Itau($agency . $account)],
        };
    }

    /**
     * Banco do Brasil's módulo 11: weights 9 down to 2 from the rightmost digit (starting over
     * at 9 after 2), the check digit is the remainder of the sum by 11, and a remainder of 10
     * is X. Used for the agency prefix and the account ("código do cedente").
     */
    public static function mod11BancoDoBrasil(string $digits): string
    {
        $sum = 0;
        $weight = 9;
        for ($i = strlen($digits) - 1; $i >= 0; $i--) {
            $sum += intval($digits[$i]) * $weight;
            $weight = $weight === 2 ? 9 : $weight - 1;
        }
        $rest = $sum % 11;

        return $rest === 10 ? 'X' : (string) $rest;
    }

    /**
     * Bradesco's módulo 11: weights 2 to 7 from the rightmost digit (starting over at 2 after
     * 7), the check digit is 11 minus the remainder of the sum by 11; a remainder of 0 gives
     * 0, and a remainder of 1 gives 0 or P (the manual allows both).
     *
     * @return list<string>
     */
    public static function mod11Bradesco(string $digits): array
    {
        $sum = 0;
        $weight = 2;
        for ($i = strlen($digits) - 1; $i >= 0; $i--) {
            $sum += intval($digits[$i]) * $weight;
            $weight = $weight === 7 ? 2 : $weight + 1;
        }
        $rest = $sum % 11;
        if ($rest === 1) {
            return ['0', 'P'];
        }

        return [$rest === 0 ? '0' : (string) (11 - $rest)];
    }

    /**
     * Itaú's módulo 10: weights 2 and 1 alternating from the rightmost digit, the digits of
     * each product are summed, and the check digit is 10 minus the remainder of the sum by 10
     * (0 when the remainder is 0).
     */
    public static function mod10Itau(string $digits): string
    {
        $sum = 0;
        $weight = 2;
        for ($i = strlen($digits) - 1; $i >= 0; $i--) {
            $product = intval($digits[$i]) * $weight;
            $sum += intdiv($product, 10) + $product % 10;
            $weight = 3 - $weight;
        }

        return (string) ((10 - $sum % 10) % 10);
    }

    /**
     * Santander's account check digit: agency, 00 and the 8-digit account multiplied by
     * 9,7,3,1,0,0,9,7,1,3,1,9,7,3, keeping the units of each product; the check digit is 10
     * minus the units of the total (0 when they are 0).
     */
    public static function santander(string $agency, string $account): string
    {
        $digits = $agency . '00' . $account;
        $sum = 0;
        foreach (self::SANTANDER_WEIGHTS as $i => $weight) {
            $sum += (intval($digits[$i]) * $weight) % 10;
        }

        return (string) ((10 - $sum % 10) % 10);
    }
}
