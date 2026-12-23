<?php

declare(strict_types=1);

use Capibr\Cnpj\Cnpj;
use Capibr\Core\Contracts\DocumentMeta;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Exceptions\ValidationException;

describe(Cnpj::class, function () {

    it('validates numeric CNPJ (masked and unmasked) as valid', function () {
        expect((new Cnpj('84.773.274/0001-03'))->isValid())->toBeTrue()
            ->and((new Cnpj('31.605.328/0001-65'))->isValid())->toBeTrue()
            ->and((new Cnpj('52838678000141'))->isValid())->toBeTrue()
            ->and((new Cnpj('40.670.922/0001-20'))->isValid())->toBeTrue();
    });

    it('validates alphanumeric CNPJ as valid', function () {
        expect((new Cnpj('A0000000000032'))->isValid())->toBeTrue()
            ->and((new Cnpj('a0.000.000/0000-32'))->isValid())->toBeTrue()
            ->and((new Cnpj('12.ABC.345/01DE-35'))->isValid())->toBeTrue()
            ->and((new Cnpj('ABCDEFGHIJKL80'))->isValid())->toBeTrue();
    });

    it('rejects CNPJ with wrong check digits (numeric and alphanumeric)', function () {
        expect((new Cnpj('46.543.423/0001-22'))->validate()->reason)->toBe(ReasonCode::BadCheckDigit)
            ->and((new Cnpj('09387424300012'))->validate()->reason)->toBe(ReasonCode::BadCheckDigit)
            ->and((new Cnpj('A0000000000033'))->validate()->reason)->toBe(ReasonCode::BadCheckDigit);
    });

    it('rejects CNPJ with wrong length', function () {
        expect((new Cnpj('9999999999999'))->validate()->reason)->toBe(ReasonCode::WrongLength)
            ->and((new Cnpj('123456789012345'))->validate()->reason)->toBe(ReasonCode::WrongLength)
            ->and((new Cnpj(''))->validate()->reason)->toBe(ReasonCode::WrongLength)
            ->and((new Cnpj('847732740001030'))->validate()->reason)->toBe(ReasonCode::WrongLength);
    });

    it('rejects numeric CNPJ made of repeated digits', function () {
        expect((new Cnpj('00000000000000'))->isValid())->toBeFalse()
            ->and((new Cnpj('11111111111111'))->isValid())->toBeFalse()
            ->and((new Cnpj('22.222.222/2222-22'))->isValid())->toBeFalse();
    });

    it('rejects every all-same-digit sequence with known_invalid', function () {
        for ($d = 0; $d <= 9; $d++) {
            expect((new Cnpj(str_repeat((string) $d, 14)))->validate()->reason)->toBe(ReasonCode::KnownInvalid);
        }
    });

    it('keeps a value where only some digits repeat', function () {
        expect((new Cnpj('00000000000191'))->validate()->reason)->toBeNull()
            ->and((new Cnpj('11111111111112'))->validate()->reason)->toBe(ReasonCode::BadCheckDigit);
    });

    it('rejects letters in DV positions (must be digits)', function () {
        expect((new Cnpj('A00000000000AA'))->validate()->reason)->toBe(ReasonCode::InvalidFormat)
            ->and((new Cnpj('0000000000000A'))->validate()->reason)->toBe(ReasonCode::InvalidFormat)
            ->and((new Cnpj('000000000000A0'))->validate()->reason)->toBe(ReasonCode::InvalidFormat);
    });

    it('rejects an invalid character in the body (alphanumeric positions)', function () {
        expect((new Cnpj('A@0000000000032'))->validate()->reason)->toBe(ReasonCode::WrongLength)
            ->and((new Cnpj('A@000000000032'))->validate()->reason)->toBe(ReasonCode::InvalidFormat)
            ->and((new Cnpj('AA00#000000032'))->validate()->reason)->toBe(ReasonCode::InvalidFormat)
            ->and((new Cnpj('84773274000_03'))->validate()->reason)->toBe(ReasonCode::InvalidFormat)
            ->and((new Cnpj('_4773274000103'))->validate()->reason)->toBe(ReasonCode::InvalidFormat);
    });

    it('accepts digits and letters in every body position', function () {
        expect((new Cnpj('AB12CD34EF5602'))->validate()->reason)->toBeNull()
            ->and((new Cnpj('84773274000103'))->validate()->reason)->toBeNull();
    });

    it('ignores separators before validating', function () {
        expect((new Cnpj('84.773.274/0001-03'))->isValid())->toBeTrue()
            ->and((new Cnpj("  84 773.274//0001-03 \n\t"))->isValid())->toBeTrue()
            ->and((new Cnpj('84773274000103'))->isValid())->toBeTrue();
    });

    it('removes each separator: ASCII whitespace, dot, slash and hyphen', function () {
        foreach (["\t", "\n", "\v", "\f", "\r", ' ', '.', '/', '-'] as $sep) {
            $value = "84{$sep}773274{$sep}0001{$sep}03";
            expect((new Cnpj($value))->strip())->toBe('84773274000103')
                ->and((new Cnpj($value))->isValid())->toBeTrue();
        }
    });

    it('keeps any other character, so that it is reported as invalid_format', function () {
        foreach (['_', ',', '\\', "\0", "\u{a0}", "\u{2028}", "\u{feff}"] as $other) {
            $value = "8477327400010{$other}";
            expect((new Cnpj($value))->strip())->toBe($value);
        }
        expect((new Cnpj('8477327400010_'))->validate()->reason)->toBe(ReasonCode::InvalidFormat);
    });

    it('uppercases ASCII letters only', function () {
        expect((new Cnpj('ab.cde.fgh/ijkl-80'))->strip())->toBe('ABCDEFGHIJKL80')
            ->and((new Cnpj('ab.cde.fgh/ijkl-80'))->isValid())->toBeTrue()
            ->and((new Cnpj('é'))->strip())->toBe('é')
            ->and((new Cnpj('ß'))->strip())->toBe('ß');
    });

    it('counts the length in bytes, as the TypeScript side does', function () {
        // 'é' ocupa dois bytes em UTF-8.
        expect((new Cnpj('é' . str_repeat('1', 12)))->validate()->reason)->toBe(ReasonCode::InvalidFormat)
            ->and((new Cnpj('é' . str_repeat('1', 13)))->validate()->reason)->toBe(ReasonCode::WrongLength)
            ->and((new Cnpj('8477327400010é'))->validate()->reason)->toBe(ReasonCode::WrongLength)
            ->and((new Cnpj('847732740001é'))->validate()->reason)->toBe(ReasonCode::InvalidFormat);
    });

    it('allowList() makes the value valid regardless of domain logic', function () {
        expect((new Cnpj('46.543.423/0001-22'))->allowList(['46.543.423/0001-22'])->isValid())->toBeTrue();
    });

    it('denyList() makes the value invalid regardless of domain logic', function () {
        $result = (new Cnpj('84.773.274/0001-03'))->denyList(['84.773.274/0001-03'])->validate();
        expect($result->valid)->toBeFalse()
            ->and($result->reason)->toBe(ReasonCode::Denied);
    });

    it('allowList() takes precedence over denyList() when both contain the raw value', function () {
        $raw = '84.773.274/0001-03';
        expect((new Cnpj($raw))->denyList([$raw])->allowList([$raw])->isValid())->toBeTrue();
    });

    it('allowList()/denyList() match regardless of formatting and letter case', function () {
        expect((new Cnpj('46.543.423/0001-22'))->allowList(['46543423000122'])->isValid())->toBeTrue()
            ->and((new Cnpj('a0000000000032'))->denyList(['A0.000.000/0000-32'])->validate()->reason)
            ->toBe(ReasonCode::Denied);
    });

    it('allow-listed values are valid but carry no metadata (meta is null)', function () {
        $result = (new Cnpj('123'))->allowList(['123'])->validate();
        expect($result->valid)->toBeTrue()
            ->and($result->meta)->toBeNull();
    });

    it('validateOrFail() returns void when valid', function () {
        expect((new Cnpj('52838678000141'))->validateOrFail())->toBeNull()
            ->and((new Cnpj('A0000000000032'))->validateOrFail())->toBeNull();
    });

    it('validateOrFail() throws ValidationException carrying structured context', function () {
        try {
            (new Cnpj('09.387.424/3000-12'))->validateOrFail();
            $this->fail('expected ValidationException');
        } catch (ValidationException $e) {
            expect($e->document)->toBe('cnpj')
                ->and($e->reason)->toBe(ReasonCode::BadCheckDigit)
                ->and($e->normalized)->toBe('09387424300012')
                ->and($e->getMessage())->toBe('cnpj: bad_check_digit');
        }
    });

    it('validateOrFail() respects allowList and denyList', function () {
        expect((new Cnpj('09387424300012'))->allowList(['09387424300012'])->validateOrFail())->toBeNull();
        expect(fn () => (new Cnpj('84.773.274/0001-03'))->denyList(['84.773.274/0001-03'])->validateOrFail())
            ->toThrow(ValidationException::class);
    });

    it('handles the remainder edge cases of both check digits', function () {
        expect((new Cnpj('00000000001406'))->isValid())->toBeTrue() // rest1 == 0
            ->and((new Cnpj('00000000000604'))->isValid())->toBeTrue() // rest1 == 1
            ->and((new Cnpj('00000000001910'))->isValid())->toBeTrue() // rest2 == 0
            ->and((new Cnpj('00000000001830'))->isValid())->toBeTrue() // rest2 == 1
            ->and((new Cnpj('00000000000191'))->isValid())->toBeTrue() // rest1 == 2 (dv1 = 9)
            ->and((new Cnpj('00000000000949'))->isValid())->toBeTrue(); // rest2 == 2 (dv2 = 9)
    });

    it('validates CNPJ with Z in body (character code boundary)', function () {
        expect((new Cnpj('Z0000000000001'))->isValid())->toBeTrue()
            ->and((new Cnpj('ZZZZZZZZZZZZ62'))->isValid())->toBeTrue();
    });

    it('validates diverse CNPJs to kill weight mutations', function () {
        foreach (['10000000000064', '10000765432131', '10001530864200', '10002296296318', '10003061728402', '10003827160576'] as $cnpj) {
            expect((new Cnpj($cnpj))->isValid())->toBeTrue();
        }
    });

    it('rejects CNPJ with correct dv1 but wrong dv2, and the other way round', function () {
        expect((new Cnpj('84773274000102'))->validate()->reason)->toBe(ReasonCode::BadCheckDigit)
            ->and((new Cnpj('84773274000113'))->validate()->reason)->toBe(ReasonCode::BadCheckDigit)
            ->and((new Cnpj('84773274000111'))->validate()->reason)->toBe(ReasonCode::BadCheckDigit);
    });

    it('returns a rich result with the CNPJ metadata', function () {
        $result = (new Cnpj('84.773.274/0001-03'))->validate();
        expect($result->valid)->toBeTrue()
            ->and($result->reason)->toBeNull()
            ->and($result->normalized)->toBe('84773274000103')
            ->and($result->meta)->toEqual(new DocumentMeta(isHeadOffice: true, isAlphanumeric: false));
    });

    it('meta.isHeadOffice is true only for the order number 0001', function () {
        expect((new Cnpj('84773274000103'))->validate()->meta?->isHeadOffice)->toBeTrue()
            ->and((new Cnpj('12ABC34501DE35'))->validate()->meta?->isHeadOffice)->toBeFalse()
            ->and((new Cnpj('10000765432131'))->validate()->meta?->isHeadOffice)->toBeFalse()
            ->and((new Cnpj('00000000000191'))->validate()->meta?->isHeadOffice)->toBeTrue();
    });

    it('meta.isAlphanumeric is true when any letter is present', function () {
        expect((new Cnpj('84773274000103'))->validate()->meta?->isAlphanumeric)->toBeFalse()
            ->and((new Cnpj('A0000000000032'))->validate()->meta?->isAlphanumeric)->toBeTrue()
            ->and((new Cnpj('12ABC34501DE35'))->validate()->meta?->isAlphanumeric)->toBeTrue();
    });

    it('meta is null for an invalid value', function () {
        expect((new Cnpj('84773274000104'))->validate()->meta)->toBeNull();
    });

    it('raw() returns the input as given', function () {
        expect((new Cnpj(' a0.000.000/0000-32 '))->raw())->toBe(' a0.000.000/0000-32 ');
    });

    it('strip() returns the canonical unformatted value', function () {
        expect((new Cnpj('84.773.274/0001-03'))->strip())->toBe('84773274000103')
            ->and((new Cnpj('a0.000.000/0000-32'))->strip())->toBe('A0000000000032');
    });

    it('format() applies the canonical mask (numeric and alphanumeric)', function () {
        expect((new Cnpj('84773274000103'))->format())->toBe('84.773.274/0001-03')
            ->and((new Cnpj('A0000000000032'))->format())->toBe('A0.000.000/0000-32')
            ->and((new Cnpj('12abc34501de35'))->format())->toBe('12.ABC.345/01DE-35')
            ->and((new Cnpj('ABCDEFGHIJKL80'))->format())->toBe('AB.CDE.FGH/IJKL-80')
            ->and((new Cnpj('84.773.274/0001-03'))->format())->toBe('84.773.274/0001-03');
    });

    it('format() is best-effort: returns the stripped value when it does not fit the mask', function () {
        foreach (['847', 'X84773274000103', '847732740001030', '8477327400010A', '847732740001A3', '8477327400_103', '84773274_00103', '84773_74000103', '8_773274000103'] as $value) {
            expect((new Cnpj($value))->format())->toBe($value);
        }
    });

    it('answers a 1 MB input in linear time, without backtracking', function () {
        // Protege contra uma expressão regular com backtracking: a execução levaria minutos
        // ou terminaria num erro de limite de backtracking do PCRE.
        $mb = 1024 * 1024;
        foreach ([str_repeat('1', $mb), str_repeat('a', $mb), str_repeat('1.', $mb / 2), str_repeat(' ', $mb), str_repeat("\xff", $mb)] as $value) {
            $cnpj = (new Cnpj($value))->denyList(['0'])->allowList(['1']);
            $result = $cnpj->validate();
            expect($result->reason)->toBe(ReasonCode::WrongLength)
                ->and($cnpj->format())->toBe($result->normalized);
        }
    });
});

