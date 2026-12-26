<?php

declare(strict_types=1);

use Capibr\Ncm\Ncm;
use Capibr\Ncm\NcmInfo;
use Capibr\Ncm\NcmItem;

/** @return list<string> */
function ncmCodes(array $found): array
{
    return array_map(static fn (NcmInfo $info): string => $info->code, $found);
}

describe('reading a code', function () {
    it('takes off what trim() takes at either end', function () {
        foreach ([' ', "\t", "\n", "\r", "\0", "\x0B"] as $edge) {
            expect(Ncm::isValid("{$edge}01012100"))->toBeTrue()
                ->and(Ncm::isValid("0101.21.00{$edge}"))->toBeTrue()
                ->and(Ncm::isValid("{$edge}{$edge}0101.21.00{$edge}{$edge}"))->toBeTrue()
                ->and(Ncm::isValid("0101{$edge}2100"))->toBeFalse();
        }
    });

    it('keeps other characters at the ends', function () {
        foreach (["\f", "\u{A0}", "\u{2003}", "\u{FEFF}", '-', '.', 'x'] as $edge) {
            expect(Ncm::isValid("{$edge}01012100"))->toBeFalse()
                ->and(Ncm::isValid("01012100{$edge}"))->toBeFalse();
        }
    });

    it('takes digits only or the dotted mask of the table', function () {
        expect(Ncm::format('01'))->toBe('01')
            ->and(Ncm::format('0101'))->toBe('0101')
            ->and(Ncm::format('01012'))->toBe('0101.2')
            ->and(Ncm::format('0101.2'))->toBe('0101.2')
            ->and(Ncm::format('010121'))->toBe('0101.21')
            ->and(Ncm::format('0101.21'))->toBe('0101.21')
            ->and(Ncm::format('0101211'))->toBe('0101.21.1')
            ->and(Ncm::format('0101.21.1'))->toBe('0101.21.1')
            ->and(Ncm::format('01012100'))->toBe('0101.21.00')
            ->and(Ncm::format('0101.21.00'))->toBe('0101.21.00')
            ->and(Ncm::format("0101.21.00\n"))->toBe('0101.21.00')
            ->and(Ncm::format('٠١٠١٢١٠٠'))->toBeNull()
            ->and(Ncm::format('０１０１２１００'))->toBeNull();
        foreach (['0', '010', '010121000', '0101.', '01.01', '0101.21.', '01012.100', '0.101', "01012100\n0"] as $bad) {
            expect(Ncm::format($bad))->toBeNull();
        }
    });
});

describe('Ncm::isValid()', function () {
    it('accepts an 8-digit code of the table only', function () {
        expect(Ncm::isValid('01012100'))->toBeTrue()
            ->and(Ncm::isValid('97069000'))->toBeTrue()
            ->and(Ncm::isValid('01012101'))->toBeFalse()
            ->and(Ncm::isValid('02071200'))->toBeFalse();
        foreach (['01', '0101', '01012', '010229', '0102291'] as $level) {
            expect(Ncm::find($level))->not->toBeNull()
                ->and(Ncm::isValid($level))->toBeFalse();
        }
    });
});

describe('Ncm::find()', function () {
    it('answers the item with its start date and the items above it', function () {
        $found = Ncm::find('0207.12.10');
        expect($found)->toBeInstanceOf(NcmInfo::class)
            ->and($found?->code)->toBe('02071210')
            ->and($found?->formatted)->toBe('0207.12.10')
            ->and($found?->description)->toBe('Com miudezas')
            ->and($found?->startDate)->toBe('2023-04-01')
            ->and(array_map(static fn (NcmItem $item): string => $item->code, $found->hierarchy ?? []))
            ->toBe(['02', '0207', '02071', '020712'])
            ->and($found?->hierarchy[2])->toEqual(new NcmItem('02071', '0207.1', 'De aves da espécie Gallus domesticus:'))
            ->and($found?->hierarchy[3]->toArray())->toBe([
                'code' => '020712',
                'formatted' => '0207.12',
                'description' => 'Não cortadas em pedaços, congeladas',
            ]);
        expect(Ncm::find('01')?->toArray())->toBe([
            'code' => '01',
            'formatted' => '01',
            'description' => 'Animais vivos.',
            'startDate' => '2022-04-01',
            'hierarchy' => [],
        ]);
    });

    it('answers a code whose array key is an integer', function () {
        expect(Ncm::find('84713012')?->code)->toBe('84713012')
            ->and(Ncm::search('84713012'))->toBe([]);
    });
});

