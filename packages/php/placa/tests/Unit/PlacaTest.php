<?php

declare(strict_types=1);

use Capibr\Core\Contracts\DocumentMeta;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Exceptions\ValidationException;
use Capibr\Placa\Placa;

describe(Placa::class, function () {

    // Ported from identum's PlateMercosulValidation tests.
    it('validates Mercosul plate masked and unmasked', function () {
        expect((new Placa('BRA1A23'))->isValid())->toBeTrue()
            ->and((new Placa('bra-1a23'))->isValid())->toBeTrue()
            ->and((new Placa('ABC3D45'))->isValid())->toBeTrue();
    });

    it('rejects wrong formats and lengths', function () {
        expect((new Placa('ABC-1234'))->isValid())->toBeFalse()
            ->and((new Placa('AB1CD23'))->isValid())->toBeFalse()
            ->and((new Placa('ABCD123'))->isValid())->toBeFalse()
            ->and((new Placa('BRA1A2'))->isValid())->toBeFalse()
            ->and((new Placa('BRA1A234'))->isValid())->toBeFalse();
    });

    it('supports allowList() and denyList()', function () {
        expect((new Placa('ABC1D23'))->allowList(['ABC1D23'])->isValid())->toBeTrue();

        $denied = (new Placa('BRA1A23'))->denyList(['BRA1A23']);
        expect($denied->isValid())->toBeFalse()
            ->and(fn () => $denied->validateOrFail())->toThrow(ValidationException::class);
    });

    it('rejects all-digit 7-char string (correct length, wrong format)', function () {
        expect((new Placa('1234567'))->isValid())->toBeFalse();
    });

    it('validates minimum boundary plate format', function () {
        expect((new Placa('AAA0A00'))->isValid())->toBeTrue()
            ->and((new Placa('ZZZ9Z99'))->isValid())->toBeTrue();
    });

    it('rejects empty string', function () {
        expect((new Placa(''))->isValid())->toBeFalse();
    });

    it('distinguishes wrong_length from invalid_format', function () {
        expect((new Placa('BRA1A2'))->validate()->reason)->toBe(ReasonCode::WrongLength)
            ->and((new Placa('BRA1A234'))->validate()->reason)->toBe(ReasonCode::WrongLength)
            ->and((new Placa('ABC1234'))->validate()->reason)->toBe(ReasonCode::InvalidFormat)
            ->and((new Placa('1234567'))->validate()->reason)->toBe(ReasonCode::InvalidFormat);
    });

    it('prefixes the thrown reason with the document name', function () {
        expect(fn () => (new Placa('ABC1234'))->validateOrFail())
            ->toThrow(ValidationException::class, 'placa: invalid_format');
    });

    it('exposes the layout via meta->pattern', function () {
        expect((new Placa('BRA1A23'))->validate()->meta?->pattern)->toBe('mercosul');
    });

    it('trims surrounding whitespace before validating', function () {
        expect((new Placa('   BRA1A23   '))->isValid())->toBeTrue()
            ->and((new Placa("\tBRA1A23\n"))->strip())->toBe('BRA1A23');
    });

    // Capibr tests.
    it('checks every position of the Mercosul layout', function () {
        foreach (['1RA1A23', 'B1A1A23', 'BR11A23', 'BRAAA23', 'BRA11A3', 'BRA1AA3', 'BRA1A2A'] as $value) {
            expect((new Placa($value))->validate()->reason)->toBe(ReasonCode::InvalidFormat);
        }
    });

    it('accepts every letter and digit in each position', function () {
        foreach (str_split('ABCDEFGHIJKLMNOPQRSTUVWXYZ') as $c) {
            expect((new Placa("{$c}{$c}{$c}0{$c}00"))->isValid())->toBeTrue();
        }
        foreach (str_split('0123456789') as $d) {
            expect((new Placa("AAA{$d}A{$d}{$d}"))->isValid())->toBeTrue();
        }
    });

    it('uppercases ASCII letters and removes every other character', function () {
        expect((new Placa('b.r.a-1 a/2_3'))->strip())->toBe('BRA1A23')
            ->and((new Placa('Bra1a23'))->validate()->normalized)->toBe('BRA1A23');
    });

    it('removes non-ASCII characters instead of uppercasing them', function () {
        expect((new Placa('ßB1C23'))->strip())->toBe('B1C23')
            ->and((new Placa('ßB1C23'))->validate()->reason)->toBe(ReasonCode::WrongLength)
            ->and((new Placa('ıBC1D23'))->strip())->toBe('BC1D23')
            ->and((new Placa('ſBC1D23'))->strip())->toBe('BC1D23')
            ->and((new Placa("\u{FF21}BC1D23"))->strip())->toBe('BC1D23')
            ->and((new Placa("ABC1D2\u{0663}"))->validate()->reason)->toBe(ReasonCode::WrongLength)
            ->and((new Placa('BRA1A23é'))->validate()->reason)->toBeNull();
    });

    it('validate() returns a rich result with the layout', function () {
        $valid = (new Placa('bra-1a23'))->validate();
        expect($valid->valid)->toBeTrue()
            ->and($valid->reason)->toBeNull()
            ->and($valid->normalized)->toBe('BRA1A23')
            ->and($valid->meta)->toEqual(new DocumentMeta(pattern: 'mercosul'));

        $invalid = (new Placa('bra-1a2'))->validate();
        expect($invalid->valid)->toBeFalse()
            ->and($invalid->reason)->toBe(ReasonCode::WrongLength)
            ->and($invalid->normalized)->toBe('BRA1A2')
            ->and($invalid->meta)->toBeNull();
    });

    it('allowList()/denyList() match regardless of separators and letter case', function () {
        expect((new Placa('BRA1A2'))->allowList(['bra-1a2'])->isValid())->toBeTrue()
            ->and((new Placa('bra-1a23'))->denyList(['BRA1A23'])->validate()->reason)->toBe(ReasonCode::Denied);
    });

    it('allow-listed values are valid but carry no metadata', function () {
        $result = (new Placa('BRA1A23'))->allowList(['BRA1A23'])->validate();
        expect($result->valid)->toBeTrue()
            ->and($result->meta)->toBeNull();
    });

    it('allowList() takes precedence over denyList()', function () {
        expect((new Placa('BRA1A23'))->allowList(['BRA1A23'])->denyList(['BRA1A23'])->isValid())->toBeTrue();
    });

    it('validateOrFail() throws with structured context', function () {
        try {
            (new Placa('abc-1234'))->validateOrFail();
            $this->fail('validateOrFail() did not throw');
        } catch (ValidationException $e) {
            expect($e->document)->toBe('placa')
                ->and($e->reason)->toBe(ReasonCode::InvalidFormat)
                ->and($e->normalized)->toBe('ABC1234');
        }
        (new Placa('BRA1A23'))->validateOrFail();
    });

    it('exposes the raw value via raw()', function () {
        expect((new Placa(' bra-1a23 '))->raw())->toBe(' bra-1a23 ');
    });

    it('format() has no separator: returns the normalized plate', function () {
        expect((new Placa('bra-1a23'))->format())->toBe('BRA1A23')
            ->and((new Placa('br'))->format())->toBe('BR');
    });

    it('answers a 1 MB input in linear time', function () {
        $mb = 1024 * 1024;
        foreach ([str_repeat('A', $mb), str_repeat('a1', $mb / 2), str_repeat('-', $mb)] as $value) {
            $placa = (new Placa($value))->denyList(['A'])->allowList(['B']);
            $result = $placa->validate();
            expect($result->reason)->toBe(ReasonCode::WrongLength)
                ->and($placa->format())->toBe($result->normalized);
        }
    });

    it('offers static shortcuts that mirror the TypeScript helpers', function () {
        expect(Placa::isValidValue('bra-1a23'))->toBeTrue()
            ->and(Placa::isValidValue('bra-1a2'))->toBeFalse()
            ->and(Placa::validateValue('BRAAA23')->reason)->toBe(ReasonCode::InvalidFormat)
            ->and(Placa::validateValue('bra-1a23')->meta)->toEqual(new DocumentMeta(pattern: 'mercosul'))
            ->and(Placa::formatValue('bra-1a23'))->toBe('BRA1A23')
            ->and(Placa::stripValue(' bra-1a23 '))->toBe('BRA1A23');
    });
});
