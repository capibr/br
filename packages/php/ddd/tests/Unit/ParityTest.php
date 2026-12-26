<?php

declare(strict_types=1);

use Capibr\Ddd\Ddd;
use Capibr\Ddd\DddInfo;

/*
 * Paridade entre linguagens: spec/ddd.json, na raiz do repositório, é lido por este
 * arquivo, por packages/js/ddd/tests/parity.test.ts e pelos testes de paridade de Python
 * e Java. Inclua ou altere casos só nesse JSON.
 */

/**
 * Sobe a partir de $start até o spec/$file mais próximo, para o teste funcionar em
 * qualquer cópia do pacote (o Infection o roda a partir de um diretório temporário).
 */
function dddSpecPath(string $start, string $file): string
{
    $dir = $start;
    while (!is_file($dir . '/spec/' . $file)) {
        $parent = dirname($dir);
        if ($parent === $dir) {
            throw new RuntimeException("spec/{$file} not found above {$start}");
        }
        $dir = $parent;
    }

    return $dir . '/spec/' . $file;
}

/**
 * @var array{
 *     document: string,
 *     count: int,
 *     cases: list<array{
 *         input: string|int,
 *         valid: bool,
 *         info?: array{ddd: string, uf: string, ufs: list<string>, cities: list<string>},
 *     }>,
 *     byUf: list<array{uf: string, ddds: list<string>}>,
 * } $spec
 */
$spec = json_decode((string) file_get_contents(dddSpecPath(__DIR__, 'ddd.json')), true, 512, JSON_THROW_ON_ERROR);

describe('Parity: spec/ddd.json, same answers in PHP and TypeScript', function () use ($spec) {
    it('is the DDD spec', function () use ($spec) {
        expect($spec['document'])->toBe('ddd')
            ->and($spec['cases'])->not->toBeEmpty();
    });

    it("lists {$spec['count']} codes, each answered by info()", function () use ($spec) {
        $codes = Ddd::all();
        expect($codes)->toHaveCount($spec['count']);
        foreach ($codes as $entry) {
            expect(Ddd::info($entry->ddd))->toEqual($entry);
        }
    });

    foreach ($spec['cases'] as $i => $case) {
        $verb = $case['valid'] ? 'accepts' : 'rejects';
        $name = sprintf('case %d %s %s', $i, $verb, json_encode($case['input'], JSON_THROW_ON_ERROR));

        it($name, function () use ($case) {
            $expected = array_key_exists('info', $case) ? new DddInfo(...$case['info']) : null;
            expect(Ddd::isValid($case['input']))->toBe($case['valid'])
                ->and(Ddd::info($case['input']))->toEqual($expected);
        });
    }

    foreach ($spec['byUf'] as $i => $case) {
        $name = sprintf('byUf case %d reads %s', $i, json_encode($case['uf'], JSON_THROW_ON_ERROR));

        it($name, function () use ($case) {
            expect(Ddd::byUf($case['uf']))->toBe($case['ddds']);
        });
    }
});
