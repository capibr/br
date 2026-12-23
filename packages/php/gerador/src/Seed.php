<?php

declare(strict_types=1);

namespace Capibr\Gerador;

use Capibr\Core\Support\Random;

/**
 * Seeded draws. Every generator of the Capibr packages draws through
 * {@see Random::randomInt()}, which reads the source set by {@see Random::useSource()}; the
 * TypeScript `randomInt()` reads `Math.random()`. Both are fed by the same Mulberry32
 * sequence, turned into a number the same way, so one seed gives the same draws, and the same
 * data, in both languages.
 *
 * @internal
 */
final class Seed
{
    /** The largest integer a seed may be: beyond it, a JavaScript number loses digits. */
    public const MAX = 9007199254740991;

    /** The source installed by the innermost {@see run()} in progress, if any. */
    private static ?\Closure $current = null;

    /**
     * Mulberry32: returns the closure that yields the next unsigned 32-bit number of the
     * sequence started by $seed (taken modulo 2^32).
     *
     * @return \Closure(): int
     */
    public static function sequence(int $seed): \Closure
    {
        $state = $seed & 0xFFFFFFFF;

        return static function () use (&$state): int {
            $state = ($state + 0x6D2B79F5) & 0xFFFFFFFF;
            $t = self::mul32($state ^ ($state >> 15), $state | 1);
            $t = (($t + self::mul32($t ^ ($t >> 7), $t | 61)) & 0xFFFFFFFF) ^ $t;

            return $t ^ ($t >> 14);
        };
    }

    /**
     * Runs $fn with every draw of {@see Random::randomInt()} taken from the sequence of $seed,
     * and restores the source that was there before (the one of an outer run, or none).
     *
     * @template T
     *
     * @param \Closure(): T $fn
     * @return T
     *
     * @throws \InvalidArgumentException When $seed is not within ±(2^53 - 1).
     */
    public static function run(int $seed, \Closure $fn): mixed
    {
        if (abs($seed) > self::MAX) {
            throw new \InvalidArgumentException(
                'gerador: the seed must be an integer from -' . self::MAX . ' to ' . self::MAX,
            );
        }

        $next = self::sequence($seed);
        // The same steps as the TypeScript randomInt(): min + floor(Math.random() * (max - min + 1)),
        // with Math.random() being the next number divided by 2^32.
        $source = static fn (int $min, int $max): int => $min + (int) floor($next() / 4294967296 * ($max - $min + 1));

        $previous = self::$current;
        self::$current = $source;
        Random::useSource($source);
        try {
            return $fn();
        } finally {
            self::$current = $previous;
            Random::useSource($previous);
        }
    }

    /** 32-bit multiplication modulo 2^32, without overflowing a 64-bit integer. */
    private static function mul32(int $a, int $b): int
    {
        return ((((($a >> 16) * $b) & 0xFFFF) << 16) + ($a & 0xFFFF) * $b) & 0xFFFFFFFF;
    }
}
