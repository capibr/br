<?php

declare(strict_types=1);

use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Exceptions\ValidationException;
use Capibr\Ddd\Ddd;
use Capibr\Telefone\ShortCodes;
use Capibr\Telefone\Telefone;
use Capibr\Telefone\TelefoneInfo;

function telefoneReason(string $value): ?string
{
    return (new Telefone($value))->validate()->reason?->value;
}

describe('Telefone validation', function () {
    it('accepts every area code in force, landline and mobile', function () {
        foreach (Ddd::all() as $entry) {
            expect((new Telefone("{$entry->ddd}23456789"))->info())->toEqual(new TelefoneInfo('landline', $entry->ddd, $entry->uf))
                ->and((new Telefone("{$entry->ddd}987654321"))->info())->toEqual(new TelefoneInfo('mobile', $entry->ddd, $entry->uf));
        }
    });

    it('checks the first digit of the user code: 2 to 6 (8 digits), 7 to 9 (9 digits)', function () {
        foreach (str_split('0123456789') as $d) {
            $landline = $d >= '2' && $d <= '6' ? null : 'invalid_format';
            $mobile = $d >= '7' ? null : 'invalid_format';
            expect(telefoneReason("11{$d}2345678"))->toBe($landline)
                ->and(telefoneReason("11{$d}23456789"))->toBe($mobile);
        }
        expect(telefoneReason('1112345678'))->toBe('invalid_format')
            ->and(telefoneReason('1172345678'))->toBe('invalid_format')
            ->and(telefoneReason('11612345789'))->toBe('invalid_format')
            ->and(telefoneReason('11198765432'))->toBe('invalid_format');
    });

    it('tells satellite (700) from mobile', function () {
        expect((new Telefone('11700123456'))->info()?->type)->toBe('satellite')
            ->and((new Telefone('11701234567'))->info()?->type)->toBe('mobile')
            ->and((new Telefone('11770012345'))->info()?->type)->toBe('mobile')
            ->and((new Telefone('70700123456'))->info())->toBeNull();
    });

    it('reports an area code that is not in force as unknown_uf', function () {
        foreach (['10', '20', '23', '30', '52', '56', '90'] as $ddd) {
            expect(telefoneReason("{$ddd}987654321"))->toBe('unknown_uf');
        }
    });

    it('checks the format before the area code', function () {
        expect(telefoneReason('20187654321'))->toBe('invalid_format');
    });

    it('accepts the non-geographic series only after 0, with 7 more digits', function () {
        expect((new Telefone('08001234567'))->info()?->type)->toBe('toll_free')
            ->and((new Telefone('03001234567'))->info()?->type)->toBe('shared_cost')
            ->and((new Telefone('03031234567'))->info()?->type)->toBe('shared_cost')
            ->and((new Telefone('05001234567'))->info()?->type)->toBe('donation')
            ->and((new Telefone('09001234567'))->info()?->type)->toBe('premium_rate')
            ->and(telefoneReason('0800123456'))->toBe('wrong_length')
            ->and(telefoneReason('080012345678'))->toBe('invalid_format')
            ->and(telefoneReason('0800123456789'))->toBe('wrong_length')
            ->and(telefoneReason('0800'))->toBe('invalid_format')
            ->and(telefoneReason('0123456789'))->toBe('wrong_length')
            ->and((new Telefone('03011234567'))->strip())->toBe('3011234567')
            ->and((new Telefone('08011234567'))->strip())->toBe('8011234567');
    });

    it('accepts every designated short code and nothing else of 3 to 5 digits', function () {
        foreach (['emergency' => ShortCodes::EMERGENCY, 'public_utility' => ShortCodes::PUBLIC_UTILITY] as $type => $codes) {
            foreach ($codes as $code) {
                expect((new Telefone($code))->info())->toEqual(new TelefoneInfo($type, null, null));
            }
        }
        expect(telefoneReason('120'))->toBe('invalid_format')
            ->and(telefoneReason('1031'))->toBe('invalid_format')
            ->and(telefoneReason('10399'))->toBe('invalid_format')
            ->and(telefoneReason('999'))->toBe('invalid_format')
            ->and(telefoneReason('0100'))->toBe('invalid_format')
            ->and(telefoneReason('01331'))->toBe('invalid_format')
            ->and(telefoneReason('12'))->toBe('wrong_length')
            ->and(telefoneReason('199999'))->toBe('wrong_length');
    });

    it('rejects other lengths', function () {
        expect(telefoneReason(''))->toBe('wrong_length')
            ->and(telefoneReason('23456789'))->toBe('wrong_length')
            ->and(telefoneReason('987654321'))->toBe('wrong_length')
            ->and(telefoneReason('119876543210'))->toBe('wrong_length')
            ->and(telefoneReason('1198765432101'))->toBe('wrong_length');
    });

    it('rejects any character it does not drop', function () {
        foreach (['_', '/', ',', '+', '#', '*', "\0", "\u{a0}", "\u{2028}", "\u{ff15}", "\u{85}"] as $other) {
            expect(telefoneReason("11987654321{$other}"))->toBe('invalid_format');
        }
        expect(telefoneReason('+1 202 555 0100'))->toBe('invalid_format')
            ->and(telefoneReason('+055 11 98765-4321'))->toBe('invalid_format');
    });
});

