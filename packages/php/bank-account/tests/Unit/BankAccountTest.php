<?php

declare(strict_types=1);

use Capibr\ContaBancaria\AgenciaConta;
use Capibr\ContaBancaria\ContaBancaria;
use Capibr\Core\Support\Random;

function contaBancariaReason(int|string $bank, string $agencia, string $conta): ?string
{
    $result = ContaBancaria::validate($bank, $agencia, $conta);

    return $result->reason === null ? null : $result->field . ':' . $result->reason;
}

afterEach(function () {
    Random::useSource(null);
});

describe('ContaBancaria bank', function () {
    it('reads the COMPE code as an integer or as 1 to 3 digits, padded to 3', function () {
        foreach ([1, '1', '01', '001', ' 001 ', "\t1\n", "\v1\f\r"] as $bank) {
            expect(ContaBancaria::validate($bank, '1234-3', '12345678-9')->bank)->toBe('001')
                ->and(ContaBancaria::isSupported($bank))->toBeTrue();
        }
    });

    it('reports a bank that is not supported, or not shaped like a code, as unsupported_bank', function () {
        foreach (['104', 104, '260', '0001', 1000, -1, '', 'abc', '1a', '0-01'] as $bank) {
            expect(contaBancariaReason($bank, '1234', '1'))->toBe('bank:unsupported_bank')
                ->and(ContaBancaria::isSupported($bank))->toBeFalse();
        }
        expect(ContaBancaria::validate('abc', '1', '2')->bank)->toBeNull()
            ->and(ContaBancaria::validate('a1', '1', '2')->bank)->toBeNull()
            ->and(ContaBancaria::validate('1a', '1', '2')->bank)->toBeNull()
            ->and(ContaBancaria::validate(104, '1', '2')->bank)->toBe('104')
            ->and(ContaBancaria::UNSUPPORTED_BANK)->toBe('unsupported_bank');
    });

    it('lists the supported banks as strings', function () {
        expect(ContaBancaria::supportedBanks())->toBe(['001', '033', '237', '341']);
    });
});

describe('ContaBancaria validation order', function () {
    it('checks the agency before the account', function () {
        expect(contaBancariaReason('001', '1234-4', '12345678-0'))->toBe('agencia:bad_check_digit')
            ->and(contaBancariaReason('001', '12A4-3', '12345678-0'))->toBe('agencia:invalid_format')
            ->and(contaBancariaReason('001', '1234-3', '1A'))->toBe('conta:invalid_format');
    });

    it('checks the format and the length of both fields before the check digits', function () {
        expect(contaBancariaReason('001', '1234-4', '1A'))->toBe('conta:invalid_format')
            ->and(contaBancariaReason('001', '1234-4', ''))->toBe('conta:wrong_length');
    });

    it('checks the format before the length', function () {
        expect(contaBancariaReason('001', '12A', '1-9'))->toBe('agencia:invalid_format')
            ->and(contaBancariaReason('341', '0057', '1234567A-0'))->toBe('conta:invalid_format');
    });
});

