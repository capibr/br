<?php

declare(strict_types=1);

use Capibr\Cep\Cep;
use Capibr\Core\Support\Random;

/**
 * Faz Random::randomInt() devolver $digits em ordem e depois voltar a random_int().
 * Devolve um contador de quantos números foram sorteados.
 *
 * @param list<int> $digits
 * @return ArrayObject<int, int>
 */
function drawCepDigits(array $digits): ArrayObject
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

describe('Cep::generate()', function () {
    it('returns an unmasked CEP by default and a masked one on request', function () {
        expect(Cep::generate())->toMatch('/^\d{8}$/')
            ->and(Cep::generate(true))->toMatch('/^\d{5}-\d{3}$/');
    });

    it('generates valid numbers (500 samples)', function () {
        for ($i = 0; $i < 500; $i++) {
            $value = Cep::generate();
            expect($value)->toMatch('/^\d{8}$/')
                ->and(Cep::isValidValue($value))->toBeTrue();
        }
    });

    it('honors the formatted flag', function () {
        for ($i = 0; $i < 50; $i++) {
            $value = Cep::generate(true);
            expect($value)->toMatch('/^\d{5}-\d{3}$/')
                ->and(Cep::isValidValue($value))->toBeTrue();
        }
    });

    it('builds the number from eight random digits', function () {
        $calls = drawCepDigits([7, 8, 0, 0, 0, 1, 2, 3]);

        expect(Cep::generate())->toBe('78000123')
            ->and($calls[0])->toBe(8);
    });

    it('formats the generated number when asked', function () {
        drawCepDigits([7, 8, 0, 0, 0, 1, 2, 3]);

        expect(Cep::generate(true))->toBe('78000-123');
    });
});
