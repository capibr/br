<?php

declare(strict_types=1);

use Capibr\Cep\Cep;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Exceptions\ValidationException;

describe(Cep::class, function () {

    it('accepts CEP masked and unmasked', function () {
        expect((new Cep('78000-000'))->isValid())->toBeTrue();
        expect((new Cep('01310923'))->isValid())->toBeTrue();
    });

    it('rejects wrong length or empty', function () {
        expect((new Cep('78000-00'))->isValid())->toBeFalse();  // 7
        expect((new Cep('013109230'))->isValid())->toBeFalse(); // 9
        expect((new Cep(''))->isValid())->toBeFalse();
    });

    it('ignores non-digits before validating', function () {
        $a = new Cep('  78000-000 ');
        $b = new Cep('78000000');
        expect($a->isValid())->toBeTrue();
        expect($b->isValid())->toBeTrue();
        expect((new Cep('78.000-000'))->isValid())->toBeTrue();
        expect((new Cep('CEP 78000-000'))->isValid())->toBeTrue();
    });

    it('checks the format only: any 8 digits pass, with no range check', function () {
        expect((new Cep('00000-000'))->isValid())->toBeTrue()
            ->and((new Cep('99999-999'))->isValid())->toBeTrue();
    });

    it('supports allow-list and deny-list short-circuits', function () {
        $w = (new Cep('00000-000'))->allowList(['00000-000']);
        expect($w->isValid())->toBeTrue()
            ->and($w->validateOrFail())->toBeNull();

        $b = (new Cep('78000-000'))->denyList(['78000-000']);
        expect($b->isValid())->toBeFalse();
        expect(fn () => $b->validateOrFail())->toThrow(ValidationException::class);
    });

    it('allow-list overrides a wrong length, and both lists ignore the mask', function () {
        expect((new Cep('123'))->allowList(['123'])->isValid())->toBeTrue()
            ->and((new Cep('78000-000'))->denyList(['78000000'])->validate()->reason)->toBe(ReasonCode::Denied)
            ->and((new Cep('7800000'))->allowList(['78.000-00'])->isValid())->toBeTrue();
    });

    it('allow-listed values are valid but carry no metadata (meta is null)', function () {
        $result = (new Cep('123'))->allowList(['123'])->validate();
        expect($result->valid)->toBeTrue()
            ->and($result->meta)->toBeNull();
    });

    it('reports wrong_length and prefixes the reason with the document name', function () {
        expect((new Cep('78000-00'))->validate()->reason)->toBe(ReasonCode::WrongLength);
        expect(fn () => (new Cep('78000-00'))->validateOrFail())
            ->toThrow(ValidationException::class, 'cep: wrong_length');
    });

    it('validate() returns a rich result with no metadata', function () {
        $result = (new Cep('78000-000'))->validate();
        expect($result->valid)->toBeTrue()
            ->and($result->reason)->toBeNull()
            ->and($result->normalized)->toBe('78000000')
            ->and($result->meta)->toBeNull();
    });

    it('validateOrFail() throws ValidationException carrying structured context', function () {
        try {
            (new Cep('78000-00'))->validateOrFail();
            $this->fail('expected ValidationException');
        } catch (ValidationException $e) {
            expect($e->document)->toBe('cep');
            expect($e->reason)->toBe(ReasonCode::WrongLength);
            expect($e->normalized)->toBe('7800000');
            expect($e->getMessage())->toBe('cep: wrong_length');
        }
    });

    it('validateOrFail() returns void when valid', function () {
        expect((new Cep('78000-000'))->validateOrFail())->toBeNull();
    });

    it('raw() returns the input as given', function () {
        expect((new Cep(' 78000-000 '))->raw())->toBe(' 78000-000 ');
    });

    it('strip() returns the canonical unformatted value', function () {
        expect((new Cep('78000-000'))->strip())->toBe('78000000');
        expect((new Cep('78000000'))->strip())->toBe('78000000');
    });

    it('format() applies the 00000-000 mask and leaves ill-fitting values untouched', function () {
        expect((new Cep('78000000'))->format())->toBe('78000-000');
        expect((new Cep('78.000-000'))->format())->toBe('78000-000');
        expect((new Cep('7800-0000'))->format())->toBe('78000-000');
        expect((new Cep('7800000'))->format())->toBe('7800000');
        expect((new Cep('780000000'))->format())->toBe('780000000');
        expect((new Cep(''))->format())->toBe('');
    });

    it('answers a 1 MB input in linear time, without backtracking', function () {
        // Protege contra uma expressão regular com backtracking: a execução levaria minutos
        // ou terminaria num erro de limite de backtracking do PCRE.
        $mb = 1024 * 1024;
        foreach ([str_repeat('1', $mb), str_repeat('a', $mb), str_repeat('1.', $mb / 2), str_repeat("\xff", $mb)] as $value) {
            $cep = (new Cep($value))->denyList(['0'])->allowList(['1']);
            $result = $cep->validate();
            $digits = preg_replace('/\D/', '', $value);
            expect($result->reason)->toBe(ReasonCode::WrongLength)
                ->and($result->normalized)->toBe($digits)
                ->and($cep->format())->toBe($digits);
        }
    });
});

describe('Cep static shortcuts', function () {
    it('validateValue()', function () {
        $result = Cep::validateValue('78000-000');
        expect($result->valid)->toBeTrue()
            ->and($result->normalized)->toBe('78000000')
            ->and($result->meta)->toBeNull()
            ->and(Cep::validateValue('78000-00')->reason)->toBe(ReasonCode::WrongLength);
    });

    it('isValidValue()', function () {
        expect(Cep::isValidValue('78000-000'))->toBeTrue()
            ->and(Cep::isValidValue('78000-00'))->toBeFalse();
    });

    it('formatValue()', function () {
        expect(Cep::formatValue('78000000'))->toBe('78000-000')
            ->and(Cep::formatValue('780'))->toBe('780');
    });

    it('stripValue()', function () {
        expect(Cep::stripValue('78000-000'))->toBe('78000000');
    });
});