describe('ContaBancaria fields', function () {
    it('takes the agency as exactly 4 digits, plus the check digit when the bank has one', function () {
        expect(contaBancariaReason('341', '0057', '72192-0'))->toBeNull()
            ->and(contaBancariaReason('341', '057', '72192-0'))->toBe('agencia:wrong_length')
            ->and(contaBancariaReason('341', '00057', '72192-0'))->toBe('agencia:wrong_length')
            ->and(contaBancariaReason('341', '', '72192-0'))->toBe('agencia:wrong_length')
            ->and(contaBancariaReason('001', '1234-3', '1-9'))->toBeNull()
            ->and(contaBancariaReason('001', '234-3', '1-9'))->toBe('agencia:wrong_length')
            ->and(contaBancariaReason('001', '01234-3', '1-9'))->toBe('agencia:wrong_length');
    });

    it('takes the account with 1 digit up to the bank length, plus the check digit', function () {
        expect(contaBancariaReason('341', '0057', '0'))->toBe('conta:wrong_length')
            ->and(contaBancariaReason('341', '0057', '00072192-0'))->toBe('conta:wrong_length')
            ->and(contaBancariaReason('341', '0057', '072192-0'))->toBe('conta:wrong_length')
            ->and(contaBancariaReason('237', '9999-6', '01234567-4'))->toBe('conta:wrong_length')
            ->and(contaBancariaReason('033', '2001', '001038237-7'))->toBe('conta:wrong_length')
            ->and(contaBancariaReason('001', '1234-3', '012345678-9'))->toBe('conta:wrong_length');
    });

    it('takes the letter as a check digit only where the bank uses it', function () {
        expect(contaBancariaReason('001', '0006-X', '1-9'))->toBeNull()
            ->and(contaBancariaReason('001', '0006-P', '1-9'))->toBe('agencia:invalid_format')
            ->and(contaBancariaReason('237', '0006-P', '1-8'))->toBe('conta:bad_check_digit')
            ->and(contaBancariaReason('237', '0006-X', '1-9'))->toBe('agencia:invalid_format')
            ->and(contaBancariaReason('341', '0057', '72192-X'))->toBe('conta:invalid_format')
            ->and(contaBancariaReason('033', '2001', '01038237-P'))->toBe('conta:invalid_format')
            ->and(contaBancariaReason('341', '0057', '72192-S'))->toBe('conta:invalid_format')
            ->and(contaBancariaReason('341', '0057', '72192-e'))->toBe('conta:invalid_format')
            ->and(contaBancariaReason('001', 'X006-X', '1-9'))->toBe('agencia:invalid_format')
            ->and(contaBancariaReason('001', '0006-X', 'X1-9'))->toBe('conta:invalid_format');
    });

    it('rejects characters that strip() keeps', function () {
        expect(contaBancariaReason('001', '1234/3', '1-9'))->toBe('agencia:invalid_format')
            ->and(contaBancariaReason('001', '1234-3', '1_9'))->toBe('conta:invalid_format')
            ->and(contaBancariaReason('001', '1234-3', '١-9'))->toBe('conta:invalid_format');
    });
});

describe('ContaBancaria check digits', function () {
    it('accepts 0 or P for a Bradesco remainder of 1, and only that digit otherwise', function () {
        expect(ContaBancaria::isValid('237', '0006-P', '0000006-P'))->toBeTrue()
            ->and(ContaBancaria::isValid('237', '0006-0', '0000006-0'))->toBeTrue()
            ->and(ContaBancaria::isValid('237', '0006-1', '0000006-0'))->toBeFalse()
            ->and(ContaBancaria::isValid('237', '9999-6', '0000014-0'))->toBeTrue()
            ->and(ContaBancaria::isValid('237', '9999-P', '0000014-0'))->toBeFalse();
    });

    it('computes Itaú and Santander over the agency and the account', function () {
        expect(ContaBancaria::isValid('341', '0057', '72192-0'))->toBeTrue()
            ->and(ContaBancaria::isValid('341', '0058', '72192-0'))->toBeFalse()
            ->and(ContaBancaria::isValid('341', '0058', '72192-9'))->toBeTrue()
            ->and(ContaBancaria::isValid('033', '2001', '01038237-7'))->toBeTrue()
            ->and(ContaBancaria::isValid('033', '2002', '01038237-7'))->toBeFalse();
    });

    it('computes Banco do Brasil and Bradesco over the account alone', function () {
        expect(ContaBancaria::isValid('001', '1234-3', '12345678-9'))->toBeTrue()
            ->and(ContaBancaria::isValid('001', '0001-9', '12345678-9'))->toBeTrue()
            ->and(ContaBancaria::isValid('237', '9999-6', '1234567-4'))->toBeTrue()
            ->and(ContaBancaria::isValid('237', '0001-9', '1234567-4'))->toBeTrue();
    });
});

