<?php

declare(strict_types=1);

use Capibr\PaymentCard\Cartao;
use Capibr\Core\Support\Random;

/**
 * Faz Random::randomInt() devolver $numbers em ordem e depois voltar a random_int().
 * Devolve um contador de quantos números foram sorteados.
 *
 * @param list<int> $numbers
 * @return ArrayObject<int, int>
 */
function cartaoDraws(array $numbers): ArrayObject
{
    $calls = new ArrayObject([0]);
    Random::useSource(function (int $min, int $max) use ($numbers, $calls): int {
        $i = $calls[0];
        $calls[0] = $i + 1;

        return $numbers[$i] ?? random_int($min, $max);
    });

    return $calls;
}

afterEach(function () {
    Random::useSource(null);
});

describe('Cartao::generate()', function () {
    foreach (['visa', 'mastercard', 'amex', 'elo', 'hipercard'] as $brand) {
        it("generates {$brand} numbers detected as {$brand} (50 samples)", function () use ($brand) {
            for ($i = 0; $i < 50; $i++) {
                $result = Cartao::validateValue(Cartao::generate($brand));
                expect($result->valid)->toBeTrue()
                    ->and($result->meta?->brand)->toBe($brand);
            }
        });
    }

    it('generates Visa by default, unmasked', function () {
        $value = Cartao::generate();
        expect($value)->toMatch('/^4[789]\d{14}$/')
            ->and(Cartao::validateValue($value)->meta?->brand)->toBe('visa');
    });

    it('uses every BIN prefix of the brand, at the brand length', function () {
        $expected = [
            'visa' => [['47', '48', '49'], 16],
            'mastercard' => [['51', '52', '53', '54'], 16],
            'amex' => [['34', '37'], 15],
            'elo' => [['504175', '627780', '636368'], 16],
            'hipercard' => [['606282', '637095'], 16],
        ];

        foreach ($expected as $brand => [$prefixes, $length]) {
            $seen = [];
            for ($i = 0; $i < 300; $i++) {
                $value = Cartao::generate($brand);
                expect(strlen($value))->toBe($length);
                $match = $value;
                foreach ($prefixes as $prefix) {
                    if (str_starts_with($value, $prefix)) {
                        $match = $prefix;
                    }
                }
                $seen[$match] = true;
            }
            $keys = array_map('strval', array_keys($seen));
            sort($keys);
            expect($keys)->toBe($prefixes);
        }
    });

    it('computes the check digit for every possible remainder', function () {
        $digits = [];
        for ($i = 0; $i < 400; $i++) {
            $digits[substr(Cartao::generate(), -1)] = true;
        }
        expect(count($digits))->toBe(10);
    });

    it('builds the number from the random draws', function () {
        // Índice de prefixo 1 da visa ('48'), depois 13 dígitos e por fim o dígito verificador.
        $calls = cartaoDraws([1, 1, 2, 3, 4, 5, 6, 7, 8, 9, 0, 1, 2, 3]);
        expect(Cartao::generate())->toBe(cartaoLuhn('481234567890123'))
            ->and($calls[0])->toBe(14);

        cartaoDraws([1, 1, 2, 3, 4, 5, 6, 7, 8, 9, 0, 1, 2]);
        expect(Cartao::generate('amex', true))->toBe(Cartao::formatValue(cartaoLuhn('37123456789012')));
    });

    it('reaches the last prefix of a brand', function () {
        Random::useSource(fn (int $min, int $max): int => $min === 0 && $max === 1 ? 1 : 0);
        expect(Cartao::generate('hipercard'))->toBe(cartaoLuhn('637095000000000'));
    });

    it('honors the formatted flag', function () {
        expect(Cartao::generate('visa', true))->toMatch('/^\d{4} \d{4} \d{4} \d{4}$/')
            ->and(Cartao::generate('amex', true))->toMatch('/^3[47]\d{2} \d{6} \d{5}$/')
            ->and(Cartao::generate('visa', false))->toMatch('/^\d{16}$/');
    });

    it('throws an InvalidArgumentException for an unknown brand', function () {
        expect(fn () => Cartao::generate('discover'))
            ->toThrow(InvalidArgumentException::class, 'Unknown card brand: discover');
    });
});