describe('Ncm::chapter()', function () {
    it('answers the chapter of a well-formed code, whether or not the code exists', function () {
        expect(Ncm::chapter('0101.21.99'))->toEqual(new NcmItem('01', '01', 'Animais vivos.'))
            ->and(Ncm::chapter('97')?->code)->toBe('97')
            ->and(Ncm::chapter('7701.00.00'))->toBeNull()
            ->and(Ncm::chapter('9999'))->toBeNull()
            ->and(Ncm::chapter('0'))->toBeNull()
            ->and(Ncm::chapter(''))->toBeNull();
    });
});

describe('Ncm::search()', function () {
    it('matches every word against the code and the items above it, in code order', function () {
        expect(ncmCodes(Ncm::search('cavalos')))->toBe(['01012100', '01012900', '01013000', '01019000'])
            ->and(ncmCodes(Ncm::search('cavalos raca pura')))->toBe(['01012100'])
            ->and(ncmCodes(Ncm::search('cavalos', 2)))->toBe(['01012100', '01012900'])
            ->and(Ncm::search('cavalos', 1))->toEqual([Ncm::find('01012100')])
            ->and(ncmCodes(Ncm::search('cerveja malte')))->toBe(['22030000']);
    });

    it('splits words on each ASCII whitespace character', function () {
        foreach (["\t", "\n", "\x0B", "\f", "\r", ' ', '  '] as $space) {
            expect(ncmCodes(Ncm::search("cavalos{$space}pura")))->toBe(['01012100']);
        }
        expect(Ncm::search("cavalos\u{A0}pura"))->toBe([]);
    });

    it('ignores case and accents', function () {
        $coffee = ncmCodes(Ncm::search('cafe torrado', 50));
        expect($coffee)->toHaveCount(12)
            ->and(ncmCodes(Ncm::search('CAFÉ TORRADO', 50)))->toBe($coffee)
            ->and(ncmCodes(Ncm::search("cafe\u{301} torrado", 50)))->toBe($coffee);
    });

    it('leaves the chapter out of the searched text', function () {
        expect(Ncm::search('floricultura'))->toBe([]);
    });

    it('returns 20 codes by default and stops at the limit', function () {
        expect(Ncm::search('outros'))->toHaveCount(20)
            ->and(Ncm::search('outros', 21))->toHaveCount(21)
            ->and(Ncm::search('reprodutores raca pura', 50))->toHaveCount(9)
            ->and(Ncm::search('reprodutores raca pura', 9))->toHaveCount(9);
    });

    it('answers [] for a text with no words or no match', function () {
        foreach (['', ' ', " \t\n", "\u{301}", 'zzzz', 'cavalos zzzz'] as $text) {
            expect(Ncm::search($text))->toBe([]);
        }
    });

    it('rejects a limit below 1', function () {
        foreach ([0, -1, PHP_INT_MIN] as $limit) {
            expect(fn () => Ncm::search('cavalos', $limit))->toThrow(
                InvalidArgumentException::class,
                "The limit must be a positive integer, got {$limit}.",
            );
        }
        expect(Ncm::search('cavalos', 1))->toHaveCount(1);
    });
});

