<?php

declare(strict_types=1);

use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Exceptions\ValidationException;
use Capibr\Core\Support\Random;
use Capibr\Ddd\Ddd;
use Capibr\Telefone\ShortCodes;
use Capibr\Telefone\Telefone;

/**
 * Makes Random::randomInt() return $numbers in order, then fall back to random_int().
 *
 * @param list<int> $numbers
 */
function telefoneDraw(array $numbers): void
{
    $calls = new ArrayObject();
    Random::useSource(function (int $min, int $max) use ($numbers, $calls): int {
        $i = count($calls);
        $calls->append([$min, $max]);

        return $numbers[$i] ?? random_int($min, $max);
    });
}

afterEach(function () {
    Random::useSource(null);
});

describe('Telefone::generate()', function () {
    it('generates valid numbers of every kind (300 samples each)', function () {
        foreach (Telefone::TYPES as $type) {
            for ($i = 0; $i < 300; $i++) {
                $value = Telefone::generate($type);
                expect(Telefone::infoValue($value)?->type)->toBe($type);
            }
        }
    });

    it('uses mobile by default and the ranges in use: 9 for mobile, 2 to 5 for landline', function () {
        for ($i = 0; $i < 300; $i++) {
            expect(Telefone::generate())->toMatch('/^[1-9]{2}9\d{8}$/')
                ->and(Telefone::generate('landline'))->toMatch('/^[1-9]{2}[2-5]\d{7}$/')
                ->and(Telefone::generate('satellite'))->toMatch('/^[1-9]{2}700\d{6}$/');
        }
    });

    it('keeps the area code it is given, in any accepted form', function () {
        expect(Telefone::generate('mobile', '61'))->toMatch('/^619\d{8}$/')
            ->and(Telefone::generate('landline', 21))->toMatch('/^21[2-5]\d{7}$/')
            ->and(Telefone::generate('mobile', '(011)'))->toMatch('/^119\d{8}$/');
    });

    it('draws the area code among the 67 in force when none is given', function () {
        $count = count(Ddd::all());
        telefoneDraw([0]);
        expect(substr(Telefone::generate('mobile'), 0, 2))->toBe('11');
        telefoneDraw([$count - 1]);
        expect(substr(Telefone::generate('mobile'), 0, 2))->toBe('99');
        telefoneDraw([4]);
        expect(substr(Telefone::generate('landline', '11'), 2, 1))->toBe('4');
    });

    it('draws among the codes and series of the kind asked for', function () {
        telefoneDraw([1]);
        expect(substr(Telefone::generate('shared_cost'), 0, 4))->toBe('0303');
        telefoneDraw([0]);
        expect(substr(Telefone::generate('shared_cost'), 0, 4))->toBe('0300');
        telefoneDraw([0]);
        expect(Telefone::generate('emergency'))->toBe('100');
        telefoneDraw([count(ShortCodes::EMERGENCY) - 1]);
        expect(Telefone::generate('emergency'))->toBe('911');
        telefoneDraw([count(ShortCodes::PUBLIC_UTILITY) - 1]);
        expect(Telefone::generate('public_utility'))->toBe(ShortCodes::PUBLIC_UTILITY[count(ShortCodes::PUBLIC_UTILITY) - 1]);
    });

    it('asks for numbers in the right ranges', function () {
        $calls = new ArrayObject();
        Random::useSource(function (int $min, int $max) use ($calls): int {
            $calls->append([$min, $max]);

            return $min;
        });
        expect(Telefone::generate('landline'))->toBe('1120000000')
            ->and($calls->getArrayCopy())->toBe(array_merge([[0, 66], [2, 5]], array_fill(0, 7, [0, 9])));
        $calls->exchangeArray([]);
        expect(Telefone::generate('emergency'))->toBe('100')
            ->and($calls->getArrayCopy())->toBe([[0, count(ShortCodes::EMERGENCY) - 1]]);
        $calls->exchangeArray([]);
        expect(Telefone::generate('public_utility'))->toBe('102')
            ->and($calls->getArrayCopy())->toBe([[0, count(ShortCodes::PUBLIC_UTILITY) - 1]]);
        $calls->exchangeArray([]);
        expect(Telefone::generate('shared_cost'))->toBe('03000000000')
            ->and($calls->getArrayCopy())->toBe(array_merge([[0, 1]], array_fill(0, 7, [0, 9])));
        $calls->exchangeArray([]);
        expect(Telefone::generate())->toBe('11900000000')
            ->and($calls->getArrayCopy())->toBe(array_merge([[0, 66]], array_fill(0, 8, [0, 9])));
        $calls->exchangeArray([]);
        expect(Telefone::generate('satellite', '61'))->toBe('61700000000')
            ->and($calls->getArrayCopy())->toBe(array_fill(0, 6, [0, 9]));
    });

    it('ignores the area code for numbers without one', function () {
        expect(Telefone::generate('toll_free', '20'))->toMatch('/^0800\d{7}$/')
            ->and(Telefone::generate('emergency', '20'))->toMatch('/^\d{3}$/');
    });

    it('formats when asked', function () {
        expect(Telefone::generate('mobile', '11', true))->toMatch('/^\(11\) 9\d{4}-\d{4}$/')
            ->and(Telefone::generate('landline', '11', true))->toMatch('/^\(11\) [2-5]\d{3}-\d{4}$/')
            ->and(Telefone::generate('toll_free', null, true))->toMatch('/^0800 \d{3} \d{4}$/')
            ->and(Telefone::generate('mobile', '11', false))->toMatch('/^119\d{8}$/');
    });

    it('throws for an area code that is not in force', function () {
        try {
            Telefone::generate('mobile', '20');
            $this->fail('no exception');
        } catch (ValidationException $e) {
            expect($e->document)->toBe('telefone')
                ->and($e->reason)->toBe(ReasonCode::UnknownUf)
                ->and($e->normalized)->toBe('20');
        }
        expect(fn () => Telefone::generate('landline', 52))->toThrow(ValidationException::class);
    });

    it('throws for an unknown kind', function () {
        expect(fn () => Telefone::generate('fax'))->toThrow(InvalidArgumentException::class, 'telefone: unknown type "fax"');
    });
});
