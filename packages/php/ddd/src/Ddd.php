<?php

declare(strict_types=1);

namespace Capibr\Ddd;

/**
 * The Códigos Nacionais (DDD) of Anatel's numbering plan.
 *
 * Static functions that mirror the TypeScript ones:
 *
 * | PHP                   | TypeScript      |
 * | --------------------- | --------------- |
 * | `Ddd::info($ddd)`     | `info(ddd)`     |
 * | `Ddd::isValid($ddd)`  | `isValid(ddd)`  |
 * | `Ddd::byUf($uf)`      | `byUf(uf)`      |
 * | `Ddd::all()`          | `all()`         |
 *
 * @api
 */
final class Ddd
{
    /**
     * The code's entry, or null when it is not a Código Nacional in force.
     *
     * @param int|string $ddd The code as an integer (11) or a string ('11', '(11)', '011').
     */
    public static function info(int|string $ddd): ?DddInfo
    {
        $code = self::normalize($ddd);
        foreach (Codes::ALL as $entry) {
            if ($entry['ddd'] === $code) {
                return new DddInfo($entry['ddd'], $entry['uf'], $entry['ufs'], $entry['cities']);
            }
        }

        return null;
    }

    /** True when $ddd is a Código Nacional in force ('11', '(61)', '011', 11). */
    public static function isValid(int|string $ddd): bool
    {
        return self::info($ddd) !== null;
    }

    /**
     * The codes used in a state, in ascending order: every code with a municipality of the
     * state in Anatel's table (byUf('GO') includes '61'). An unknown state gives [].
     *
     * @param string $uf The UF abbreviation in any case, ASCII whitespace around it allowed.
     * @return list<string>
     */
    public static function byUf(string $uf): array
    {
        $target = strtoupper(preg_replace('/[\x09-\x0D\x20]/', '', $uf) ?? '');
        $codes = [];
        foreach (Codes::ALL as $entry) {
            if (in_array($target, $entry['ufs'], true)) {
                $codes[] = $entry['ddd'];
            }
        }

        return $codes;
    }

    /**
     * Every Código Nacional in force, in ascending order of the code.
     *
     * @return list<DddInfo>
     */
    public static function all(): array
    {
        return array_map(
            fn (array $entry): DddInfo => new DddInfo($entry['ddd'], $entry['uf'], $entry['ufs'], $entry['cities']),
            Codes::ALL,
        );
    }

    /**
     * Reads a DDD as typed: an integer, or a string with optional ASCII whitespace and
     * parentheses around it (' (11) ') and an optional leading national prefix 0 ('011').
     * Returns the two digits, or null when the value is not shaped like a DDD.
     */
    private static function normalize(int|string $ddd): ?string
    {
        $value = preg_replace('/[\x09-\x0D\x20()]/', '', (string) $ddd) ?? '';

        return preg_match('/^0?(\d{2})$/', $value, $match) === 1 ? $match[1] : null;
    }
}