describe('ContaBancaria strip and format', function () {
    it('drops ASCII whitespace, dots and hyphens and upper-cases ASCII letters', function () {
        expect(ContaBancaria::strip(" 12.345-x\t"))->toBe('12345X')
            ->and(ContaBancaria::strip("\v1\n2\f3\r"))->toBe('123')
            ->and(ContaBancaria::strip('1234-p'))->toBe('1234P')
            ->and(ContaBancaria::strip('ñ1'))->toBe('ñ1');
    });

    it('pads the number to the bank length and puts the check digit after a hyphen', function () {
        expect(ContaBancaria::format('001', '1234-3', '1-9'))->toEqual(new AgenciaConta('1234-3', '00000001-9'))
            ->and(ContaBancaria::format('341', '57', '72192-0'))->toEqual(new AgenciaConta('57', '72192-0'))
            ->and(ContaBancaria::format('237', '9999-6', '14-0'))->toEqual(new AgenciaConta('9999-6', '0000014-0'))
            ->and(ContaBancaria::format('033', '2001', '1038237-7'))->toEqual(new AgenciaConta('2001', '01038237-7'));
    });

    it('does not check the digits, and leaves a field it cannot read stripped', function () {
        expect(ContaBancaria::format('001', '1234-0', '1-0'))->toEqual(new AgenciaConta('1234-0', '00000001-0'))
            ->and(ContaBancaria::format('001', '12', '1A-0'))->toEqual(new AgenciaConta('12', '1A0'))
            ->and(ContaBancaria::format('104', '1234', '1-0'))->toEqual(new AgenciaConta('1234', '10'));
    });
});

describe('ContaBancaria generate', function () {
    it('gives a valid agency and account of each supported bank', function () {
        foreach (ContaBancaria::supportedBanks() as $bank) {
            for ($i = 0; $i < 50; $i++) {
                $generated = ContaBancaria::generate($bank);
                expect(ContaBancaria::isValid($bank, $generated->agencia, $generated->conta))->toBeTrue()
                    ->and($generated->agencia)->toMatch('/^\d{4}[\dXP]?$/')
                    ->and($generated->conta)->toMatch('/^\d+[\dXP]$/');
            }
        }
    });

    it('draws the agency and the full-length account, then appends the check digits', function () {
        Random::useSource(fn (int $min, int $max): int => $min);
        expect(ContaBancaria::generate('001'))->toEqual(new AgenciaConta('00000', '000000000'))
            ->and(ContaBancaria::generate(1, true))->toEqual(new AgenciaConta('0000-0', '00000000-0'))
            ->and(ContaBancaria::generate('033'))->toEqual(new AgenciaConta('0000', '000000000'))
            ->and(ContaBancaria::generate('237', true))->toEqual(new AgenciaConta('0000-0', '0000000-0'))
            ->and(ContaBancaria::generate('341', true))->toEqual(new AgenciaConta('0000', '00000-0'));
    });

    it('gives a Bradesco remainder of 1 as 0, and appends the letter X where it comes out', function () {
        $draws = [0, 0, 0, 6, 0, 0, 0, 0, 0, 0, 6];
        $i = 0;
        Random::useSource(function (int $min, int $max) use ($draws, &$i): int {
            return $draws[$i++ % count($draws)];
        });
        expect(ContaBancaria::generate('237'))->toEqual(new AgenciaConta('00060', '00000060'));
        $i = 0;
        expect(ContaBancaria::generate('001', true))->toEqual(new AgenciaConta('0006-X', '00000060-4'));
    });

    it('throws for a bank that is not supported', function () {
        expect(fn () => ContaBancaria::generate('104'))
            ->toThrow(InvalidArgumentException::class, 'conta-bancaria: unsupported bank "104"')
            ->and(fn () => ContaBancaria::generate(104))
            ->toThrow(InvalidArgumentException::class, 'conta-bancaria: unsupported bank 104');
    });
});
