<?php

declare(strict_types=1);

use Capibr\Banks\Bank;
use Capibr\Banks\Banks;

function bancoDoBrasil(): Bank
{
    return new Bank(
        ispb: '00000000',
        shortName: 'BCO DO BRASIL S.A.',
        code: '001',
        compe: true,
        mainAccess: 'RSFN',
        fullName: 'Banco do Brasil S.A.',
        startDate: '2002-04-22',
    );
}

describe('Banks::findByCode()', function () {
    it('answers every field of the participant', function () {
        expect(Banks::findByCode('001'))->toEqual(bancoDoBrasil())
            ->and(Banks::findByCode('341')?->shortName)->toBe('ITAÚ UNIBANCO S.A.')
            ->and(Banks::findByCode('260')?->mainAccess)->toBe('RSFN');
    });

    it('takes an integer and pads it with zeros on the left', function () {
        expect(Banks::findByCode(1))->toEqual(bancoDoBrasil())
            ->and(Banks::findByCode('1'))->toEqual(bancoDoBrasil())
            ->and(Banks::findByCode('01'))->toEqual(bancoDoBrasil())
            ->and(Banks::findByCode(33)?->ispb)->toBe('90400888')
            ->and(Banks::findByCode(-1))->toBeNull()
            ->and(Banks::findByCode(1000))->toBeNull();
    });

    it('drops ASCII whitespace anywhere', function () {
        foreach (["\t", "\n", "\v", "\f", "\r", ' '] as $sep) {
            expect(Banks::findByCode("{$sep}0{$sep}0{$sep}1{$sep}"))->toEqual(bancoDoBrasil());
        }
        expect(Banks::findByCode("\u{a0}001"))->toBeNull()
            ->and(Banks::findByCode("\u{85}001"))->toBeNull()
            ->and(Banks::findByCode("001\u{2003}"))->toBeNull();
    });

    it('rejects a value that is not 1 to 3 ASCII digits', function () {
        foreach (['', ' ', '0001', '0011', 'x001', '1234', 'a01', '01a', '1-1', '+1', '1.0', "001\n\x00", '３４１'] as $value) {
            expect(Banks::findByCode($value))->toBeNull();
        }
    });

    it('never finds a participant without a code', function () {
        foreach (['0', '000', 'n/a', 'null', 0] as $value) {
            expect(Banks::findByCode($value))->toBeNull();
        }
        expect(Banks::findByIspb('00038121')?->code)->toBeNull();
    });

    it('answers null for a code no participant has', function () {
        expect(Banks::findByCode('999'))->toBeNull()
            ->and(Banks::findByCode(2))->toBeNull();
    });
});

describe('Banks::findByIspb()', function () {
    it('answers every field of the participant', function () {
        expect(Banks::findByIspb('00000000'))->toEqual(bancoDoBrasil())
            ->and(Banks::findByIspb('60701190')?->code)->toBe('341');
    });

    it('finds a participant without a code', function () {
        expect(Banks::findByIspb('00038121'))->toEqual(new Bank(
            ispb: '00038121',
            shortName: 'Selic',
            code: null,
            compe: false,
            mainAccess: 'RSFN',
            fullName: 'Banco Central do Brasil - Selic',
            startDate: '2002-04-22',
        ))
            ->and(Banks::findByIspb('28719664')?->shortName)->toBe('Balcão B3');
    });

    it('takes an integer and pads it with zeros on the left', function () {
        expect(Banks::findByIspb(0))->toEqual(bancoDoBrasil())
            ->and(Banks::findByIspb('0'))->toEqual(bancoDoBrasil())
            ->and(Banks::findByIspb(208)?->code)->toBe('070')
            ->and(Banks::findByIspb(60701190)?->code)->toBe('341')
            ->and(Banks::findByIspb(123456789))->toBeNull();
    });

    it('drops ASCII whitespace anywhere', function () {
        foreach (["\t", "\n", "\v", "\f", "\r", ' '] as $sep) {
            expect(Banks::findByIspb("{$sep}6070{$sep}1190{$sep}")?->code)->toBe('341');
        }
        expect(Banks::findByIspb("\u{a0}60701190"))->toBeNull();
    });

    it('rejects a value that is not 1 to 8 ASCII digits', function () {
        foreach (['', '123456789', '000000000', '000000001', 'x00000000', '6070119a', 'a6070119', '60.701.190', 'null'] as $value) {
            expect(Banks::findByIspb($value))->toBeNull();
        }
    });

    it('answers null for an ISPB no participant has', function () {
        expect(Banks::findByIspb('99999999'))->toBeNull()
            ->and(Banks::findByIspb(1))->toBeNull();
    });
});

describe('Banks::all()', function () {
    it('lists every participant in ascending ISPB order', function () {
        $list = Banks::all();
        $ispbs = array_map(fn (Bank $bank): string => $bank->ispb, $list);
        $sorted = $ispbs;
        sort($sorted, SORT_STRING);
        $withoutCode = array_values(array_filter($list, fn (Bank $bank): bool => $bank->code === null));
        expect($list)->toHaveCount(473)
            ->and($list[0])->toEqual(bancoDoBrasil())
            ->and($ispbs)->toBe($sorted)
            ->and(array_unique($ispbs))->toHaveCount(473)
            ->and(array_map(fn (Bank $bank): string => $bank->shortName, $withoutCode))->toBe([
                'Selic',
                'Bacen',
                'CIP SA Siloc',
                'CIP SA Sitraf',
                'CERC S.A.',
                'Balcão B3',
                'CIP SA C3',
                'CSDBR',
                'Câmara B3',
                'Câmbio B3',
            ]);
    });
});

describe('Bank::toArray()', function () {
    it('gives the TypeScript keys in order', function () {
        expect(bancoDoBrasil()->toArray())->toBe([
            'ispb' => '00000000',
            'shortName' => 'BCO DO BRASIL S.A.',
            'code' => '001',
            'compe' => true,
            'mainAccess' => 'RSFN',
            'fullName' => 'Banco do Brasil S.A.',
            'startDate' => '2002-04-22',
        ]);
    });
});