describe('Telefone::strip()', function () {
    it('drops ASCII whitespace, dots, hyphens and parentheses', function () {
        foreach (["\t", "\n", "\v", "\f", "\r", ' ', '.', '-', '(', ')'] as $sep) {
            expect((new Telefone("11{$sep}98765{$sep}4321"))->strip())->toBe('11987654321');
        }
    });

    it('drops +55 wherever the rest leads', function () {
        expect(Telefone::stripValue('+5511987654321'))->toBe('11987654321')
            ->and(Telefone::stripValue('+55190'))->toBe('190')
            ->and(Telefone::stripValue('+55'))->toBe('')
            ->and(Telefone::stripValue('+5'))->toBe('+5')
            ->and(Telefone::stripValue('+65511987654321'))->toBe('+65511987654321');
    });

    it('drops a bare 55 only before 10 or 11 digits', function () {
        expect(Telefone::stripValue('551123456789'))->toBe('1123456789')
            ->and(Telefone::stripValue('5511987654321'))->toBe('11987654321')
            ->and(Telefone::stripValue('55987654321'))->toBe('55987654321')
            ->and(Telefone::stripValue('5523456789'))->toBe('5523456789')
            ->and(Telefone::stripValue('55119876543210'))->toBe('55119876543210')
            ->and(Telefone::stripValue('x5511987654321'))->toBe('x5511987654321')
            ->and(Telefone::stripValue('5511987654321x'))->toBe('5511987654321x');
    });

    it('drops 0 and a carrier selection code (two digits from 1 to 9) before 10 or 11 digits', function () {
        expect(Telefone::stripValue('0211123456789'))->toBe('1123456789')
            ->and(Telefone::stripValue('02111987654321'))->toBe('11987654321')
            ->and(Telefone::stripValue('0991123456789'))->toBe('1123456789')
            ->and(Telefone::stripValue('0101123456789'))->toBe('0101123456789')
            ->and(Telefone::stripValue('0011123456789'))->toBe('0011123456789')
            ->and(Telefone::stripValue('021119876543210'))->toBe('021119876543210')
            ->and(Telefone::stripValue('x0211123456789'))->toBe('x0211123456789')
            ->and(Telefone::stripValue('0211123456789x'))->toBe('0211123456789x');
    });

    it('drops the national prefix 0 alone before 10 or 11 digits', function () {
        expect(Telefone::stripValue('01123456789'))->toBe('1123456789')
            ->and(Telefone::stripValue('011987654321'))->toBe('11987654321')
            ->and(Telefone::stripValue('0123456789'))->toBe('0123456789')
            ->and(Telefone::stripValue('x01123456789'))->toBe('x01123456789')
            ->and(Telefone::stripValue('01123456789x'))->toBe('01123456789x');
    });

    it('keeps the 0 of a non-geographic number', function () {
        expect(Telefone::stripValue('0800 123 4567'))->toBe('08001234567')
            ->and(Telefone::stripValue('0303 123 4567'))->toBe('03031234567');
    });
});

