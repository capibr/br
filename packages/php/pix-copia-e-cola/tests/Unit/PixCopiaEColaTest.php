<?php

declare(strict_types=1);

use Capibr\Core\Contracts\DocumentMeta;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Exceptions\ValidationException;
use Capibr\Core\Support\Random;
use Capibr\PixCopiaECola\PixCopiaECola;
use Capibr\PixCopiaECola\PixCopiaEColaInfo;

/** The static and dynamic examples of the Manual de Padrões para Iniciação do Pix. */
const PCC_STATIC = '00020126580014br.gov.bcb.pix0136123e4567-e12b-12d1-a456-4266554400005204000053039865802BR5913Fulano de Tal6008BRASILIA62070503***63041D3D';
const PCC_DYNAMIC = '00020101021226700014br.gov.bcb.pix2548pix.example.com/8b3da2f39a4140d1a91abd93113bd4415204000053039865802BR5913Fulano de Tal6008BRASILIA62070503***630464E4';
const PCC_KEY = '123e4567-e12b-12d1-a456-426655440000';

afterEach(function () {
    Random::useSource(null);
});

describe(PixCopiaECola::class, function () {
    it('validates the examples of the Banco Central manual, CRC included', function () {
        expect(PixCopiaECola::validateValue(PCC_STATIC)->meta)->toEqual(new DocumentMeta(type: 'static', keyType: 'evp'))
            ->and(PixCopiaECola::validateValue(PCC_DYNAMIC)->meta)->toEqual(new DocumentMeta(type: 'dynamic'))
            ->and(PixCopiaECola::isValidValue(PCC_STATIC))->toBeTrue()
            ->and(PixCopiaECola::parseValue(PCC_STATIC))->toBeInstanceOf(PixCopiaEColaInfo::class);
    });

    it('trims what trim() removes and nothing else', function () {
        foreach ([' ', "\t", "\n", "\r", "\0", "\v"] as $c) {
            expect(PixCopiaECola::stripValue($c . $c . PCC_STATIC . $c . $c))->toBe(PCC_STATIC)
                ->and(PixCopiaECola::formatValue($c . PCC_STATIC))->toBe(PCC_STATIC);
        }
        foreach (["\f", "\u{a0}", "\u{2028}", "\u{feff}"] as $c) {
            expect(PixCopiaECola::stripValue($c . PCC_STATIC . $c))->toBe($c . PCC_STATIC . $c)
                ->and(PixCopiaECola::validateValue($c . PCC_STATIC)->reason)->toBe(ReasonCode::InvalidFormat);
        }
    });

    it('rejects text that is not UTF-8', function () {
        expect(PixCopiaECola::validateValue(substr(PCC_STATIC, 0, 40) . "\xff" . substr(PCC_STATIC, 41))->reason)
            ->toBe(ReasonCode::InvalidFormat)
            ->and(PixCopiaECola::isValidValue(substr(PCC_STATIC, 0, 40) . "\xed\xa0\x80" . substr(PCC_STATIC, 41)))->toBeFalse();
    });

    it('counts lengths in characters (code points), not in bytes', function () {
        $name = str_repeat('A', 24) . "\u{1F600}";
        $code = PixCopiaECola::build(key: PCC_KEY, merchantName: $name, merchantCity: 'SÃO PAULO');
        expect($code)->toContain('5925' . $name . '6009SÃO PAULO')
            ->and(PixCopiaECola::parseValue($code)?->merchantName)->toBe($name);
    });

    it('throws a ValidationException with the reason from validateOrFail()', function () {
        (new PixCopiaECola(PCC_STATIC))->validateOrFail();
        try {
            (new PixCopiaECola('pix'))->validateOrFail();
            $this->fail('expected a ValidationException');
        } catch (ValidationException $e) {
            expect($e->document)->toBe('pix-copia-e-cola')
                ->and($e->reason)->toBe(ReasonCode::InvalidFormat);
        }
    });

    it('honours the allow and deny lists; parse() reads the code itself', function () {
        expect((new PixCopiaECola(PCC_STATIC))->denyList([' ' . PCC_STATIC])->validate()->reason)->toBe(ReasonCode::Denied)
            ->and((new PixCopiaECola(PCC_STATIC))->denyList([PCC_STATIC])->parse()?->crc)->toBe('1D3D');
        $allowed = (new PixCopiaECola('pix'))->allowList(['pix']);
        expect($allowed->validate()->valid)->toBeTrue()
            ->and($allowed->validate()->meta)->toBeNull()
            ->and($allowed->parse())->toBeNull();
    });

    it('builds the static example of the manual', function () {
        expect(PixCopiaECola::build(key: PCC_KEY, merchantName: 'Fulano de Tal', merchantCity: 'BRASILIA'))->toBe(PCC_STATIC)
            ->and(PixCopiaECola::build(key: PCC_KEY, merchantName: 'Fulano de Tal', merchantCity: 'BRASILIA', unique: true))
            ->toStartWith('000201010212');
    });

    it('writes the amount with two decimals', function () {
        $amount = fn (int $cents): ?string => PixCopiaECola::parseValue(
            PixCopiaECola::build(key: PCC_KEY, merchantName: 'F', merchantCity: 'B', amountInCents: $cents),
        )?->amount;
        expect($amount(1))->toBe('0.01')
            ->and($amount(10))->toBe('0.10')
            ->and($amount(100))->toBe('1.00')
            ->and($amount(12345))->toBe('123.45')
            ->and($amount(999_999_999_999))->toBe('9999999999.99');
    });

    it('build() rejects an amount that is not positive', function () {
        foreach ([0, -1] as $cents) {
            expect(fn () => PixCopiaECola::build(key: PCC_KEY, merchantName: 'F', merchantCity: 'B', amountInCents: $cents))
                ->toThrow(InvalidArgumentException::class, 'amountInCents must be a positive integer');
        }
        expect(fn () => PixCopiaECola::build(key: PCC_KEY, merchantName: 'F', merchantCity: 'B', amountInCents: 1_000_000_000_000))
            ->toThrow(InvalidArgumentException::class, 'Invalid BR Code: wrong_length');
    });

    it('build() rejects a value of more than 99 characters or none', function () {
        expect(fn () => PixCopiaECola::build(key: str_repeat('k', 100), merchantName: 'F', merchantCity: 'B'))
            ->toThrow(InvalidArgumentException::class, 'Field 01 must have 1 to 99 characters')
            ->and(fn () => PixCopiaECola::build(key: PCC_KEY, merchantName: '', merchantCity: 'B'))
            ->toThrow(InvalidArgumentException::class, 'Field 59 must have 1 to 99 characters')
            ->and(fn () => PixCopiaECola::build(key: str_repeat('k', 99), merchantName: 'F', merchantCity: 'B'))
            ->toThrow(InvalidArgumentException::class, 'Field 26 must have 1 to 99 characters')
            ->and(fn () => PixCopiaECola::build(key: PCC_KEY, merchantName: "\xff", merchantCity: 'B'))
            ->toThrow(InvalidArgumentException::class, 'Field 59 must have 1 to 99 characters');
    });

    it('build() rejects a code that would not validate, naming the reason', function () {
        expect(fn () => PixCopiaECola::build(key: PCC_KEY, merchantName: str_repeat('N', 26), merchantCity: 'B'))
            ->toThrow(InvalidArgumentException::class, 'Invalid BR Code: wrong_length')
            ->and(fn () => PixCopiaECola::build(key: '52998224726', merchantName: 'F', merchantCity: 'B'))
            ->toThrow(InvalidArgumentException::class, 'Invalid BR Code: bad_check_digit')
            ->and(fn () => PixCopiaECola::build(key: PCC_KEY, merchantName: 'F', merchantCity: 'B', txid: 'a-b'))
            ->toThrow(InvalidArgumentException::class, 'Invalid BR Code: invalid_format');
    });

    it('generates valid codes for each key type (50 samples each)', function () {
        foreach (['cpf', 'cnpj', 'email', 'phone', 'evp'] as $type) {
            for ($i = 0; $i < 50; $i++) {
                $info = PixCopiaECola::parseValue(PixCopiaECola::generate($type));
                expect($info?->keyType)->toBe($type)
                    ->and($info?->txid)->toMatch('/^CAPIBR\d{10}$/');
            }
        }
        expect(PixCopiaECola::parseValue(PixCopiaECola::generate())?->keyType)->toBe('evp');
    });

    it('draws the amount and the txid from their ranges', function () {
        Random::useSource(fn (int $min, int $max): int => $min);
        expect(PixCopiaECola::generate())->toBe('00020126580014br.gov.bcb.pix013600000000-0000-4000-8000-00000000000052040000530398654040.015802BR5913FULANO DE TAL6008BRASILIA62200516CAPIBR0000000000630423FA');
        Random::useSource(fn (int $min, int $max): int => $max);
        expect(PixCopiaECola::generate('email'))->toBe('00020126450014br.gov.bcb.pix0123pix99999999@example.com520400005303986540810000.005802BR5913FULANO DE TAL6008BRASILIA62200516CAPIBR99999999996304143A');
    });

    it('throws for an unknown key type', function () {
        PixCopiaECola::generate('iban');
    })->throws(InvalidArgumentException::class, 'Unknown PIX key type: iban');
});
