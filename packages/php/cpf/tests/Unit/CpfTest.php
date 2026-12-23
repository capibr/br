<?php

declare(strict_types=1);

use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Exceptions\ValidationException;
use Capibr\Cpf\Cpf;

describe(Cpf::class, function () {

    it('validates CPF (masked and unmasked) as valid', function () {
        expect((new Cpf('864.600.120-24'))->isValid())->toBeTrue();
        expect((new Cpf('71031347070'))->isValid())->toBeTrue();
        expect((new Cpf('93011581088'))->isValid())->toBeTrue();
        expect((new Cpf('745.508.470-69'))->isValid())->toBeTrue();
    });

    it('returns a rich result on success (normalized + fiscal-region meta, no reason)', function () {
        $result = (new Cpf('864.600.120-24'))->validate();

        expect($result->valid)->toBeTrue();
        expect($result->reason)->toBeNull();
        expect($result->normalized)->toBe('86460012024');
        expect($result->meta?->uf)->toBe('RS'); // 9º dígito (índice 8) é 0 -> região fiscal RS
    });

    it('meta has the full fixed shape (all fields present, non-applicable ones null)', function () {
        $meta = (new Cpf('864.600.120-24'))->validate()->meta;

        expect($meta?->uf)->toBe('RS')
            ->and($meta?->type)->toBeNull()
            ->and($meta?->brand)->toBeNull()
            ->and($meta?->keyType)->toBeNull()
            ->and($meta?->isHeadOffice)->toBeNull()
            ->and($meta?->isAlphanumeric)->toBeNull()
            ->and($meta?->pattern)->toBeNull();
    });

    it('maps every 9th digit to its fiscal region', function () {
        $expected = [
            '10000000019' => 'RS',
            '10000000108' => 'DF-GO-MS-MT-TO',
            '10000000280' => 'AC-AM-AP-PA-RO-RR',
            '10000000361' => 'CE-MA-PI',
            '10000000442' => 'AL-PB-PE-RN',
            '10000000523' => 'BA-SE',
            '10000000604' => 'MG',
            '10000000795' => 'ES-RJ',
            '10000000876' => 'SP',
            '10000000957' => 'PR-SC',
        ];

        foreach ($expected as $cpf => $region) {
            $result = (new Cpf((string) $cpf))->validate();
            expect($result->valid)->toBeTrue()
                ->and($result->meta?->uf)->toBe($region);
        }
    });

    it('allow-listed values are valid but carry no metadata (meta is null)', function () {
        // O valor foi aceito à força, não provado como documento real, então nenhum meta é extraído
        // (e isso não pode disparar o acesso por índice de extractMeta num valor curto).
        $result = (new Cpf('123'))->allowList(['123'])->validate();
        expect($result->valid)->toBeTrue()
            ->and($result->meta)->toBeNull();
    });

    it('rejects CPF with wrong check digits (DV) with reason bad_check_digit', function () {
        $result = (new Cpf('323.543.123-43'))->validate();
        expect($result->valid)->toBeFalse();
        expect($result->reason)->toBe(ReasonCode::BadCheckDigit);

        expect((new Cpf('98273487634'))->validate()->reason)->toBe(ReasonCode::BadCheckDigit);
    });

    it('rejects CPF with correct dv1 but wrong dv2, and the other way round', function () {
        expect((new Cpf('86460012023'))->validate()->reason)->toBe(ReasonCode::BadCheckDigit)
            ->and((new Cpf('86460012008'))->validate()->reason)->toBe(ReasonCode::BadCheckDigit);
    });

    it('rejects CPF with wrong length with reason wrong_length', function () {
        expect((new Cpf('9999999999'))->validate()->reason)->toBe(ReasonCode::WrongLength);
        expect((new Cpf('123456789012'))->validate()->reason)->toBe(ReasonCode::WrongLength);
        expect((new Cpf('864600120240'))->validate()->reason)->toBe(ReasonCode::WrongLength);
    });

    it('rejects CPF made of repeated digits with reason known_invalid', function () {
        expect((new Cpf('00000000000'))->validate()->reason)->toBe(ReasonCode::KnownInvalid);
        expect((new Cpf('11111111111'))->validate()->reason)->toBe(ReasonCode::KnownInvalid);
        expect((new Cpf('222.222.222-22'))->validate()->reason)->toBe(ReasonCode::KnownInvalid);
    });

    it('rejects every all-same-digit sequence with known_invalid', function () {
        for ($d = 0; $d <= 9; $d++) {
            expect((new Cpf(str_repeat((string) $d, 11)))->validate()->reason)->toBe(ReasonCode::KnownInvalid);
        }
    });

    it('rejects empty or non-sense strings with reason wrong_length', function () {
        expect((new Cpf(''))->validate()->reason)->toBe(ReasonCode::WrongLength);
        expect((new Cpf('   '))->validate()->reason)->toBe(ReasonCode::WrongLength);
    });

    it('ignores non-digit characters before validating', function () {
        expect((new Cpf('864.600.120-24'))->isValid())->toBeTrue();
        expect((new Cpf("  864 600-120..24 \n\t"))->isValid())->toBeTrue();
        expect((new Cpf('86460012024'))->isValid())->toBeTrue();
    });

    it('handles the remainder edge cases of both check digits', function () {
        expect((new Cpf('00000001406'))->isValid())->toBeTrue(); // rest1 == 0
        expect((new Cpf('00000000604'))->isValid())->toBeTrue(); // rest1 == 1
        expect((new Cpf('00000001910'))->isValid())->toBeTrue(); // rest2 == 0
        expect((new Cpf('00000001830'))->isValid())->toBeTrue(); // rest2 == 1
        expect((new Cpf('00000000191'))->isValid())->toBeTrue(); // rest1 == 2 (dv1 = 9)
        expect((new Cpf('00000000949'))->isValid())->toBeTrue(); // rest2 == 2 (dv2 = 9)
    });

    it('validates diverse CPFs to kill weight mutations', function () {
        foreach (['10000000019', '10087654300', '10175308667', '10262962934', '10350617244', '10438271530'] as $cpf) {
            expect((new Cpf($cpf))->isValid())->toBeTrue();
        }
    });

    it('allowList() overrides invalid result', function () {
        expect((new Cpf('323.543.123-43'))->allowList(['323.543.123-43'])->isValid())->toBeTrue();
    });

    it('allowList()/denyList() match regardless of formatting (both sides sanitized)', function () {
        expect((new Cpf('323.543.123-43'))->allowList(['32354312343'])->isValid())->toBeTrue();
        $denied = (new Cpf('86460012024'))->denyList(['864.600.120-24'])->validate();
        expect($denied->valid)->toBeFalse();
        expect($denied->reason)->toBe(ReasonCode::Denied);
    });

    it('denyList() overrides valid result with reason denied', function () {
        $result = (new Cpf('864.600.120-24'))->denyList(['864.600.120-24'])->validate();
        expect($result->valid)->toBeFalse();
        expect($result->reason)->toBe(ReasonCode::Denied);
    });

    it('validateOrFail() returns void when valid', function () {
        expect((new Cpf('864.600.120-24'))->validateOrFail())->toBeNull();
    });

    it('validateOrFail() throws ValidationException carrying structured context', function () {
        try {
            (new Cpf('323.543.123-43'))->validateOrFail();
            $this->fail('expected ValidationException');
        } catch (ValidationException $e) {
            expect($e->document)->toBe('cpf');
            expect($e->reason)->toBe(ReasonCode::BadCheckDigit);
            expect($e->normalized)->toBe('32354312343');
            expect($e->getMessage())->toBe('cpf: bad_check_digit');
        }
    });

    it('validateOrFail() respects allowList and denyList', function () {
        expect((new Cpf('323.543.123-43'))->allowList(['323.543.123-43'])->validateOrFail())->toBeNull();
        expect(fn () => (new Cpf('864.600.120-24'))->denyList(['864.600.120-24'])->validateOrFail())
            ->toThrow(ValidationException::class);
    });

    it('raw() returns the input as given', function () {
        expect((new Cpf('864.600.120-24'))->raw())->toBe('864.600.120-24');
    });

    it('strip() returns the canonical unformatted value', function () {
        expect((new Cpf('529.982.247-25'))->strip())->toBe('52998224725');
        expect((new Cpf('52998224725'))->strip())->toBe('52998224725');
    });

    it('format() applies the canonical mask', function () {
        expect((new Cpf('52998224725'))->format())->toBe('529.982.247-25');
        expect((new Cpf('529.982.247-25'))->format())->toBe('529.982.247-25');
    });

    it('format() is best-effort: returns the stripped value when it does not fit the mask', function () {
        expect((new Cpf('529'))->format())->toBe('529');
        expect((new Cpf('529982247250000'))->format())->toBe('529982247250000');
        expect((new Cpf('5299822472'))->format())->toBe('5299822472');
    });

    it('answers a 1 MB input in linear time, without backtracking', function () {
        // Protege contra uma expressão regular com backtracking: a execução levaria minutos
        // ou terminaria num erro de limite de backtracking do PCRE.
        $mb = 1024 * 1024;
        foreach ([str_repeat('1', $mb), str_repeat('a', $mb), str_repeat('1.', $mb / 2), str_repeat("\xff", $mb)] as $value) {
            $cpf = (new Cpf($value))->denyList(['0'])->allowList(['1']);
            $result = $cpf->validate();
            $digits = preg_replace('/\D/', '', $value);
            expect($result->reason)->toBe(ReasonCode::WrongLength)
                ->and($result->normalized)->toBe($digits)
                ->and($cpf->format())->toBe($digits);
        }
    });
});

describe('Cpf static shortcuts', function () {
    it('validateValue()', function () {
        $result = Cpf::validateValue('529.982.247-25');
        expect($result->valid)->toBeTrue()
            ->and($result->normalized)->toBe('52998224725')
            ->and($result->meta?->uf)->toBe('ES-RJ')
            ->and(Cpf::validateValue('111.111.111-11')->reason)->toBe(ReasonCode::KnownInvalid);
    });

    it('isValidValue()', function () {
        expect(Cpf::isValidValue('529.982.247-25'))->toBeTrue()
            ->and(Cpf::isValidValue('529.982.247-24'))->toBeFalse();
    });

    it('formatValue()', function () {
        expect(Cpf::formatValue('52998224725'))->toBe('529.982.247-25')
            ->and(Cpf::formatValue('529'))->toBe('529');
    });

    it('stripValue()', function () {
        expect(Cpf::stripValue('529.982.247-25'))->toBe('52998224725');
    });
});