describe('Telefone::format() and formatE164()', function () {
    it('applies the national masks', function () {
        expect(Telefone::formatValue('1123456789'))->toBe('(11) 2345-6789')
            ->and(Telefone::formatValue('9123456789'))->toBe('(91) 2345-6789')
            ->and(Telefone::formatValue('91987654321'))->toBe('(91) 98765-4321')
            ->and(Telefone::formatValue('11987654321'))->toBe('(11) 98765-4321')
            ->and(Telefone::formatValue('08001234567'))->toBe('0800 123 4567')
            ->and(Telefone::formatValue('190'))->toBe('190');
    });

    it('leaves a value that fits no mask stripped', function () {
        expect(Telefone::formatValue('0123456789'))->toBe('0123456789')
            ->and(Telefone::formatValue('1198765432'))->toBe('(11) 9876-5432')
            ->and(Telefone::formatValue('11234567890'))->toBe('(11) 23456-7890')
            ->and(Telefone::formatValue('119876543210'))->toBe('119876543210')
            ->and(Telefone::formatValue('080012345678'))->toBe('(80) 01234-5678')
            ->and(Telefone::formatValue('0800123456789'))->toBe('0800123456789')
            ->and(Telefone::formatValue('x1123456789'))->toBe('x1123456789')
            ->and(Telefone::formatValue('1123456789x'))->toBe('1123456789x')
            ->and(Telefone::formatValue("1123456789\n"))->toBe('(11) 2345-6789');
    });

    it('writes +55 before a number with an area code only', function () {
        expect(Telefone::formatE164Value('(11) 2345-6789'))->toBe('+551123456789')
            ->and(Telefone::formatE164Value('11987654321'))->toBe('+5511987654321')
            ->and(Telefone::formatE164Value('0800 123 4567'))->toBe('08001234567')
            ->and(Telefone::formatE164Value('190'))->toBe('190')
            ->and(Telefone::formatE164Value('987654321'))->toBe('987654321')
            ->and(Telefone::formatE164Value('119876543210'))->toBe('119876543210')
            ->and(Telefone::formatE164Value('x1123456789'))->toBe('x1123456789')
            ->and(Telefone::formatE164Value('1123456789x'))->toBe('1123456789x');
    });
});

describe('Telefone::info() and meta', function () {
    it('is null for an invalid number', function () {
        expect(Telefone::infoValue('2345-6789'))->toBeNull();
    });

    it('is null for a value accepted by the allow list only', function () {
        $t = (new Telefone('123'))->allowList(['123']);
        expect($t->isValid())->toBeTrue()
            ->and($t->validate()->meta)->toBeNull()
            ->and($t->info())->toBeNull();
    });

    it('carries the type and the state in meta', function () {
        $meta = Telefone::validateValue('(61) 3333-4444')->meta;
        expect($meta?->type)->toBe('landline')
            ->and($meta?->uf)->toBe('DF')
            ->and(Telefone::validateValue('0800 123 4567')->meta?->uf)->toBeNull()
            ->and(Telefone::isValidValue('(11) 98765-4321'))->toBeTrue()
            ->and(Telefone::isValidValue('(11) 18765-4321'))->toBeFalse();
    });
});

describe('Telefone lists and exceptions', function () {
    it('denyList() and allowList() compare in national form', function () {
        expect((new Telefone('+55 11 98765-4321'))->denyList(['11987654321'])->validate()->reason)->toBe(ReasonCode::Denied)
            ->and((new Telefone('(11) 1234-5678'))->allowList(['011 1234 5678'])->isValid())->toBeTrue();
    });

    it('validateOrFail() throws with the document name and the reason', function () {
        (new Telefone('11987654321'))->validateOrFail();
        try {
            (new Telefone('(20) 98765-4321'))->validateOrFail();
            $this->fail('no exception');
        } catch (ValidationException $e) {
            expect($e->document)->toBe('telefone')
                ->and($e->reason)->toBe(ReasonCode::UnknownUf);
        }
    });
});
