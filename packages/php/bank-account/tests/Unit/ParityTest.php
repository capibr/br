<?php

declare(strict_types=1);

use Capibr\ContaBancaria\AgenciaConta;
use Capibr\ContaBancaria\ContaBancaria;
use Capibr\ContaBancaria\ContaBancariaResult;

/*
 * Paridade entre linguagens: spec/conta-bancaria.json, na raiz do repositório, é lido por este
 * arquivo, por packages/js/conta-bancaria/tests/parity.test.ts e pelos testes de paridade de Python
 * e Java. Inclua ou altere casos só nesse JSON.
 */

/**
 * Sobe a partir de $start até o spec/$file mais próximo, para o teste funcionar em
 * qualquer cópia do pacote (o Infection o roda a partir de um diretório temporário).
 */
function contaBancariaSpecPath(string $start, string $file): string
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
 *     supportedBanks: list<string>,
 *     cases: list<array{
 *         bank: int|string,
 *         agencia: string,
 *         conta: string,
 *         valid: bool,
 *         reason?: string,
 *         field?: string,
 *         normalized: array{bank: string|null, agencia: string, conta: string},
 *         formatted: array{agencia: string, conta: string},
 *     }>,
 * } $spec
 */
$spec = json_decode((string) file_get_contents(contaBancariaSpecPath(__DIR__, 'conta-bancaria.json')), true, 512, JSON_THROW_ON_ERROR);

describe('Parity: spec/conta-bancaria.json, same answers in PHP and TypeScript', function () use ($spec) {
    it('is the conta-bancaria spec', function () use ($spec) {
        expect($spec['document'])->toBe('conta-bancaria')
            ->and($spec['cases'])->not->toBeEmpty();
    });

    it('lists the supported banks', function () use ($spec) {
        expect(ContaBancaria::supportedBanks())->toBe($spec['supportedBanks']);
    });

    foreach ($spec['cases'] as $i => $case) {
        $verb = $case['valid'] ? 'accepts' : 'rejects';
        $name = sprintf(
            'case %d %s %s %s %s',
            $i,
            $verb,
            json_encode($case['bank'], JSON_THROW_ON_ERROR),
            json_encode($case['agencia'], JSON_THROW_ON_ERROR | JSON_UNESCAPED_UNICODE),
            json_encode($case['conta'], JSON_THROW_ON_ERROR | JSON_UNESCAPED_UNICODE),
        );

        it($name, function () use ($case) {
            $expected = new ContaBancariaResult(
                $case['valid'],
                $case['reason'] ?? null,
                $case['field'] ?? null,
                $case['normalized']['bank'],
                $case['normalized']['agencia'],
                $case['normalized']['conta'],
            );

            expect(ContaBancaria::validate($case['bank'], $case['agencia'], $case['conta']))->toEqual($expected)
                ->and(ContaBancaria::strip($case['agencia']))->toBe($case['normalized']['agencia'])
                ->and(ContaBancaria::strip($case['conta']))->toBe($case['normalized']['conta'])
                ->and(ContaBancaria::format($case['bank'], $case['agencia'], $case['conta']))
                ->toEqual(new AgenciaConta($case['formatted']['agencia'], $case['formatted']['conta']));
        });
    }
});
