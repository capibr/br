<?php

declare(strict_types=1);

use Capibr\Core\Support\Uf;

describe(Uf::class, function () {
    it('lists the 26 states and the Federal District in alphabetical order', function () {
        $sorted = Uf::ALL;
        sort($sorted);

        expect(Uf::ALL)->toHaveCount(27)
            ->and(Uf::ALL)->toBe($sorted)
            ->and(Uf::ALL[0])->toBe('AC')
            ->and(Uf::ALL[26])->toBe('TO')
            ->and(Uf::ALL)->toContain('DF');
    });

    it('accepts every UF in any case', function () {
        foreach (Uf::ALL as $uf) {
            expect(Uf::normalize($uf))->toBe($uf)
                ->and(Uf::normalize(strtolower($uf)))->toBe($uf);
        }
    });

    it('trims the trim() set and uppercases ASCII letters', function (string $value, string $uf) {
        expect(Uf::normalize($value))->toBe($uf);
    })->with([
        [' Sp ', 'SP'],
        ["\t df\n", 'DF'],
        ["\0mt\0", 'MT'],
        ["\x0BRJ\r", 'RJ'],
        ["  \t\n\r\0\x0Bba\x0B\0\r\n\t  ", 'BA'],
        ['sP', 'SP'],
    ]);

    it('rejects a value that names no state', function (string $value) {
        expect(Uf::normalize($value))->toBeNull();
    })->with([
        '',
        ' ',
        " \t\n\r\0\x0B",
        "\fSP",
        "SP\f",
        'S P',
        "S\u{00A0}P",
        "\u{00A0}SP",
        "SP\u{2003}",
        "\u{FEFF}SP",
        "\u{FF33}\u{FF30}",
        "\u{017F}p",
        'XX',
        'S',
        'SPP',
        'SP1',
        'São Paulo',
        'constructor',
        '__proto__',
    ]);
});
