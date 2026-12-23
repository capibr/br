<?php

declare(strict_types=1);

use Capibr\Boleto\Boleto;
use Capibr\Boleto\BoletoInfo;
use Capibr\Core\Contracts\DocumentMeta;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Exceptions\ValidationException;
use Capibr\Core\Support\Random;

/** Exemplo resolvido do Santander (Cash Management, Código de Barras, Cobrança, v36). */
const BOLETO_SANTANDER_LINE = '03399028270335666124357800201014820460000027371';
const BOLETO_SANTANDER_BARCODE = '03398204600000273719028203356661245780020101';
/** Exemplo resolvido do Bradesco (Manual 4008.524.0121, v17). */
const BOLETO_BRADESCO_LINE = '23790.03102 40031.772003 28009.527905 7 10010000000000';

afterEach(function () {
    Random::useSource(null);
});

describe(Boleto::class, function () {
    it('validates the banks worked examples, as a line and as a barcode', function () {
        expect(Boleto::isValidValue(BOLETO_SANTANDER_LINE))->toBeTrue()
            ->and(Boleto::isValidValue(BOLETO_SANTANDER_BARCODE))->toBeTrue()
            ->and(Boleto::isValidValue(BOLETO_BRADESCO_LINE))->toBeTrue();
    });

    it('accepts only 44, 47 and 48 digits', function () {
        foreach ([0, 1, 43, 45, 46, 49, 50] as $length) {
            expect((new Boleto(str_repeat('1', $length)))->validate()->reason)->toBe(ReasonCode::WrongLength);
        }
    });

    it('keeps the digits only, so that separators and text are ignored', function () {
        expect(Boleto::stripValue('linha: ' . BOLETO_SANTANDER_LINE . '!'))->toBe(BOLETO_SANTANDER_LINE)
            ->and(Boleto::isValidValue('linha: ' . BOLETO_SANTANDER_LINE . '!'))->toBeTrue();
    });

    it('reports the family in meta->type', function () {
        expect(Boleto::validateValue(BOLETO_SANTANDER_LINE)->meta)->toEqual(new DocumentMeta(type: 'bancario'))
            ->and(Boleto::validateValue(BOLETO_SANTANDER_BARCODE)->meta?->type)->toBe('bancario')
            ->and(Boleto::validateValue(Boleto::generate('arrecadacao'))->meta?->type)->toBe('arrecadacao');
    });

    it('throws a ValidationException with the reason from validateOrFail()', function () {
        (new Boleto(BOLETO_SANTANDER_LINE))->validateOrFail();
        try {
            (new Boleto('123'))->validateOrFail();
            $this->fail('expected a ValidationException');
        } catch (ValidationException $e) {
            expect($e->document)->toBe('boleto')
                ->and($e->reason)->toBe(ReasonCode::WrongLength)
                ->and($e->normalized)->toBe('123');
        }
    });

    it('honours the allow and deny lists, comparing digits only', function () {
        $formatted = Boleto::formatValue(BOLETO_SANTANDER_LINE);
        expect((new Boleto(BOLETO_SANTANDER_LINE))->denyList([$formatted])->validate()->reason)->toBe(ReasonCode::Denied);
        $allowed = (new Boleto('123'))->allowList(['1.2.3'])->validate();
        expect($allowed->valid)->toBeTrue()
            ->and($allowed->normalized)->toBe('123')
            ->and($allowed->meta)->toBeNull();
    });

    it('parse() reads the number itself, without the lists', function () {
        $denied = (new Boleto(BOLETO_SANTANDER_LINE))->denyList([BOLETO_SANTANDER_LINE]);
        expect($denied->isValid())->toBeFalse()
            ->and($denied->parse()?->barcode)->toBe(BOLETO_SANTANDER_BARCODE)
            ->and((new Boleto('123'))->allowList(['123'])->parse())->toBeNull()
            ->and(Boleto::parseValue(BOLETO_SANTANDER_LINE))->toBeInstanceOf(BoletoInfo::class);
    });

    it('converts between the barcode and the typeable line', function () {
        expect(Boleto::toBarcodeValue(BOLETO_SANTANDER_LINE))->toBe(BOLETO_SANTANDER_BARCODE)
            ->and(Boleto::toLinhaDigitavelValue(BOLETO_SANTANDER_BARCODE))->toBe(BOLETO_SANTANDER_LINE)
            ->and(Boleto::toLinhaDigitavelValue(BOLETO_SANTANDER_LINE))->toBe(BOLETO_SANTANDER_LINE)
            ->and(Boleto::toBarcodeValue('1'))->toBeNull()
            ->and(Boleto::toLinhaDigitavelValue('1'))->toBeNull();
    });

    it('masks typeable lines of 47 and 48 digits and nothing else', function () {
        expect(Boleto::formatValue(str_repeat('1', 47)))->toBe('11111.11111 11111.111111 11111.111111 1 11111111111111')
            ->and(Boleto::formatValue(str_repeat('1', 48)))->toBe('11111111111-1 11111111111-1 11111111111-1 11111111111-1')
            ->and(Boleto::formatValue(str_repeat('1', 44)))->toBe(str_repeat('1', 44))
            ->and(Boleto::formatValue(str_repeat('1', 46)))->toBe(str_repeat('1', 46));
    });

    it('generates valid boletos of both families (200 samples each)', function () {
        for ($i = 0; $i < 200; $i++) {
            $bancario = Boleto::generate();
            $arrecadacao = Boleto::generate('arrecadacao');
            $factor = Boleto::parseValue($bancario)?->dueFactor;
            expect(Boleto::parseValue($bancario)?->type)->toBe('bancario')
                ->and($bancario[0])->not->toBe('8')
                ->and(Boleto::parseValue($arrecadacao)?->type)->toBe('arrecadacao')
                ->and($factor)->toBeGreaterThanOrEqual(1000)
                ->and($factor)->toBeLessThanOrEqual(9999);
        }
    });

    it('draws every part of the generated boleto from its range', function () {
        Random::useSource(fn (int $min, int $max): int => $min);
        expect(Boleto::generate())->toBe('00090000010000000000000000000000110000000000000')
            ->and(Boleto::generate('arrecadacao'))->toBe('816900000000000000000000000000000000000000000000');
        Random::useSource(fn (int $min, int $max): int => $max);
        expect(Boleto::generate())->toBe('99999999999999999999099999999990799999999999999')
            ->and(Boleto::generate('arrecadacao'))->toBe('899099999994999999999997999999999997999999999997')
            ->and(Boleto::generate('bancario', true))->toBe('99999.99999 99999.999990 99999.999990 7 99999999999999');
    });

    it('throws an InvalidArgumentException for an unknown type', function () {
        Boleto::generate('cobranca');
    })->throws(InvalidArgumentException::class, 'Unknown boleto type: cobranca');
});
