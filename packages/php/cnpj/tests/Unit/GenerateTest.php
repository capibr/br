<?php

declare(strict_types=1);

use Capibr\Cnpj\Cnpj;
use Capibr\Core\Support\Random;

/**
 * Makes Random::randomInt() return $numbers in order, then fall back to random_int().
 * Returns the list of [min, max] ranges it was asked for.
 *
 * @param list<int> $numbers
 * @return ArrayObject<int, array{int, int}>
 */
function cnpjDraw(array $numbers): ArrayObject
{
    /** @var ArrayObject<int, array{int, int}> $calls */
    $calls = new ArrayObject();
    Random::useSource(function (int $min, int $max) use ($numbers, $calls): int {
        $i = count($calls);
        $calls->append([$min, $max]);

        return $numbers[$i] ?? random_int($min, $max);
    });

    return $calls;
}

/**
 * Index of each character of $chars in 0-9A-Z.
 *
 * @return list<int>
 */
function cnpjIndexes(string $chars): array
{
    return array_map(
        fn (string $c): int => (int) strpos('0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ', $c),
        str_split($chars),
    );
}

afterEach(function () {
    Random::useSource(null);
});

describe('Cnpj::generate()', function () {
    it('generates valid numeric numbers (500 samples)', function () {
        for ($i = 0; $i < 500; $i++) {
            $value = Cnpj::generate();
            $result = Cnpj::validateValue($value);
            expect($value)->toMatch('/^\d{14}$/')
                ->and($result->valid)->toBeTrue()
                ->and($result->meta?->isAlphanumeric)->toBeFalse();
        }
    });

    it('generates valid alphanumeric numbers with at least one letter (500 samples)', function () {
        for ($i = 0; $i < 500; $i++) {
            $value = Cnpj::generate(false, true);
            $result = Cnpj::validateValue($value);
            expect($value)->toMatch('/^[0-9A-Z]{12}\d{2}$/')
                ->and($result->valid)->toBeTrue()
                ->and($result->meta?->isAlphanumeric)->toBeTrue();
        }
    });

    it('honors the formatted flag', function () {
        for ($i = 0; $i < 50; $i++) {
            $value = Cnpj::generate(true);
            expect($value)->toMatch('/^\d{2}\.\d{3}\.\d{3}\/\d{4}-\d{2}$/')
                ->and(Cnpj::isValidValue($value))->toBeTrue();

            $alpha = Cnpj::generate(true, true);
            expect($alpha)->toMatch('/^[0-9A-Z]{2}\.[0-9A-Z]{3}\.[0-9A-Z]{3}\/[0-9A-Z]{4}-\d{2}$/')
                ->and(Cnpj::isValidValue($alpha))->toBeTrue();
        }
    });

    it('builds the check digits from the random base', function () {
        $calls = cnpjDraw([8, 4, 7, 7, 3, 2, 7, 4, 0, 0, 0, 1]);

        expect(Cnpj::generate())->toBe('84773274000103')
            ->and($calls->getArrayCopy())->toBe(array_fill(0, 12, [0, 9]));
    });

    it('formats the generated number when asked', function () {
        cnpjDraw([8, 4, 7, 7, 3, 2, 7, 4, 0, 0, 0, 1]);

        expect(Cnpj::generate(true))->toBe('84.773.274/0001-03');
    });

    it('draws again when the numeric base is one digit repeated twelve times', function () {
        $calls = cnpjDraw([...array_fill(0, 12, 1), 8, 4, 7, 7, 3, 2, 7, 4, 0, 0, 0, 1]);

        expect(Cnpj::generate())->toBe('84773274000103')
            ->and(count($calls))->toBe(24);
    });

    it('keeps a numeric base where only some digits repeat', function () {
        $calls = cnpjDraw([...array_fill(0, 11, 0), 1]);

        expect(Cnpj::generate())->toBe('00000000000191')
            ->and(count($calls))->toBe(12);
    });

    it('draws the alphanumeric body from 0-9 and A-Z', function () {
        $calls = cnpjDraw(cnpjIndexes('12ABC34501DE'));

        expect(Cnpj::generate(false, true))->toBe('12ABC34501DE35')
            ->and($calls->getArrayCopy())->toBe(array_fill(0, 12, [0, 35]));
    });

    it('formats the alphanumeric number when asked', function () {
        cnpjDraw(cnpjIndexes('12ABC34501DE'));

        expect(Cnpj::generate(true, true))->toBe('12.ABC.345/01DE-35');
    });

    it('reaches both ends of the alphabet', function () {
        cnpjDraw(cnpjIndexes('Z00000000000'));
        expect(Cnpj::generate(false, true))->toBe('Z0000000000001');

        cnpjDraw(array_fill(0, 12, 35));
        expect(Cnpj::generate(false, true))->toBe('ZZZZZZZZZZZZ62');
    });

    it('draws again when the alphanumeric body has no letter', function () {
        $calls = cnpjDraw(cnpjIndexes('847732740001A00000000000'));

        expect(Cnpj::generate(false, true))->toBe('A0000000000032')
            ->and(count($calls))->toBe(24);
    });

    it('keeps an alphanumeric body with a single letter, even in the last position', function () {
        $calls = cnpjDraw(cnpjIndexes('00000000000A'));

        $value = Cnpj::generate(false, true);
        expect(substr($value, 0, 12))->toBe('00000000000A')
            ->and(Cnpj::isValidValue($value))->toBeTrue()
            ->and(count($calls))->toBe(12);
    });

    it('keeps an alphanumeric body made of one letter repeated', function () {
        $calls = cnpjDraw(cnpjIndexes('AAAAAAAAAAAA'));

        $value = Cnpj::generate(false, true);
        expect($value)->toBe('AAAAAAAAAAAA45')
            ->and(Cnpj::isValidValue($value))->toBeTrue()
            ->and(count($calls))->toBe(12);
    });
});
