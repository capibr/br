<?php

declare(strict_types=1);

use Capibr\Core\Support\Random;
use Capibr\Cpf\Cpf;

/**
 * Faz Random::randomInt() devolver $digits em ordem e depois voltar a random_int().
 * Devolve um contador de quantos números foram sorteados.
 *
 * @param list<int> $digits
 * @return ArrayObject<int, int>
 */
function drawDigits(array $digits): ArrayObject
{
    $calls = new ArrayObject([0]);
    Random::useSource(function (int $min, int $max) use ($digits, $calls): int {
        $i = $calls[0];
        $calls[0] = $i + 1;

        return $digits[$i] ?? random_int($min, $max);
    });

    return $calls;
}

afterEach(function () {
    Random::useSource(null);
});

describe('Cpf::generate()', function () {
    it('generates valid numbers (500 samples)', function () {
        for ($i = 0; $i < 500; $i++) {
            $value = Cpf::generate();
            expect($value)->toMatch('/^\d{11}$/')
                ->and(Cpf::isValidValue($value))->toBeTrue();
        }
    });

    it('honors the formatted flag', function () {
        for ($i = 0; $i < 50; $i++) {
            $value = Cpf::generate(true);
            expect($value)->toMatch('/^\d{3}\.\d{3}\.\d{3}-\d{2}$/')
                ->and(Cpf::isValidValue($value))->toBeTrue();
        }
    });

    it('builds the check digits from the random base', function () {
        drawDigits([5, 2, 9, 9, 8, 2, 2, 4, 7]);

        expect(Cpf::generate())->toBe('52998224725');
    });

    it('formats the generated number when asked', function () {
        drawDigits([5, 2, 9, 9, 8, 2, 2, 4, 7]);

        expect(Cpf::generate(true))->toBe('529.982.247-25');
    });

    it('draws again when the base is one digit repeated nine times', function () {
        $calls = drawDigits([1, 1, 1, 1, 1, 1, 1, 1, 1, 5, 2, 9, 9, 8, 2, 2, 4, 7]);

        expect(Cpf::generate())->toBe('52998224725')
            ->and($calls[0])->toBe(18);
    });

    it('keeps a base where only some digits repeat', function () {
        $calls = drawDigits([1, 1, 1, 1, 1, 1, 1, 1, 2]);

        $value = Cpf::generate();
        expect(substr($value, 0, 9))->toBe('111111112')
            ->and(Cpf::isValidValue($value))->toBeTrue()
            ->and($calls[0])->toBe(9);
    });
});
