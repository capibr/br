<?php

declare(strict_types=1);

use Capibr\Ddd\Ddd;
use Capibr\Ddd\DddInfo;

describe('Ddd::info()', function () {
    it('answers the state, the states reached and the cities of a code', function () {
        expect(Ddd::info('61'))->toEqual(new DddInfo(
            ddd: '61',
            uf: 'DF',
            ufs: ['DF', 'GO'],
            cities: ['Brasília', 'Luziânia', 'Valparaíso de Goiás'],
        ))
            ->and(Ddd::info('11')?->cities[0])->toBe('São Paulo');
    });

    it('takes an integer', function () {
        expect(Ddd::info(11)?->ddd)->toBe('11')
            ->and(Ddd::info(99)?->uf)->toBe('MA')
            ->and(Ddd::info(0))->toBeNull()
            ->and(Ddd::info(-11))->toBeNull()
            ->and(Ddd::info(111))->toBeNull();
    });

    it('drops ASCII whitespace and parentheses, and one leading 0', function () {
        foreach (["\t", "\n", "\v", "\f", "\r", ' ', '(', ')'] as $sep) {
            expect(Ddd::info("1{$sep}1")?->ddd)->toBe('11');
        }
        expect(Ddd::info('011')?->ddd)->toBe('11')
            ->and(Ddd::info('(011)')?->ddd)->toBe('11')
            ->and(Ddd::info('0011'))->toBeNull()
            ->and(Ddd::info('110'))->toBeNull()
            ->and(Ddd::info('1100'))->toBeNull()
            ->and(Ddd::info('x11'))->toBeNull()
            ->and(Ddd::info('11x'))->toBeNull()
            ->and(Ddd::info('1-1'))->toBeNull()
            ->and(Ddd::info("\u{a0}11"))->toBeNull()
            ->and(Ddd::info("\u{85}11"))->toBeNull()
            ->and(Ddd::info("11\n"))->not->toBeNull();
    });

    it('rejects codes that are not in force', function () {
        foreach (['10', '20', '23', '30', '52', '56', '90', '00'] as $code) {
            expect(Ddd::info($code))->toBeNull();
        }
    });
});

describe('Ddd::isValid()', function () {
    it('is true for a code in force only', function () {
        expect(Ddd::isValid('11'))->toBeTrue()
            ->and(Ddd::isValid(' (85) '))->toBeTrue()
            ->and(Ddd::isValid('52'))->toBeFalse()
            ->and(Ddd::isValid(''))->toBeFalse();
    });
});

describe('Ddd::byUf()', function () {
    it('lists the codes of a state in ascending order', function () {
        expect(Ddd::byUf('SP'))->toBe(['11', '12', '13', '14', '15', '16', '17', '18', '19'])
            ->and(Ddd::byUf('RS'))->toBe(['51', '53', '54', '55'])
            ->and(Ddd::byUf('DF'))->toBe(['61']);
    });

    it('includes a code that reaches the state from another one', function () {
        expect(Ddd::byUf('GO'))->toBe(['61', '62', '64']);
    });

    it('takes any case and trims the trim() set from the ends', function () {
        expect(Ddd::byUf('rj'))->toBe(['21', '22', '24']);
        foreach (["\t", "\n", "\v", "\0", "\r", ' '] as $sep) {
            expect(Ddd::byUf("{$sep}es{$sep}"))->toBe(['27', '28']);
        }
    });

    it('keeps inner whitespace and the form feed, so the value names no state', function () {
        foreach (["\t", "\n", "\v", "\f", "\r", ' '] as $sep) {
            expect(Ddd::byUf("e{$sep}s"))->toBe([]);
        }
        expect(Ddd::byUf("\fes"))->toBe([]);
    });

    it('gives [] for a value that names no state', function () {
        expect(Ddd::byUf('XX'))->toBe([])
            ->and(Ddd::byUf(''))->toBe([])
            ->and(Ddd::byUf("S\u{a0}P"))->toBe([])
            ->and(Ddd::byUf("\u{17f}p"))->toBe([]);
    });
});

describe('Ddd::all()', function () {
    it('lists the 67 codes in ascending order, each with its state first in ufs', function () {
        $codes = Ddd::all();
        $ddds = array_map(fn (DddInfo $c): string => $c->ddd, $codes);
        $sorted = $ddds;
        sort($sorted);
        expect($codes)->toHaveCount(67)
            ->and($ddds)->toBe($sorted)
            ->and(array_is_list($codes))->toBeTrue();
        foreach ($codes as $c) {
            expect($c->ufs[0])->toBe($c->uf)
                ->and($c->cities)->not->toBeEmpty();
        }
    });
});
