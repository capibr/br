import type { SimpleFaker } from '@faker-js/faker';

/**
 * The part of a Faker instance the plugin draws from: its number module, which reads the
 * instance's seeded randomizer, and its reference date. Every `Faker` and `SimpleFaker` of
 * `@faker-js/faker` has both.
 */
export type FakerLike = Pick<SimpleFaker, 'number' | 'defaultRefDate'>;

/**
 * Runs `fn` with every draw of the Capibr generators taken from `faker`, so that
 * `faker.seed(n)` makes the Capibr values reproducible too. The Capibr packages draw through
 * `randomInt()` of `@capibr/core`, which reads `Math.random()`: it is replaced by
 * `faker.number.float()` (a number from 0 inclusive to 1 exclusive, from the instance's own
 * randomizer) while `fn` runs, and the function that was there before is put back afterwards,
 * even when `fn` throws. `fn` must be synchronous, since the replacement ends when it returns.
 */
export function withFaker<T>(faker: FakerLike, fn: () => T): T {
    const previous = Math.random;
    Math.random = () => faker.number.float();
    try {
        return fn();
    } finally {
        Math.random = previous;
    }
}
