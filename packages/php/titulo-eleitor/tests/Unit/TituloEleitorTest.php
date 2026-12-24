<?php

declare(strict_types=1);

use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Exceptions\ValidationException;
use Capibr\TituloEleitor\TituloEleitor;

describe(TituloEleitor::class, function () {

    it('validates Voter Title (masked and unmasked) as true', function () {
        expect((new TituloEleitor('123456781295'))->isValid())->toBeTrue();
        expect((new TituloEleitor('314159261260'))->isValid())->toBeTrue();

        expect((new TituloEleitor('  1234 5678 12-95 '))->isValid())->toBeTrue();
        expect((new TituloEleitor('3141.5926.12-60'))->isValid())->toBeTrue();
    });

    it('rejects wrong check digits (DV mismatch)', function () {
        expect((new TituloEleitor('123456781294'))->isValid())->toBeFalse();
        expect((new TituloEleitor('314159261261'))->isValid())->toBeFalse();
    });

    it('rejects wrong length and repeated sequences', function () {
        expect((new TituloEleitor('12345678129'))->isValid())->toBeFalse();
        expect((new TituloEleitor('1234567812950'))->isValid())->toBeFalse();
        expect((new TituloEleitor('000000000000'))->isValid())->toBeFalse();
        expect((new TituloEleitor('111111111111'))->isValid())->toBeFalse();
    });

    it('allowList short-circuits to valid and denyList to invalid', function () {
        $rawInvalid = '123456781294';
        $w = (new TituloEleitor($rawInvalid))->allowList([$rawInvalid]);
        expect($w->validateOrFail())->toBeNull();

        $rawValid = '123456781295';
        $b = (new TituloEleitor($rawValid))->denyList([$rawValid]);
        expect($b->isValid())->toBeFalse();
        expect(fn () => $b->validateOrFail())->toThrow(ValidationException::class, 'titulo-eleitor: denied');
    });

    it('hits the dv==10 -> 0 edge in dv1 and dv2', function () {
        expect((new TituloEleitor('000000060400'))->isValid())->toBeTrue();
    });

    it('validates voter titles from diverse UF codes to kill weight mutations', function () {
        foreach (['100000000124', '100000001520', '100000002720', '100000001422', '100000002526'] as $tituloEleitor) {
            expect((new TituloEleitor($tituloEleitor))->isValid())->toBeTrue();
        }
    });

    it('accepts every state code from 01 (SP) to 28 (Exterior)', function () {
        expect((new TituloEleitor('100000000124'))->validate()->valid)->toBeTrue(); // 01
        expect((new TituloEleitor('100000000221'))->validate()->valid)->toBeTrue(); // 02
        expect((new TituloEleitor('100000002828'))->validate()->valid)->toBeTrue(); // 28
        expect((new TituloEleitor('999999992801'))->validate()->valid)->toBeTrue(); // 28
    });

    it('rejects a state code outside 01-28 with unknown_uf', function () {
        // Dígitos verificadores certos, código de UF 00, 29, 30, 35, 50, 90 ou 99.
        foreach (['123456780094', '000000009903', '123456782992', '123456783093', '100000003522', '100000005029', '123456789091', '123456789997'] as $tituloEleitor) {
            expect((new TituloEleitor($tituloEleitor))->validate()->reason)->toBe(ReasonCode::UnknownUf);
        }
    });

    it('reports bad_check_digit before unknown_uf', function () {
        expect((new TituloEleitor('123456780095'))->validate()->reason)->toBe(ReasonCode::BadCheckDigit);
        expect((new TituloEleitor('123456789998'))->validate()->reason)->toBe(ReasonCode::BadCheckDigit);
    });

    it('validates titles whose every digit carries weight', function () {
        foreach (['876543212828', '010203040540', '999999992801', '000000000108'] as $tituloEleitor) {
            expect((new TituloEleitor($tituloEleitor))->isValid())->toBeTrue();
        }
    });

    it('rejects voter title with correct dv1 but wrong dv2', function () {
        expect((new TituloEleitor('123456781290'))->isValid())->toBeFalse();
    });

    it('rejects voter title with wrong dv1 but correct dv2', function () {
        expect((new TituloEleitor('100000000037'))->isValid())->toBeFalse();
    });

    it('rejects voter title with valid digits but extra length', function () {
        expect((new TituloEleitor('1000000000270'))->isValid())->toBeFalse();
    });

    it('reports the reason of each rejection', function () {
        expect((new TituloEleitor('123456781294'))->validate()->reason)->toBe(ReasonCode::BadCheckDigit);
        expect((new TituloEleitor('123456781395'))->validate()->reason)->toBe(ReasonCode::BadCheckDigit);
        expect((new TituloEleitor('12345678129'))->validate()->reason)->toBe(ReasonCode::WrongLength);
        expect((new TituloEleitor('1234567812950'))->validate()->reason)->toBe(ReasonCode::WrongLength);
        expect((new TituloEleitor(''))->validate()->reason)->toBe(ReasonCode::WrongLength);
        expect((new TituloEleitor('   '))->validate()->reason)->toBe(ReasonCode::WrongLength);
    });

    it('rejects every all-same-digit sequence with known_invalid', function () {
        for ($d = 0; $d <= 9; $d++) {
            expect((new TituloEleitor(str_repeat((string) $d, 12)))->validate()->reason)->toBe(ReasonCode::KnownInvalid);
        }
    });

    it('returns a rich result with no metadata', function () {
        $result = (new TituloEleitor('1234 5678 1295'))->validate();

        expect($result->valid)->toBeTrue()
            ->and($result->reason)->toBeNull()
            ->and($result->normalized)->toBe('123456781295')
            ->and($result->meta)->toBeNull();
    });

    it('allow-listed values are valid and carry no metadata', function () {
        $result = (new TituloEleitor('123'))->allowList(['123'])->validate();
        expect($result->valid)->toBeTrue()
            ->and($result->meta)->toBeNull();
    });

    it('allowList()/denyList() match regardless of formatting (both sides sanitized)', function () {
        expect((new TituloEleitor('123456781294'))->allowList(['1234 5678 1294'])->isValid())->toBeTrue();
        expect((new TituloEleitor('1234 5678 1295'))->denyList(['123456781295'])->validate()->reason)->toBe(ReasonCode::Denied);
    });

    it('validateOrFail() returns void when valid', function () {
        expect((new TituloEleitor('123456781295'))->validateOrFail())->toBeNull();
    });

    it('validateOrFail() throws ValidationException carrying structured context', function () {
        try {
            (new TituloEleitor('1234 5678 1294'))->validateOrFail();
            $this->fail('expected ValidationException');
        } catch (ValidationException $e) {
            expect($e->document)->toBe('titulo-eleitor');
            expect($e->reason)->toBe(ReasonCode::BadCheckDigit);
            expect($e->normalized)->toBe('123456781294');
            expect($e->getMessage())->toBe('titulo-eleitor: bad_check_digit');
        }
    });

    it('raw() returns the input as given', function () {
        expect((new TituloEleitor('1234 5678 1295'))->raw())->toBe('1234 5678 1295');
    });

    it('strip() returns the canonical unformatted value', function () {
        expect((new TituloEleitor('1234 5678 1295'))->strip())->toBe('123456781295');
        expect((new TituloEleitor('123456781295'))->strip())->toBe('123456781295');
    });

    it('format() has no mask: it returns the digits alone', function () {
        expect((new TituloEleitor('1234 5678 1295'))->format())->toBe('123456781295');
        expect((new TituloEleitor('123456781295'))->format())->toBe('123456781295');
        expect((new TituloEleitor('12.3'))->format())->toBe('123');
    });

    it('answers a 1 MB input in linear time, without backtracking', function () {
        // Protege contra uma expressão regular com backtracking: a execução levaria minutos
        // ou terminaria num erro de limite de backtracking do PCRE.
        $mb = 1024 * 1024;
        foreach ([str_repeat('1', $mb), str_repeat('a', $mb), str_repeat('1 ', $mb / 2), str_repeat("\xff", $mb)] as $value) {
            $tituloEleitor = (new TituloEleitor($value))->denyList(['0'])->allowList(['1']);
            $result = $tituloEleitor->validate();
            $digits = preg_replace('/\D/', '', $value);
            expect($result->reason)->toBe(ReasonCode::WrongLength)
                ->and($result->normalized)->toBe($digits)
                ->and($tituloEleitor->format())->toBe($digits);
        }
    });
});

describe('TituloEleitor static shortcuts', function () {
    it('validateValue()', function () {
        $result = TituloEleitor::validateValue('1234 5678 1295');
        expect($result->valid)->toBeTrue()
            ->and($result->normalized)->toBe('123456781295')
            ->and($result->meta)->toBeNull()
            ->and(TituloEleitor::validateValue('1111 1111 1111')->reason)->toBe(ReasonCode::KnownInvalid);
    });

    it('isValidValue()', function () {
        expect(TituloEleitor::isValidValue('1234 5678 1295'))->toBeTrue()
            ->and(TituloEleitor::isValidValue('1234 5678 1294'))->toBeFalse();
    });

    it('formatValue()', function () {
        expect(TituloEleitor::formatValue('1234 5678 1295'))->toBe('123456781295')
            ->and(TituloEleitor::formatValue('123'))->toBe('123');
    });

    it('stripValue()', function () {
        expect(TituloEleitor::stripValue('1234 5678 1295'))->toBe('123456781295');
    });
});