describe('Ncm::isValidOn()', function () {
    it('reads the current table from the start date of each code', function () {
        expect(Ncm::isValidOn('02071210', '2023-03-31'))->toBeFalse()
            ->and(Ncm::isValidOn('02071210', '2023-04-01'))->toBeTrue()
            ->and(Ncm::isValidOn('01012100', '2022-04-01'))->toBeTrue()
            ->and(Ncm::isValidOn('01012100', '9999-12-31'))->toBeTrue();
    });

    it('reads the ended periods, both ends included', function () {
        expect(Ncm::isValidOn('02071200', '2022-04-01'))->toBeTrue()
            ->and(Ncm::isValidOn('02071200', '2023-03-31'))->toBeTrue()
            ->and(Ncm::isValidOn('02071200', '2023-04-01'))->toBeFalse()
            ->and(Ncm::isValidOn('0207.12.00', '2022-12-31'))->toBeTrue();
    });

    it('answers false for a code that is not an 8-digit code', function () {
        expect(Ncm::isValidOn('0101', '2024-01-01'))->toBeFalse()
            ->and(Ncm::isValidOn('01', '2024-01-01'))->toBeFalse()
            ->and(Ncm::isValidOn('0101.21', '2024-01-01'))->toBeFalse()
            ->and(Ncm::isValidOn('', '2024-01-01'))->toBeFalse();
    });

    it('takes a DateTimeInterface with its own year, month and day', function () {
        $saoPaulo = new DateTimeZone('America/Sao_Paulo');
        expect(Ncm::isValidOn('02071210', new DateTimeImmutable('2023-04-01 00:00', $saoPaulo)))->toBeTrue()
            ->and(Ncm::isValidOn('02071210', new DateTime('2023-03-31 23:59', $saoPaulo)))->toBeFalse()
            ->and(Ncm::isValidOn('02071200', new DateTimeImmutable('2023-03-31 23:59', $saoPaulo)))->toBeTrue();
    });

    it('rejects a date before 2022-04-01', function () {
        expect(fn () => Ncm::isValidOn('01012100', '2022-03-31'))->toThrow(
            InvalidArgumentException::class,
            'The history starts on 2022-04-01, got 2022-03-31.',
        );
        expect(fn () => Ncm::isValidOn('01012100', new DateTimeImmutable('0999-01-01')))->toThrow(
            InvalidArgumentException::class,
            'The history starts on 2022-04-01, got 0999-01-01.',
        );
    });

    it('rejects a string that is not a calendar date as Y-m-d', function () {
        expect(fn () => Ncm::isValidOn('01012100', '2024-1-01'))->toThrow(
            InvalidArgumentException::class,
            'Expected a date as Y-m-d, got "2024-1-01".',
        );
        expect(fn () => Ncm::isValidOn('01012100', "2024-01-01\n"))->toThrow(
            InvalidArgumentException::class,
            'Expected a date as Y-m-d, got "2024-01-01',
        );
        foreach (['2023-02-29', '2024-04-31', '2024-13-01', '2024-00-10', '2024-01-00'] as $text) {
            expect(fn () => Ncm::isValidOn('01012100', $text))->toThrow(
                InvalidArgumentException::class,
                "{$text} is not a calendar date.",
            );
        }
        foreach (['2024-02-29', '2024-04-30', '2024-12-31', '2024-01-01'] as $text) {
            expect(Ncm::isValidOn('01012100', $text))->toBeTrue();
        }
    });

    it('rejects a DateTimeInterface past the year 9999', function () {
        expect(fn () => Ncm::isValidOn('01012100', (new DateTimeImmutable('9999-12-31'))->modify('+1 day')))->toThrow(
            InvalidArgumentException::class,
            'Expected a date as Y-m-d, got "10000-01-01".',
        );
    });

    it('checks the date before the code', function () {
        expect(fn () => Ncm::isValidOn('abc', '2021-01-01'))->toThrow(InvalidArgumentException::class);
    });
});