describe('Cnpj static shortcuts', function () {
    it('validateValue()', function () {
        $result = Cnpj::validateValue('12.abc.345/01de-35');
        expect($result->valid)->toBeTrue()
            ->and($result->normalized)->toBe('12ABC34501DE35')
            ->and($result->meta)->toEqual(new DocumentMeta(isHeadOffice: false, isAlphanumeric: true))
            ->and(Cnpj::validateValue('11.111.111/1111-11')->reason)->toBe(ReasonCode::KnownInvalid);
    });

    it('isValidValue()', function () {
        expect(Cnpj::isValidValue('84.773.274/0001-03'))->toBeTrue()
            ->and(Cnpj::isValidValue('12.ABC.345/01DE-35'))->toBeTrue()
            ->and(Cnpj::isValidValue('84.773.274/0001-04'))->toBeFalse();
    });

    it('formatValue()', function () {
        expect(Cnpj::formatValue('84773274000103'))->toBe('84.773.274/0001-03')
            ->and(Cnpj::formatValue('12abc34501de35'))->toBe('12.ABC.345/01DE-35')
            ->and(Cnpj::formatValue('847'))->toBe('847');
    });

    it('stripValue()', function () {
        expect(Cnpj::stripValue('12.abc.345/01de-35'))->toBe('12ABC34501DE35');
    });
});
