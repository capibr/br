<?php

declare(strict_types=1);

use Capibr\Core\Support\Random;
use Capibr\TituloEleitor\TituloEleitor;

/**
 * Faz Random::randomInt() devolver $numbers em ordem e depois voltar a random_int().
 * Devolve a lista dos intervalos [min, max] pedidos.
 *
 * @param list<int> $numbers
 * @return ArrayObject<int, array{int, int}>
 */
function tituloEleitorDraw(array $numbers): ArrayObject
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

afterEach(function () {
    Random::useSource(null);
});

describe('TituloEleitor::generate()', function () {
    it('generates valid numbers (500 samples)', function () {
        for ($i = 0; $i < 500; $i++) {
            $value = TituloEleitor::generate();
            $uf = intval(substr($value, 8, 2));
            expect($value)->toMatch('/^\d{12}$/')
                ->and(TituloEleitor::isValidValue($value))->toBeTrue()
                ->and($uf)->toBeGreaterThanOrEqual(1)
                ->and($uf)->toBeLessThanOrEqual(28);
        }
    });

    it('draws the sequential number from 1-99999999 and the state code from 1-28', function () {
        $calls = tituloEleitorDraw([12345678, 12]);

        TituloEleitor::generate();
        expect($calls->getArrayCopy())->toBe([[1, 99999999], [1, 28]]);
    });

    it('builds the check digits from the sequential number and the state code', function () {
        tituloEleitorDraw([12345678, 12]);
        expect(TituloEleitor::generate())->toBe('123456781295');

        tituloEleitorDraw([31415926, 12]);
        expect(TituloEleitor::generate())->toBe('314159261260');
    });

    it('pads a short sequential number and state code with zeros', function () {
        tituloEleitorDraw([6, 4]);
        expect(TituloEleitor::generate())->toBe('000000060400');

        tituloEleitorDraw([1, 1]);
        expect(TituloEleitor::generate())->toBe('000000010191');
    });

    it('reaches both ends of the ranges', function () {
        tituloEleitorDraw([99999999, 28]);

        expect(TituloEleitor::generate())->toBe('999999992801');
    });

    it('returns the same digits when asked for the formatted form (there is no mask)', function () {
        tituloEleitorDraw([12345678, 12]);

        expect(TituloEleitor::generate(true))->toBe('123456781295');
    });
});
